package repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    private static final String URL = System.getenv().getOrDefault(
            "NEON_JDBC_URL",
            "jdbc:postgresql://ep-red-field-bibtg1nj-pooler.c-5.ap-southeast-1.aws.neon.tech:5432/neondb?sslmode=require&channel_binding=require"
    );
    private static final String USER = System.getenv().getOrDefault(
            "NEON_DB_USER",
            "neondb_owner"
    );
    private static final String PASSWORD = System.getenv().getOrDefault(
            "NEON_DB_PASSWORD",
            ""
    );

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}