package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import model.Emergency;

/** Shared SQL pieces used by AdminDAO and ResponderDAO. */
final class Mapper {
    private Mapper() { }

    static final String EM_COLUMNS = "e.id, e.reference_no, e.category, e.description, e.phone, "
            + "e.latitude, e.longitude, e.location_address, e.location_source, e.priority, "
            + "e.status, e.created_at, r.id AS rid, r.full_name AS rname";

    /** Emergency plus the responder of its ACTIVE assignment (if any). */
    static final String EM_SELECT = "SELECT " + EM_COLUMNS + " FROM emergencies e "
            + "LEFT JOIN assignments a ON a.emergency_id = e.id AND a.is_active = 1 "
            + "LEFT JOIN responders r ON r.id = a.responder_id ";

    static Emergency emergency(ResultSet rs) throws SQLException {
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
        int rid = rs.getInt("rid");
        e.setResponderId(rs.wasNull() ? null : rid);
        e.setResponderName(rs.getString("rname"));
        return e;
    }

    static void addHistory(Connection con, int emergencyId, String status, String note,
                           String role, Integer userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO emergency_history (emergency_id, status, note, changed_by_role, changed_by_id) "
                + "VALUES (?,?,?,?,?)")) {
            ps.setInt(1, emergencyId);
            ps.setString(2, status);
            ps.setString(3, note);
            ps.setString(4, role);
            ps.setObject(5, userId, Types.INTEGER);
            ps.executeUpdate();
        }
    }

    static void addNotice(Connection con, String role, Integer recipientId,
                          int emergencyId, String message) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO notifications (recipient_role, recipient_id, emergency_id, message) VALUES (?,?,?,?)")) {
            ps.setString(1, role);
            ps.setObject(2, recipientId, Types.INTEGER);
            ps.setInt(3, emergencyId);
            ps.setString(4, message);
            ps.executeUpdate();
        }
    }
}
