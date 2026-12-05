package service;

import java.math.BigDecimal;
import java.sql.SQLException;
import repository.DataRepository;

public class ClinicService {
    private final DataRepository repository;

    public ClinicService(DataRepository repository) {
        this.repository = repository;
    }

    public int getTotalRecords(String tableName) throws SQLException {
        if (tableName == null || tableName.isBlank()) {
            throw new IllegalArgumentException("Nama tabel tidak boleh kosong.");
        }
        return repository.countRows(tableName.trim());
    }

    public boolean registerPatientAndQueue(String id, String name, String phone, String birthDate) throws SQLException {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("ID dan nama pasien wajib diisi.");
        }
        boolean saved = repository.insertPatient(id.trim(), name.trim(), phone, birthDate);
        if (saved) {
            repository.addQueue(id.trim());
        }
        return saved;
    }

    public int enqueuePatient(String patientId) throws SQLException {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("ID pasien wajib diisi untuk masuk antrean.");
        }
        return repository.addQueue(patientId.trim());
    }

    public boolean recordPayment(String id, String appointmentId, BigDecimal amount, String method, String status) throws SQLException {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID pembayaran wajib diisi.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal pembayaran harus lebih dari 0.");
        }
        String finalMethod = (method == null || method.isBlank()) ? "CASH" : method.trim();
        String finalStatus = (status == null || status.isBlank()) ? "PAID" : status.trim();
        return repository.insertPayment(id.trim(), appointmentId, amount, finalMethod, finalStatus);
    }
}