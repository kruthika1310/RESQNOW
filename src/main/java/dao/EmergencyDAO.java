package dao;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import model.Emergency;
import model.StatusHistory;
import util.DBConnection;

/** All SQL for citizen-side emergency requests. */
public class EmergencyDAO {

    // No 0/O/1/I so the reference is easy to read out loud on a phone call
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Reference looks like RQN-20261201-7K3QX9. The random part cannot be guessed easily. */
    private String newReference() {
        StringBuilder sb = new StringBuilder("RQN-");
        sb.append(LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)).append('-');
        for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return sb.toString();
    }

    /**
     * Saves the request, its first history row and an admin notification
     * in ONE transaction: either all three are saved or none.
     * @return the generated reference number
     */
    public String create(Emergency e) throws SQLException {
        String insertSql = "INSERT INTO emergencies (reference_no, category, description, phone, "
        + "latitude, longitude, location_address, location_source, priority) "
        + "VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String ref = null;
                int id = 0;
                for (int attempt = 0; attempt < 5 && ref == null; attempt++) {
                    String candidate = newReference();
                    try (PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, candidate);
                        ps.setString(2, e.getCategory());
                        ps.setString(3, e.getDescription());
                        ps.setString(4, e.getPhone());
                        ps.setObject(5, e.getLatitude(), Types.DECIMAL);
                        ps.setObject(6, e.getLongitude(), Types.DECIMAL);
                        ps.setString(7, e.getLocationAddress());
                        ps.setString(8, e.getLocationSource());
                        ps.setString(9, e.getPriority());
                                                ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            keys.next();
                            id = keys.getInt(1);
                        }
                        ref = candidate;
                    } catch (SQLIntegrityConstraintViolationException duplicate) {
                        // same reference already exists: loop and try another one
                    }
                }
                if (ref == null) throw new SQLException("Could not generate a unique reference number");

                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO emergency_history (emergency_id, status, note, changed_by_role) "
                        + "VALUES (?, 'Pending', 'Request submitted by citizen', 'CITIZEN')")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                String msg = "New " + e.getCategory() + " emergency " + ref
                        + ("UNKNOWN".equals(e.getLocationSource()) ? " (no location)" : "");
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO notifications (recipient_role, recipient_id, emergency_id, message) "
                        + "VALUES ('ADMIN', NULL, ?, ?)")) {
                    ps.setInt(1, id);
                    ps.setString(2, msg);
                    ps.executeUpdate();
                }
                con.commit();
                return ref;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    /** @return the emergency, or null if the reference does not exist */
    public Emergency findByReference(String ref) throws SQLException {
        String sql = "SELECT id, reference_no, category, description, phone, latitude, longitude, "
                + "location_address, location_source, priority, status, created_at "
                + "FROM emergencies WHERE reference_no = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ref);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Emergency e = new Emergency();
                e.setId(rs.getInt("id"));
                e.setReferenceNo(rs.getString("reference_no"));
                e.setCategory(rs.getString("category"));
                e.setDescription(rs.getString("description"));
                e.setPhone(rs.getString("phone"));
                BigDecimal lat = rs.getBigDecimal("latitude");
                BigDecimal lng = rs.getBigDecimal("longitude");
                e.setLatitude(lat == null ? null : lat.doubleValue());
                e.setLongitude(lng == null ? null : lng.doubleValue());
                e.setLocationAddress(rs.getString("location_address"));
                e.setLocationSource(rs.getString("location_source"));
                e.setPriority(rs.getString("priority"));
                e.setStatus(rs.getString("status"));
                e.setCreatedAt(rs.getTimestamp("created_at"));
                return e;
            }
        }
    }

    /** Timeline for the tracking page, oldest first. */
    public List<StatusHistory> findHistory(int emergencyId) throws SQLException {
        List<StatusHistory> list = new ArrayList<>();
        String sql = "SELECT status, changed_at FROM emergency_history "
                + "WHERE emergency_id = ? ORDER BY changed_at, id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, emergencyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new StatusHistory(rs.getString("status"), rs.getTimestamp("changed_at")));
                }
            }
        }
        return list;
    }
}
