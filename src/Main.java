import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import repository.DatabaseConnection;

public class Main {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT version()")) {

            if (rs.next()) {
                System.out.println("Berhasil terhubung ke Neon!");
                System.out.println("PostgreSQL: " + rs.getString(1));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}