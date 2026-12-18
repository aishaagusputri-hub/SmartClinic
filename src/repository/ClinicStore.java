package repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sumber data untuk antarmuka web. Memakai tabel PostgreSQL yang sudah ada
 * (patients, doctors, appointments, queues, payments) dan menyediakan data
 * contoh lokal bila basis data tidak dapat dihubungi.
 */
public class ClinicStore {

    public static final Map<String, BigDecimal> FEES = new LinkedHashMap<>();

    static {
        FEES.put("Konsultasi", new BigDecimal("150000"));
        FEES.put("Pemeriksaan Lab", new BigDecimal("200000"));
    }

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String[] SCHEMA = {
        "CREATE TABLE IF NOT EXISTS patients (id TEXT PRIMARY KEY, name TEXT NOT NULL, phone TEXT, birth_date TEXT)",
        "CREATE TABLE IF NOT EXISTS doctors (id TEXT PRIMARY KEY, name TEXT NOT NULL, specialization TEXT, available BOOLEAN DEFAULT TRUE)",
        "CREATE TABLE IF NOT EXISTS appointments (id TEXT PRIMARY KEY, patient_id TEXT, doctor_id TEXT, schedule TEXT, status TEXT)",
        "CREATE TABLE IF NOT EXISTS queues (id SERIAL PRIMARY KEY, patient_id TEXT, created_at TIMESTAMP DEFAULT NOW())",
        "CREATE TABLE IF NOT EXISTS payments (id TEXT PRIMARY KEY, appointment_id TEXT, amount NUMERIC, method TEXT, status TEXT)",
        "ALTER TABLE doctors ADD COLUMN IF NOT EXISTS schedule TEXT",
        "ALTER TABLE appointments ADD COLUMN IF NOT EXISTS service TEXT",
        "ALTER TABLE queues ADD COLUMN IF NOT EXISTS appointment_id TEXT",
        "ALTER TABLE queues ADD COLUMN IF NOT EXISTS status TEXT DEFAULT 'WAITING'"
    };

    public static class Row extends LinkedHashMap<String, Object> {
        public Row put(String key, Object value) {
            super.put(key, value);
            return this;
        }
    }

    private boolean online;

    private final Object dbLock = new Object();
    private Connection shared;

    private final List<Row> patients = new ArrayList<>();
    private final List<Row> doctors = new ArrayList<>();
    private final List<Row> appointments = new ArrayList<>();
    private final List<Row> queues = new ArrayList<>();
    private final List<Row> payments = new ArrayList<>();

    public ClinicStore() {
        this.online = connectAndMigrate();
        if (!online) {
            seed();
        }
    }

    public boolean isOnline() {
        return online;
    }

    // ------------------------------------------------------------------ setup

