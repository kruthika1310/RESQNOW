package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import model.Admin;
import model.Emergency;
import model.Notice;
import util.DBConnection;

/** Everything the dispatcher (admin) needs from the database. */
public class AdminDAO {

    private static final List<String> CATEGORIES =
            List.of("Medical", "Fire", "Road Accident", "Police", "Disaster", "Other");

    // ---------- login ----------
    public Admin findByEmail(String email) throws SQLException {
        String sql = "SELECT id, full_name, email, password_hash FROM admins WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Admin a = new Admin();
                a.setId(rs.getInt("id"));
                a.setFullName(rs.getString("full_name"));
                a.setEmail(rs.getString("email"));
                a.setPasswordHash(rs.getString("password_hash"));
                return a;
            }
        }
    }

    // ---------- dashboard ----------
    public Map<String, Integer> stats() throws SQLException {
        Map<String, Integer> m = new LinkedHashMap<>();
        String sql = "SELECT COUNT(*) AS total, "
                + "COALESCE(SUM(status = 'Pending'), 0) AS pending, "
                + "COALESCE(SUM(status IN ('Assigned','Accepted','On the Way','Arrived')), 0) AS active, "
                + "COALESCE(SUM(status = 'Resolved'), 0) AS completed FROM emergencies";
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                rs.next();
                m.put("total", rs.getInt("total"));
                m.put("pending", rs.getInt("pending"));
                m.put("active", rs.getInt("active"));
                m.put("completed", rs.getInt("completed"));
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT COUNT(*) FROM responders WHERE availability = 'Available' AND is_active = 1");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                m.put("available", rs.getInt(1));
            }
        }
        return m;
    }

    public Map<String, Integer> categoryCounts() throws SQLException {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String c : CATEGORIES) m.put(c, 0);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT category, COUNT(*) AS c FROM emergencies GROUP BY category");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.put(rs.getString("category"), rs.getInt("c"));
        }
        return m;
    }

    /** Average minutes from request to a responder ARRIVING; null if nobody has arrived yet. */
    public Double averageResponseMinutes() throws SQLException {
        String sql = "SELECT AVG(TIMESTAMPDIFF(MINUTE, e.created_at, a.arrived_at)) "
                + "FROM assignments a JOIN emergencies e ON e.id = a.emergency_id WHERE a.arrived_at IS NOT NULL";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            double v = rs.getDouble(1);
            return rs.wasNull() ? null : v;
        }
    }

    public List<Emergency> recent(int limit) throws SQLException {
        return query(Mapper.EM_SELECT + "ORDER BY e.created_at DESC LIMIT ?", List.of(limit));
    }

    // ---------- emergency table ----------
    public List<Emergency> search(String q, String status, String priority) throws SQLException {
        StringBuilder sql = new StringBuilder(Mapper.EM_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (q != null) {
            sql.append("AND (e.reference_no LIKE ? OR e.description LIKE ? OR e.location_address LIKE ? OR e.phone LIKE ?) ");
            String like = "%" + q + "%";
            for (int i = 0; i < 4; i++) params.add(like);
        }
        if (status != null) { sql.append("AND e.status = ? "); params.add(status); }
        if (priority != null) { sql.append("AND e.priority = ? "); params.add(priority); }
        sql.append("ORDER BY e.created_at DESC");
        return query(sql.toString(), params);
    }

    public Emergency findEmergency(int id) throws SQLException {
        List<Emergency> list = query(Mapper.EM_SELECT + "WHERE e.id = ?", List.of(id));
        return list.isEmpty() ? null : list.get(0);
    }

    private List<Emergency> query(String sql, List<?> params) throws SQLException {
        List<Emergency> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(Mapper.emergency(rs));
            }
        }
        return list;
    }

    public void updatePriority(int id, String priority) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE emergencies SET priority = ? WHERE id = ?")) {
            ps.setString(1, priority);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // ---------- STAGE 7: assignment (one transaction) ----------
    /**
     * Assigns a responder. Everything happens in one transaction and the rows are locked
     * (FOR UPDATE), so two dispatchers cannot send the same responder to two emergencies.
     * @throws IllegalArgumentException with a user-friendly message when a rule is broken
     */
    public void assign(int emergencyId, int responderId, int adminId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String status, ref, category, responderName;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT status, reference_no, category FROM emergencies WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, emergencyId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Emergency not found.");
                        status = rs.getString(1);
                        ref = rs.getString(2);
                        category = rs.getString(3);
                    }
                }
                if (!"Pending".equals(status) && !"Assigned".equals(status)) {
                    throw new IllegalArgumentException(
                            "This emergency can no longer be assigned (status: " + status + ").");
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT full_name, availability, is_active FROM responders WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, responderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Responder not found.");
                        responderName = rs.getString(1);
                        if (!"Available".equals(rs.getString(2)) || rs.getInt(3) == 0) {
                            throw new IllegalArgumentException("That responder is not available.");
                        }
                    }
                }
                // Reassignment: free the previous responder and close the old assignment
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE responders SET availability = 'Available' WHERE availability = 'Busy' AND id IN "
                        + "(SELECT responder_id FROM assignments WHERE emergency_id = ? AND is_active = 1)")) {
                    ps.setInt(1, emergencyId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE assignments SET is_active = 0 WHERE emergency_id = ? AND is_active = 1")) {
                    ps.setInt(1, emergencyId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO assignments (emergency_id, responder_id, assigned_by) VALUES (?,?,?)")) {
                    ps.setInt(1, emergencyId);
                    ps.setInt(2, responderId);
                    ps.setInt(3, adminId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE responders SET availability = 'Busy' WHERE id = ?")) {
                    ps.setInt(1, responderId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE emergencies SET status = 'Assigned' WHERE id = ?")) {
                    ps.setInt(1, emergencyId);
                    ps.executeUpdate();
                }
                Mapper.addHistory(con, emergencyId, "Assigned", "Assigned to " + responderName, "ADMIN", adminId);
                Mapper.addNotice(con, "RESPONDER", responderId, emergencyId,
                        "New assignment: " + ref + " (" + category + ")");
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    /** Admin can reset to Pending, or close an emergency as Resolved or Cancelled. */
    public void updateStatus(int emergencyId, String status, int adminId) throws SQLException {
        if (!List.of("Pending", "Resolved", "Cancelled").contains(status)) {
            throw new IllegalArgumentException(
                    "Admin can set Pending, Resolved or Cancelled. Other steps are updated by the responder.");
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE responders SET availability = 'Available' WHERE availability = 'Busy' AND id IN "
                        + "(SELECT responder_id FROM assignments WHERE emergency_id = ? AND is_active = 1)")) {
                    ps.setInt(1, emergencyId);
                    ps.executeUpdate();
                }
                String closeSql = "UPDATE assignments SET is_active = 0"
                        + ("Resolved".equals(status) ? ", completed_at = NOW()" : "")
                        + " WHERE emergency_id = ? AND is_active = 1";
                try (PreparedStatement ps = con.prepareStatement(closeSql)) {
                    ps.setInt(1, emergencyId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE emergencies SET status = ?, "
                        + "resolved_at = CASE WHEN ? = 'Resolved' THEN NOW() ELSE NULL END WHERE id = ?")) {
                    ps.setString(1, status);
                    ps.setString(2, status);
                    ps.setInt(3, emergencyId);
                    ps.executeUpdate();
                }
                Mapper.addHistory(con, emergencyId, status, "Status set by dispatcher", "ADMIN", adminId);
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    // ---------- notifications ----------
    public List<Notice> notices(int limit) throws SQLException {
        List<Notice> list = new ArrayList<>();
        String sql = "SELECT message, created_at, is_read FROM notifications "
                + "WHERE recipient_role = 'ADMIN' ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Notice(rs.getString(1), rs.getTimestamp(2), rs.getInt(3) == 1));
                }
            }
        }
        return list;
    }

    public void markNoticesRead() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE notifications SET is_read = 1 WHERE recipient_role = 'ADMIN' AND is_read = 0")) {
            ps.executeUpdate();
        }
    }
}
