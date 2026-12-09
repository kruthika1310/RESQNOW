package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Stage 1-2 test. Right-click > Run As > Java Application.
 * Expected: row counts for every table and "Admin password check: true".
 */
public class SetupCheck {
    public static void main(String[] args) {
        String[] tables = {"admins", "responders", "emergencies",
                           "assignments", "emergency_history", "notifications"};
        try (Connection con = DBConnection.getConnection()) {
            System.out.println("Connected to MySQL: " + con.getCatalog());
            for (String t : tables) {
                try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM " + t);
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    System.out.println(t + ": " + rs.getInt(1) + " rows");
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT password_hash FROM admins WHERE email = ?")) {
                ps.setString(1, "admin@resqnow.com");
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    System.out.println("Admin password check: "
                            + PasswordUtil.verify("admin123", rs.getString(1)));
                }
            }
        } catch (Exception e) {
            System.out.println("SETUP FAILED: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