    private boolean connectAndMigrate() {
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (!conn.isValid(3)) {
                conn.close();
                return false;
            }
            try (Statement stmt = conn.createStatement()) {
                for (String sql : SCHEMA) {
                    stmt.execute(sql);
                }
            }
            shared = conn;
            return true;
        } catch (SQLException e) {
            System.out.println("[SmartClinic] Basis data tidak tersedia: " + e.getMessage());
            System.out.println("[SmartClinic] Memakai data contoh lokal agar antarmuka tetap dapat dipakai.");
            return false;
        }
    }

    private void seed() {
        patients.add(new Row().put("id", "P001").put("name", "Rina Putri").put("phone", "0812 3456 7890").put("birthDate", "1999-08-17"));
        patients.add(new Row().put("id", "P002").put("name", "Budi Santoso").put("phone", "0813 2211 4455").put("birthDate", "1987-02-04"));
        patients.add(new Row().put("id", "P003").put("name", "Maya Sari").put("phone", "0857 8899 1122").put("birthDate", "1994-11-23"));

        doctors.add(new Row().put("id", "D001").put("name", "dr. Andi").put("specialization", "Umum").put("available", true).put("schedule", "Senin–Jumat\n08.00–12.00"));
        doctors.add(new Row().put("id", "D002").put("name", "dr. Sinta").put("specialization", "Penyakit Dalam").put("available", true).put("schedule", "Senin–Jumat\n13.00–16.00"));

        appointments.add(new Row().put("id", "A001").put("patientId", "P001").put("patientName", "Rina Putri")
                .put("doctorId", "D001").put("doctorName", "dr. Andi").put("service", "Konsultasi")
                .put("schedule", "2026-12-02 09:00").put("status", "COMPLETED"));
        appointments.add(new Row().put("id", "A002").put("patientId", "P003").put("patientName", "Maya Sari")
                .put("doctorId", "D002").put("doctorName", "dr. Sinta").put("service", "Pemeriksaan Lab")
                .put("schedule", "2026-12-03 13:00").put("status", "COMPLETED"));
        appointments.add(new Row().put("id", "A003").put("patientId", "P002").put("patientName", "Budi Santoso")
                .put("doctorId", "D001").put("doctorName", "dr. Andi").put("service", "Konsultasi")
                .put("schedule", "2026-12-04 09:30").put("status", "SCHEDULED"));
        appointments.add(new Row().put("id", "A004").put("patientId", "P001").put("patientName", "Rina Putri")
                .put("doctorId", "D001").put("doctorName", "dr. Andi").put("service", "Konsultasi")
                .put("schedule", "2026-12-04 10:00").put("status", "SCHEDULED"));

        queues.add(new Row().put("id", 1).put("patientId", "P002").put("patientName", "Budi Santoso")
                .put("appointmentId", "A003").put("doctorName", "dr. Andi").put("status", "WAITING")
                .put("createdAt", "2026-12-04 09:12"));

        payments.add(new Row().put("id", "PAY001").put("appointmentId", "A001").put("patientId", "P001")
                .put("patientName", "Rina Putri").put("service", "Konsultasi")
                .put("amount", new BigDecimal("150000")).put("method", "QRIS").put("status", "PAID"));
    }

    // -------------------------------------------------------------- utilities

    private Connection connection() throws SQLException {
        if (shared == null || shared.isClosed()) {
            dropConnection();
            shared = DatabaseConnection.getConnection();
        }
        return shared;
    }

    private void dropConnection() {
        if (shared != null) {
            try {
                shared.close();
            } catch (SQLException ignored) {
                // koneksi lama sudah tidak dipakai
            }
            shared = null;
        }
    }

    private List<Row> query(String sql, Object... params) {
        synchronized (dbLock) {
            SQLException last = null;
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    Connection conn = connection();
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        bind(stmt, params);
                        List<Row> rows = new ArrayList<>();
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                Row row = new Row();
                                for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
                                    Object value = rs.getObject(i);
                                    if (value instanceof java.sql.Timestamp ts) {
                                        value = ts.toLocalDateTime().format(STAMP);
                                    }
                                    row.put(rs.getMetaData().getColumnLabel(i), value);
                                }
                                rows.add(row);
                            }
                        }
                        return rows;
                    }
                } catch (SQLException e) {
                    last = e;
                    dropConnection();
                }
            }
            throw new IllegalStateException("Gagal membaca data: " + last.getMessage(), last);
        }
    }

    private int update(String sql, Object... params) {
        synchronized (dbLock) {
            SQLException last = null;
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    Connection conn = connection();
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        bind(stmt, params);
                        return stmt.executeUpdate();
                    }
                } catch (SQLException e) {
                    last = e;
                    dropConnection();
                }
            }
            throw new IllegalStateException("Gagal menyimpan data: " + last.getMessage(), last);
        }
    }

    private int insertReturningId(String sql, Object... params) {
        synchronized (dbLock) {
            SQLException last = null;
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    Connection conn = connection();
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        bind(stmt, params);
                        try (ResultSet rs = stmt.executeQuery()) {
                            rs.next();
                            return rs.getInt(1);
                        }
                    }
                } catch (SQLException e) {
                    last = e;
                    dropConnection();
                }
            }
            throw new IllegalStateException("Gagal menambah antrean: " + last.getMessage(), last);
        }
    }

    private void bind(PreparedStatement stmt, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof BigDecimal decimal) {
                stmt.setBigDecimal(i + 1, decimal);
            } else if (value instanceof Boolean flag) {
                stmt.setBoolean(i + 1, flag);
            } else {
                stmt.setObject(i + 1, value);
            }
        }
    }

    private static String nextCode(List<String> ids, String prefix) {
        int max = 0;
        for (String id : ids) {
            if (id != null && id.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(prefix.length()).trim()));
                } catch (NumberFormatException ignored) {
                    // kode non-numerik tidak dipakai untuk penomoran
                }
            }
        }
        return String.format("%s%03d", prefix, max + 1);
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    // --------------------------------------------------------------- patients

    public List<Row> patients(String search) {
        List<Row> rows;
        if (online) {
            rows = query("SELECT id, name, phone, birth_date AS \"birthDate\" FROM patients ORDER BY id");
        } else {
            rows = new ArrayList<>(patients);
        }
        if (search == null || search.isBlank()) {
            return rows;
        }
        String needle = search.trim().toLowerCase();
        List<Row> filtered = new ArrayList<>();
        for (Row row : rows) {
            String name = String.valueOf(row.getOrDefault("name", "")).toLowerCase();
            String id = String.valueOf(row.getOrDefault("id", "")).toLowerCase();
            if (name.contains(needle) || id.contains(needle)) {
                filtered.add(row);
            }
        }
        return filtered;
    }

    public Row addPatient(String name, String phone, String birthDate) {
        if (text(name).isEmpty()) {
            throw new IllegalArgumentException("Nama pasien wajib diisi.");
        }
        List<String> ids = new ArrayList<>();
        for (Row row : patients(null)) {
            ids.add(String.valueOf(row.get("id")));
        }
        String id = nextCode(ids, "P");
        Row row = new Row().put("id", id).put("name", text(name)).put("phone", text(phone)).put("birthDate", text(birthDate));
        if (online) {
            update("INSERT INTO patients (id, name, phone, birth_date) VALUES (?, ?, ?, ?)",
                    id, text(name), text(phone), text(birthDate));
        } else {
            patients.add(row);
        }
        return row;
    }

    public List<Row> patientAppointments(String patientId) {
        return filterAppointments("patientId", patientId);
    }

    // ---------------------------------------------------------------- doctors

    public List<Row> doctors() {
        if (online) {
            return query("SELECT id, name, specialization, available, schedule FROM doctors ORDER BY id");
        }
        return new ArrayList<>(doctors);
    }

    public Row addDoctor(String name, String specialization, boolean available, String schedule) {
        if (text(name).isEmpty()) {
            throw new IllegalArgumentException("Nama dokter wajib diisi.");
        }
        List<String> ids = new ArrayList<>();
        for (Row row : doctors()) {
            ids.add(String.valueOf(row.get("id")));
        }
        String id = nextCode(ids, "D");
        Row row = new Row().put("id", id).put("name", text(name))
                .put("specialization", text(specialization)).put("available", available)
                .put("schedule", text(schedule));
        if (online) {
            update("INSERT INTO doctors (id, name, specialization, available, schedule) VALUES (?, ?, ?, ?, ?)",
                    id, text(name), text(specialization), available, text(schedule));
        } else {
            doctors.add(row);
        }
        return row;
    }

    public void deleteDoctor(String doctorId) {
        Row target = findDoctor(doctorId);
        if (target == null) {
            throw new IllegalArgumentException("Dokter tidak ditemukan.");
        }
        for (Row row : appointmentRows()) {
            if (doctorId.equals(row.get("doctorId")) && !"CANCELLED".equals(row.get("status"))) {
                throw new IllegalArgumentException("Dokter masih memiliki appointment. Batalkan appointment dokter ini dulu.");
            }
        }
        if (online) {
            update("DELETE FROM doctors WHERE id = ?", doctorId);
        } else {
            doctors.removeIf(row -> doctorId.equals(row.get("id")));
        }
    }

    public Row findDoctor(String doctorId) {
        for (Row row : doctors()) {
            if (doctorId != null && doctorId.equals(row.get("id"))) {
                return row;
            }
        }
        return null;
    }

    // ----------------------------------------------------------- appointments

    private List<Row> appointmentRows() {
        if (online) {
            return query("SELECT a.id, a.patient_id AS \"patientId\", p.name AS \"patientName\", "
                    + "a.doctor_id AS \"doctorId\", d.name AS \"doctorName\", a.service, a.schedule, a.status "
                    + "FROM appointments a LEFT JOIN patients p ON p.id = a.patient_id "
                    + "LEFT JOIN doctors d ON d.id = a.doctor_id ORDER BY a.schedule");
        }
        return new ArrayList<>(appointments);
    }

    public List<Row> appointments() {
        return appointmentRows();
    }

    public Row summaryCounts() {
        List<Row> rows = query("SELECT "
                + "(SELECT COUNT(*) FROM patients) AS patients, "
                + "(SELECT COUNT(*) FROM doctors) AS doctors, "
                + "(SELECT COUNT(*) FROM appointments) AS appointments, "
                + "(SELECT COUNT(*) FROM queues WHERE status = 'WAITING') AS waiting, "
                + "(SELECT COALESCE(SUM(amount), 0) FROM payments WHERE status = 'PAID') AS revenue");
        return rows.isEmpty() ? new Row() : rows.get(0);
    }

    public List<Row> recentAppointments(int limit) {
        return query("SELECT a.id, a.patient_id AS \"patientId\", p.name AS \"patientName\", "
                + "a.doctor_id AS \"doctorId\", d.name AS \"doctorName\", a.service, a.schedule, a.status, "
                + "COALESCE((SELECT q.status FROM queues q WHERE q.appointment_id = a.id ORDER BY q.id LIMIT 1), '') AS \"queueStatus\" "
                + "FROM appointments a LEFT JOIN patients p ON p.id = a.patient_id "
                + "LEFT JOIN doctors d ON d.id = a.doctor_id "
                + "ORDER BY a.schedule DESC LIMIT ?", limit);
    }

    private List<Row> filterAppointments(String key, String value) {
        List<Row> rows = new ArrayList<>();
        for (Row row : appointmentRows()) {
            if (value != null && value.equals(row.get(key))) {
                rows.add(row);
            }
        }
        return rows;
    }

    public Row findAppointment(String appointmentId) {
        for (Row row : appointmentRows()) {
            if (appointmentId != null && appointmentId.equals(row.get("id"))) {
                return row;
            }
        }
        return null;
    }

    public Row validateSchedule(String doctorId, String date, String time) {
        Row result = new Row().put("available", false).put("message", "");
        Row doctor = findDoctor(doctorId);
        if (doctor == null) {
            result.put("message", "Dokter tidak ditemukan.");
            return result;
        }
        String window = practiceWindow(doctor);
        String stamp;
        try {
            LocalDateTime slot = LocalDateTime.parse(text(date) + "T" + text(time));
            stamp = slot.format(STAMP);
        } catch (RuntimeException e) {
            result.put("message", "Tanggal dan waktu belum lengkap.");
            return result;
        }
        for (Row row : appointmentRows()) {
            if (doctorId.equals(row.get("doctorId")) && stamp.equals(row.get("schedule"))
                    && !"CANCELLED".equals(row.get("status"))) {
                result.put("message", "Pilihan " + text(time) + " bentrok dengan "
                        + row.get("id") + ". Pilih waktu / dokter lain, lalu validasi ulang.");
                return result;
            }
        }
        if (!withinPracticeHours(doctor, date, time)) {
            result.put("message", "Dokter berada di luar waktu praktik " + (window.isEmpty() ? "terdaftar" : window)
                    + ". Pilih waktu lain, lalu validasi ulang.");
            return result;
        }
        result.put("available", true);
        result.put("message", "Dokter berada dalam waktu praktik dan pilihan waktu tidak bentrok.");
        return result;
    }

    private String practiceWindow(Row doctor) {
        String schedule = String.valueOf(doctor.getOrDefault("schedule", ""));
        String[] lines = schedule.split("\n");
        return lines.length > 1 ? lines[1].trim() : "";
    }

    private boolean withinPracticeHours(Row doctor, String date, String time) {
        String window = practiceWindow(doctor);
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\d{1,2})[.:](\\d{2})\\s*[–\\-]\\s*(\\d{1,2})[.:](\\d{2})")
                .matcher(window);
        if (!matcher.find()) {
            return true;
        }
        try {
            int start = Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2));
            int end = Integer.parseInt(matcher.group(3)) * 60 + Integer.parseInt(matcher.group(4));
            String[] parts = text(time).split("[:.]");
            int slot = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
            return slot >= start && slot <= end;
        } catch (RuntimeException e) {
            return true;
        }
    }

    public Row createAppointment(String patientId, String doctorId, String service, String date, String time) {
        if (text(patientId).isEmpty() || text(doctorId).isEmpty()) {
            throw new IllegalArgumentException("Pasien dan dokter wajib dipilih.");
        }
        if (!FEES.containsKey(text(service))) {
            throw new IllegalArgumentException("Layanan wajib dipilih.");
        }
        boolean patientFound = false;
        for (Row row : patients(null)) {
            if (text(patientId).equals(row.get("id"))) {
                patientFound = true;
            }
        }
        if (!patientFound) {
            throw new IllegalArgumentException("Pasien tidak ditemukan.");
        }
        Row check = validateSchedule(doctorId, date, time);
        if (!Boolean.TRUE.equals(check.get("available"))) {
            throw new ScheduleException(String.valueOf(check.get("message")));
        }
        String stamp = LocalDateTime.parse(text(date) + "T" + text(time)).format(STAMP);
        List<String> ids = new ArrayList<>();
        for (Row row : appointmentRows()) {
            ids.add(String.valueOf(row.get("id")));
        }
        String id = nextCode(ids, "A");
        if (online) {
            update("INSERT INTO appointments (id, patient_id, doctor_id, schedule, status, service) VALUES (?, ?, ?, ?, ?, ?)",
                    id, text(patientId), text(doctorId), stamp, "SCHEDULED", text(service));
        } else {
            Row doctor = findDoctor(doctorId);
            Row patient = null;
            for (Row row : patients) {
                if (text(patientId).equals(row.get("id"))) {
                    patient = row;
                }
            }
            appointments.add(new Row().put("id", id).put("patientId", text(patientId))
                    .put("patientName", patient == null ? "" : patient.get("name"))
                    .put("doctorId", text(doctorId)).put("doctorName", doctor == null ? "" : doctor.get("name"))
                    .put("service", text(service)).put("schedule", stamp).put("status", "SCHEDULED"));
        }
        enqueueForAppointment(id, text(patientId));
        return findAppointment(id);
    }

    private void enqueueForAppointment(String appointmentId, String patientId) {
        for (Row row : queues()) {
            if (appointmentId.equals(row.get("appointmentId")) && !"DONE".equals(row.get("status"))) {
                return;
            }
        }
        if (online) {
            insertReturningId(
                    "INSERT INTO queues (patient_id, appointment_id, status) VALUES (?, ?, 'WAITING') RETURNING id",
                    patientId, appointmentId);
            return;
        }
        Row appointment = findAppointment(appointmentId);
        int id = 1;
        for (Row row : queues) {
            id = Math.max(id, ((Number) row.get("id")).intValue() + 1);
        }
        queues.add(new Row().put("id", id).put("patientId", patientId)
                .put("patientName", appointment == null ? "" : appointment.get("patientName"))
                .put("appointmentId", appointmentId)
                .put("doctorName", appointment == null ? "" : appointment.get("doctorName"))
                .put("status", "WAITING")
                .put("createdAt", LocalDateTime.now().format(STAMP)));
    }

    public void setAppointmentStatus(String appointmentId, String status) {
        Row row = findAppointment(appointmentId);
        if (row == null) {
            throw new IllegalArgumentException("Appointment tidak ditemukan.");
        }
        if (online) {
            update("UPDATE appointments SET status = ? WHERE id = ?", status, appointmentId);
            if ("COMPLETED".equals(status)) {
                update("UPDATE queues SET status = 'DONE' WHERE appointment_id = ?", appointmentId);
            }
        } else {
            row.put("status", status);
            if ("COMPLETED".equals(status)) {
                for (Row queue : queues) {
                    if (appointmentId.equals(queue.get("appointmentId"))) {
                        queue.put("status", "DONE");
                    }
                }
            }
        }
    }

    public static class ScheduleException extends RuntimeException {
        public ScheduleException(String message) {
            super(message);
        }
    }

    // ----------------------------------------------------------------- queues

    public List<Row> queues() {
        List<Row> rows;
        if (online) {
            rows = query("SELECT q.id, q.patient_id AS \"patientId\", p.name AS \"patientName\", "
                    + "q.appointment_id AS \"appointmentId\", d.name AS \"doctorName\", "
                    + "COALESCE(q.status, 'WAITING') AS status, q.created_at AS \"createdAt\" "
                    + "FROM queues q LEFT JOIN patients p ON p.id = q.patient_id "
                    + "LEFT JOIN appointments a ON a.id = q.appointment_id "
                    + "LEFT JOIN doctors d ON d.id = a.doctor_id ORDER BY q.id");
        } else {
            rows = new ArrayList<>(queues);
        }
        List<Row> ordered = new ArrayList<>();
        List<Row> called = new ArrayList<>();
        for (Row row : rows) {
            if ("WAITING".equals(row.get("status"))) {
                ordered.add(row);
            } else {
                called.add(row);
            }
        }
        List<Row> result = new ArrayList<>();
        int position = 1;
        for (Row row : ordered) {
            row.put("position", position++);
            result.add(row);
        }
        for (Row row : called) {
            row.put("position", 0);
            result.add(row);
        }
        return result;
    }

    public Row addQueue(String patientId, String appointmentId) {
        if (text(patientId).isEmpty()) {
            throw new IllegalArgumentException("Pilih appointment pasien terlebih dahulu.");
        }
        for (Row row : queues()) {
            if (patientId.equals(row.get("patientId")) && !"DONE".equals(row.get("status"))) {
                throw new IllegalArgumentException("Pasien sudah berada dalam antrean.");
            }
        }
        Row appointment = findAppointment(appointmentId);
        int id;
        if (online) {
            id = insertReturningId(
                    "INSERT INTO queues (patient_id, appointment_id, status) VALUES (?, ?, 'WAITING') RETURNING id",
                    text(patientId), text(appointmentId));
        } else {
            id = 1;
            for (Row row : queues) {
                id = Math.max(id, ((Number) row.get("id")).intValue() + 1);
            }
            queues.add(new Row().put("id", id).put("patientId", text(patientId))
                    .put("patientName", appointment == null ? "" : appointment.get("patientName"))
                    .put("appointmentId", text(appointmentId))
                    .put("doctorName", appointment == null ? "" : appointment.get("doctorName"))
                    .put("status", "WAITING")
                    .put("createdAt", LocalDateTime.now().format(STAMP)));
        }
        for (Row row : queues()) {
            if (row.get("id") instanceof Number n && n.intValue() == id) {
                return row;
            }
        }
        return null;
    }

    public void deleteQueue(int id) {
        Row target = null;
        for (Row row : queues()) {
            if (row.get("id") instanceof Number number && number.intValue() == id) {
                target = row;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Antrean tidak ditemukan.");
        }
        if (online) {
            update("DELETE FROM queues WHERE id = ?", id);
        } else {
            queues.removeIf(row -> row.get("id") instanceof Number number && number.intValue() == id);
        }
    }

    public Row callNext() {
        Row next = null;
        for (Row row : queues()) {
            if ("WAITING".equals(row.get("status"))) {
                next = row;
                break;
            }
        }
        if (next == null) {
            throw new IllegalArgumentException("Antrean kosong.");
        }
        if (online) {
            update("UPDATE queues SET status = 'DONE' WHERE status = 'CALLED'");
            update("UPDATE queues SET status = 'CALLED' WHERE id = ?", next.get("id"));
        } else {
            for (Row row : queues) {
                if ("CALLED".equals(row.get("status"))) {
                    row.put("status", "DONE");
                }
                if (next.get("id").equals(row.get("id"))) {
                    row.put("status", "CALLED");
                }
            }
        }
        for (Row row : queues()) {
            if (next.get("id").equals(row.get("id"))) {
                return row;
            }
        }
        return null;
    }

    public Row currentCall() {
        for (Row row : queues()) {
            if ("CALLED".equals(row.get("status"))) {
                return row;
            }
        }
        return null;
    }

    // --------------------------------------------------------------- payments

    public List<Row> payments() {
        if (online) {
            return query("SELECT pay.id, pay.appointment_id AS \"appointmentId\", a.patient_id AS \"patientId\", "
                    + "p.name AS \"patientName\", COALESCE(a.service, 'Konsultasi') AS service, "
                    + "pay.amount, pay.method, pay.status FROM payments pay "
                    + "LEFT JOIN appointments a ON a.id = pay.appointment_id "
                    + "LEFT JOIN patients p ON p.id = a.patient_id ORDER BY pay.id");
        }
        return new ArrayList<>(payments);
    }

    public Row addPayment(String appointmentId, String method) {
        Row appointment = findAppointment(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment tidak ditemukan.");
        }
        if (!"COMPLETED".equals(appointment.get("status"))) {
            throw new IllegalArgumentException("Pembayaran hanya untuk appointment selesai.");
        }
        if (paymentFor(appointmentId) != null) {
            throw new IllegalArgumentException("Appointment sudah lunas.");
        }
        if (text(method).isEmpty()) {
            throw new IllegalArgumentException("Metode pembayaran wajib dipilih.");
        }
        BigDecimal amount = FEES.getOrDefault(String.valueOf(appointment.get("service")), new BigDecimal("150000"));
        List<String> ids = new ArrayList<>();
        for (Row row : payments()) {
            ids.add(String.valueOf(row.get("id")));
        }
        String id = nextCode(ids, "PAY");
        if (online) {
            update("INSERT INTO payments (id, appointment_id, amount, method, status) VALUES (?, ?, ?, ?, 'PAID')",
                    id, appointmentId, amount, text(method));
        } else {
            payments.add(new Row().put("id", id).put("appointmentId", appointmentId)
                    .put("patientId", appointment.get("patientId"))
                    .put("patientName", appointment.get("patientName"))
                    .put("service", appointment.get("service"))
                    .put("amount", amount).put("method", text(method)).put("status", "PAID"));
        }
        return paymentFor(appointmentId);
    }

    public Row paymentFor(String appointmentId) {
        for (Row row : payments()) {
            if (appointmentId != null && appointmentId.equals(row.get("appointmentId"))
                    && "PAID".equals(row.get("status"))) {
                return row;
            }
        }
        return null;
    }
}
