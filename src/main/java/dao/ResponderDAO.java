package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import model.Emergency;
import model.Notice;
import model.Responder;
import util.DBConnection;

/** Responder accounts (admin side) and the responder's own assignments. */
public class ResponderDAO {

    /** The only legal order of steps for a responder. */
    private static final Map<String, String> NEXT = Map.of(
            "Assigned", "Accepted", "Accepted", "On the Way",
            "On the Way", "Arrived", "Arrived", "Resolved");

    private Responder map(ResultSet rs) throws SQLException {
        Responder r = new Responder();
        r.setId(rs.getInt("id"));
        r.setFullName(rs.getString("full_name"));
        r.setEmail(rs.getString("email"));
        r.setPhone(rs.getString("phone"));
        r.setType(rs.getString("responder_type"));
        r.setVehicleNo(rs.getString("vehicle_no"));
        r.setAvailability(rs.getString("availability"));
        r.setPasswordHash(rs.getString("password_hash"));
        return r;
    }

    // ---------- lookups ----------
    public Responder findByEmail(String email) throws SQLException {
        return one("SELECT * FROM responders WHERE email = ? AND is_active = 1", email);
    }

    public Responder findById(int id) throws SQLException {
        return one("SELECT * FROM responders WHERE id = ? AND is_active = 1", id);
    }

