package controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import service.ClinicService;

public class ClinicController {
    private final ClinicService service;

    public ClinicController(ClinicService service) {
        this.service = service;
    }

    public String handleRegisterPatient(String id, String name, String phone, String birthDate) {
        try {
            boolean ok = service.registerPatientAndQueue(id, name, phone, birthDate);
            return ok ? "Pasien berhasil didaftarkan dan masuk antrean." : "Gagal mendaftarkan pasien.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public List<String> handleGetPatients() {
        try {
            return service.listPatients();
        } catch (SQLException e) {
            return Collections.singletonList("Error: " + e.getMessage());
        }
    }

    public String handleAddDoctor(String id, String name, String specialization, boolean available) {
        try {
            boolean ok = service.addDoctor(id, name, specialization, available);
            return ok ? "Dokter berhasil ditambahkan." : "Gagal menambahkan dokter.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public List<String> handleGetAvailableDoctors() {
        try {
            return service.listAvailableDoctors();
        } catch (SQLException e) {
            return Collections.singletonList("Error: " + e.getMessage());
        }
    }

    public String handleCreateAppointment(String id, String patientId, String doctorId, String schedule) {
        try {
            boolean ok = service.createAppointment(id, patientId, doctorId, schedule);
            return ok ? "Janji temu berhasil dibuat." : "Gagal membuat janji temu.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public String handleCompleteAppointment(String appointmentId) {
        try {
            boolean ok = service.completeAppointment(appointmentId);
            return ok ? "Status janji temu diperbarui menjadi COMPLETED." : "Janji temu tidak ditemukan.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public List<String> handleGetAppointments() {
        try {
            return service.listAppointments();
        } catch (SQLException e) {
            return Collections.singletonList("Error: " + e.getMessage());
        }
    }

    public String handleEnqueuePatient(String patientId) {
        try {
            int queueId = service.enqueuePatient(patientId);
            return queueId > 0
                ? "Pasien masuk antrean dengan nomor/ID antrean: " + queueId
                : "Gagal menambahkan ke antrean.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public List<String> handleGetQueues() {
        try {
            return service.listQueues();
        } catch (SQLException e) {
            return Collections.singletonList("Error: " + e.getMessage());
        }
    }

    public String handleRemoveQueue(int queueId) {
        try {
            boolean ok = service.removeQueue(queueId);
            return ok ? "Antrean #" + queueId + " berhasil dihapus." : "Antrean tidak ditemukan.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public String handleRecordPayment(String id, String appointmentId, BigDecimal amount, String method, String status) {
        try {
            boolean ok = service.recordPayment(id, appointmentId, amount, method, status);
            return ok ? "Pembayaran berhasil dicatat." : "Gagal mencatat pembayaran.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public String handleUpdatePaymentStatus(String id, String status) {
        try {
            boolean ok = service.updatePaymentStatus(id, status);
            return ok ? "Status pembayaran diperbarui menjadi " + status + "." : "Pembayaran tidak ditemukan.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }

    public List<String> handleGetPayments() {
        try {
            return service.listPayments();
        } catch (SQLException e) {
            return Collections.singletonList("Error: " + e.getMessage());
        }
    }

    public String handleGetCount(String tableName) {
        try {
            int total = service.getTotalRecords(tableName);
            return "Jumlah data di " + tableName + ": " + total;
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
        }
    }
}