

package util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBConnection {

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        try {
            Properties p = new Properties();

            try (InputStream in = DBConnection.class.getClassLoader()
                    .getResourceAsStream("db.properties")) {
                if (in != null) {
                    p.load(in);
                }
            }

            // Environment variables take priority on Render.
            URL = getSetting("DB_URL", "db.url", p);
            USER = getSetting("DB_USER", "db.user", p);
            PASSWORD = getSetting("DB_PASSWORD", "db.password", p);

            if (URL == null || USER == null || PASSWORD == null) {
                throw new IllegalStateException(
                    "Database configuration is incomplete."
                );
            }

            Class.forName("com.mysql.cj.jdbc.Driver");

        } catch (IOException | ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static String getSetting(
            String envName, String propertyName, Properties p) {

        String value = System.getenv(envName);

        if (value == null || value.isBlank()) {
            value = p.getProperty(propertyName);
        }

        return value == null ? null : value.trim();
    }

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
