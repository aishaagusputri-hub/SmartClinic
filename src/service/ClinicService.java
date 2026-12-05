package service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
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

    public List<String> listPatients() throws SQLException {
        return repository.getAllPatients();
    }

    public boolean addDoctor(String id, String name, String specialization, boolean available) throws SQLException {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("ID dan nama dokter wajib diisi.");
        }
        return repository.insertDoctor(id.trim(), name.trim(), specialization, available);
    }

    public List<String> listAvailableDoctors() throws SQLException {
        return repository.getAvailableDoctors();
    }

    public boolean createAppointment(String id, String patientId, String doctorId, String schedule) throws SQLException {
        if (id == null || id.isBlank() || patientId == null || patientId.isBlank() || doctorId == null || doctorId.isBlank()) {
            throw new IllegalArgumentException("ID janji temu, pasien, dan dokter wajib diisi.");
        }
        if (schedule == null || schedule.isBlank()) {
            throw new IllegalArgumentException("Jadwal janji temu wajib diisi.");
        }
        return repository.insertAppointment(id.trim(), patientId.trim(), doctorId.trim(), schedule.trim(), "SCHEDULED");
    }

    public boolean completeAppointment(String appointmentId) throws SQLException {
        if (appointmentId == null || appointmentId.isBlank()) {
            throw new IllegalArgumentException("ID janji temu wajib diisi.");
        }
        return repository.updateAppointmentStatus(appointmentId.trim(), "COMPLETED");
    }

    public List<String> listAppointments() throws SQLException {
        return repository.getAllAppointments();
    }

    public int enqueuePatient(String patientId) throws SQLException {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("ID pasien wajib diisi untuk masuk antrean.");
        }
        return repository.addQueue(patientId.trim());
    }

    public List<String> listQueues() throws SQLException {
        return repository.getAllQueues();
    }

    public boolean removeQueue(int queueId) throws SQLException {
        if (queueId <= 0) {
            throw new IllegalArgumentException("ID antrean harus lebih dari 0.");
        }
        return repository.deleteQueue(queueId);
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

    public boolean updatePaymentStatus(String id, String status) throws SQLException {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID pembayaran wajib diisi.");
        }
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status pembayaran wajib diisi.");
        }
        return repository.updatePaymentStatus(id.trim(), status.trim());
    }

    public List<String> listPayments() throws SQLException {
        return repository.getAllPayments();
    }
}