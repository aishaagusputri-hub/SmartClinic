package controller;

import java.math.BigDecimal;
import java.sql.SQLException;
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

    public String handleRecordPayment(String id, String appointmentId, BigDecimal amount, String method, String status) {
        try {
            boolean ok = service.recordPayment(id, appointmentId, amount, method, status);
            return ok ? "Pembayaran berhasil dicatat." : "Gagal mencatat pembayaran.";
        } catch (IllegalArgumentException | SQLException e) {
            return "Error: " + e.getMessage();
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