    private Responder one(String sql, Object param) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** All responders with their assignment counts (for the admin table). */
    public List<Responder> findAll() throws SQLException {
        String sql = "SELECT r.*, "
                + "(SELECT COUNT(*) FROM assignments a WHERE a.responder_id = r.id) AS total_cnt, "
                + "(SELECT COUNT(*) FROM assignments a WHERE a.responder_id = r.id AND a.is_active = 1) AS active_cnt "
                + "FROM responders r WHERE r.is_active = 1 ORDER BY r.full_name";
        List<Responder> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Responder r = map(rs);
                r.setTotalAssignments(rs.getInt("total_cnt"));
                r.setActiveAssignments(rs.getInt("active_cnt"));
                list.add(r);
            }
        }
        return list;
    }

    /** Available responders; the ones whose type matches the emergency come first. */
    public List<Responder> findAvailable(String preferredType) throws SQLException {
        String sql = "SELECT * FROM responders WHERE availability = 'Available' AND is_active = 1 "
                + "ORDER BY (responder_type = ?) DESC, full_name";
        List<Responder> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, preferredType);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    // ---------- add / edit ----------
    /** @param passwordHash hash for a new responder, or for a changed password; null keeps the old one */
    public void save(Responder r, String passwordHash) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            if (r.getId() == 0) {
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO responders (full_name, email, phone, responder_type, vehicle_no, "
                        + "availability, password_hash) VALUES (?,?,?,?,?,?,?)")) {
                    ps.setString(1, r.getFullName());
                    ps.setString(2, r.getEmail());
                    ps.setString(3, r.getPhone());
                    ps.setString(4, r.getType());
                    ps.setString(5, r.getVehicleNo());
                    ps.setString(6, r.getAvailability());
                    ps.setString(7, passwordHash);
                    ps.executeUpdate();
                }
            } else {
                // A Busy responder stays Busy: only assignments change that
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE responders SET full_name = ?, email = ?, phone = ?, responder_type = ?, "
                        + "vehicle_no = ?, availability = CASE WHEN availability = 'Busy' THEN 'Busy' ELSE ? END "
                        + "WHERE id = ?")) {
                    ps.setString(1, r.getFullName());
                    ps.setString(2, r.getEmail());
                    ps.setString(3, r.getPhone());
                    ps.setString(4, r.getType());
                    ps.setString(5, r.getVehicleNo());
                    ps.setString(6, r.getAvailability());
                    ps.setInt(7, r.getId());
                    ps.executeUpdate();
                }
                if (passwordHash != null) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE responders SET password_hash = ? WHERE id = ?")) {
                        ps.setString(1, passwordHash);
                        ps.setInt(2, r.getId());
                        ps.executeUpdate();
                    }
                }
            }
        }
    }

    /** Responder toggles Available/Offline. Busy cannot be changed by hand. */
    public void setAvailability(int id, String availability) throws SQLException {
        if (!"Available".equals(availability) && !"Offline".equals(availability)) {
            throw new IllegalArgumentException("Availability must be Available or Offline.");
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE responders SET availability = ? WHERE id = ? AND availability <> 'Busy'")) {
            ps.setString(1, availability);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // ---------- STAGE 8: the responder's own work ----------
    /** Active assignments first, then history. */
    public List<Emergency> assignmentsFor(int responderId) throws SQLException {
        String sql = "SELECT " + Mapper.EM_COLUMNS + " FROM assignments a "
                + "JOIN emergencies e ON e.id = a.emergency_id "
                + "JOIN responders r ON r.id = a.responder_id "
                + "WHERE a.responder_id = ? ORDER BY a.is_active DESC, a.assigned_at DESC";
        List<Emergency> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, responderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(Mapper.emergency(rs));
            }
        }
        return list;
    }

    public Map<String, Integer> counts(int responderId) throws SQLException {
        Map<String, Integer> m = new LinkedHashMap<>();
        String sql = "SELECT COUNT(*) AS total, COALESCE(SUM(is_active = 1), 0) AS active, "
                + "COALESCE(SUM(completed_at IS NOT NULL), 0) AS done FROM assignments WHERE responder_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, responderId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                m.put("total", rs.getInt("total"));
                m.put("active", rs.getInt("active"));
                m.put("done", rs.getInt("done"));
            }
        }
        return m;
    }

    /**
     * Moves the responder's assignment to the next step (Accepted, On the Way, Arrived, Resolved).
     * Checks that the assignment really belongs to this responder and that the step is legal.
     * @return {newStatus, referenceNo}
     */
    public String[] advance(int responderId, int emergencyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String status, ref, name;
                int assignmentId;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT e.status, e.reference_no, a.id AS aid, r.full_name FROM assignments a "
                        + "JOIN emergencies e ON e.id = a.emergency_id "
                        + "JOIN responders r ON r.id = a.responder_id "
                        + "WHERE a.emergency_id = ? AND a.responder_id = ? AND a.is_active = 1 FOR UPDATE")) {
                    ps.setInt(1, emergencyId);
                    ps.setInt(2, responderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("This assignment is not active for you.");
                        status = rs.getString(1);
                        ref = rs.getString(2);
                        assignmentId = rs.getInt(3);
                        name = rs.getString(4);
                    }
                }
                String next = NEXT.get(status);
                if (next == null) throw new IllegalArgumentException("There is no further step for this assignment.");

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE emergencies SET status = ?, "
                        + "resolved_at = CASE WHEN ? = 'Resolved' THEN NOW() ELSE resolved_at END WHERE id = ?")) {
                    ps.setString(1, next);
                    ps.setString(2, next);
                    ps.setInt(3, emergencyId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE assignments SET "
                        + "accepted_at  = CASE WHEN ? = 'Accepted' THEN NOW() ELSE accepted_at END, "
                        + "arrived_at   = CASE WHEN ? = 'Arrived'  THEN NOW() ELSE arrived_at END, "
                        + "completed_at = CASE WHEN ? = 'Resolved' THEN NOW() ELSE completed_at END, "
                        + "is_active    = CASE WHEN ? = 'Resolved' THEN 0 ELSE 1 END WHERE id = ?")) {
                    ps.setString(1, next);
                    ps.setString(2, next);
                    ps.setString(3, next);
                    ps.setString(4, next);
                    ps.setInt(5, assignmentId);
                    ps.executeUpdate();
                }
                if ("Resolved".equals(next)) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE responders SET availability = 'Available' WHERE id = ?")) {
                        ps.setInt(1, responderId);
                        ps.executeUpdate();
                    }
                }
                Mapper.addHistory(con, emergencyId, next, "Updated by " + name, "RESPONDER", responderId);
                Mapper.addNotice(con, "ADMIN", null, emergencyId, ref + " is now " + next + " (" + name + ")");
                con.commit();
                return new String[] {next, ref};
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    // ---------- notifications ----------
    public List<Notice> notices(int responderId, int limit) throws SQLException {
        List<Notice> list = new ArrayList<>();
        String sql = "SELECT message, created_at, is_read FROM notifications "
                + "WHERE recipient_role = 'RESPONDER' AND recipient_id = ? ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, responderId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Notice(rs.getString(1), rs.getTimestamp(2), rs.getInt(3) == 1));
                }
            }
        }
        return list;
    }

    public void markNoticesRead(int responderId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE notifications SET is_read = 1 WHERE recipient_role = 'RESPONDER' "
                     + "AND recipient_id = ? AND is_read = 0")) {
            ps.setInt(1, responderId);
            ps.executeUpdate();
        }
    }
}
