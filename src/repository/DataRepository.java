package repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DataRepository {

    public int countRows(String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // --- PATIENTS ---
    public boolean insertPatient(String id, String name, String phone, String birthDate) throws SQLException {
        String sql = "INSERT INTO patients (id, name, phone, birth_date) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.setString(2, name);
            stmt.setString(3, phone);
            stmt.setString(4, birthDate);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<String> getAllPatients() throws SQLException {
        String sql = "SELECT id, name, phone, birth_date FROM patients ORDER BY name";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("id") + " | " + rs.getString("name") + " | " + rs.getString("phone"));
            }
        }
        return list;
    }

    // --- DOCTORS ---
    public boolean insertDoctor(String id, String name, String specialization, boolean available) throws SQLException {
        String sql = "INSERT INTO doctors (id, name, specialization, available) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.setString(2, name);
            stmt.setString(3, specialization);
            stmt.setBoolean(4, available);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<String> getAvailableDoctors() throws SQLException {
        String sql = "SELECT id, name, specialization FROM doctors WHERE available = true ORDER BY name";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("id") + " | " + rs.getString("name") + " (" + rs.getString("specialization") + ")");
            }
        }
        return list;
    }

    // --- APPOINTMENTS ---
    public boolean insertAppointment(String id, String patientId, String doctorId, String schedule, String status) throws SQLException {
        String sql = "INSERT INTO appointments (id, patient_id, doctor_id, schedule, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.setString(2, patientId);
            stmt.setString(3, doctorId);
            stmt.setString(4, schedule);
            stmt.setString(5, status);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updateAppointmentStatus(String id, String status) throws SQLException {
        String sql = "UPDATE appointments SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setString(2, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<String> getAllAppointments() throws SQLException {
        String sql = "SELECT id, patient_id, doctor_id, schedule, status FROM appointments ORDER BY schedule";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("id") + " | Pasien: " + rs.getString("patient_id")
                        + " | Dokter: " + rs.getString("doctor_id")
                        + " | " + rs.getString("schedule") + " [" + rs.getString("status") + "]");
            }
        }
        return list;
    }

    // --- QUEUES ---
    public int addQueue(String patientId) throws SQLException {
        String sql = "INSERT INTO queues (patient_id) VALUES (?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, patientId);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public List<String> getAllQueues() throws SQLException {
        String sql = "SELECT id, patient_id, created_at FROM queues ORDER BY id";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add("Antrean #" + rs.getInt("id") + " | Pasien: " + rs.getString("patient_id") + " | " + rs.getTimestamp("created_at"));
            }
        }
        return list;
    }

    public boolean deleteQueue(int queueId) throws SQLException {
        String sql = "DELETE FROM queues WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, queueId);
            return stmt.executeUpdate() > 0;
        }
    }

    // --- PAYMENTS ---
    public boolean insertPayment(String id, String appointmentId, BigDecimal amount, String method, String status) throws SQLException {
        String sql = "INSERT INTO payments (id, appointment_id, amount, method, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.setString(2, appointmentId);
            stmt.setBigDecimal(3, amount);
            stmt.setString(4, method);
            stmt.setString(5, status);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updatePaymentStatus(String id, String status) throws SQLException {
        String sql = "UPDATE payments SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setString(2, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<String> getAllPayments() throws SQLException {
        String sql = "SELECT id, appointment_id, amount, method, status FROM payments ORDER BY id";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("id") + " | Janji: " + rs.getString("appointment_id")
                        + " | Rp" + rs.getBigDecimal("amount")
                        + " | " + rs.getString("method") + " [" + rs.getString("status") + "]");
            }
        }
        return list;
    }
}