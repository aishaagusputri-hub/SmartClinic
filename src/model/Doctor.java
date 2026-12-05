package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Doctor extends Person {
    private String spesialisasi;
    private String jadwalPraktik;
    private final List<Appointment> jadwal;

    public Doctor(
            String id,
            String nama,
            int umur,
            String noTelepon,
            String spesialisasi,
            String jadwalPraktik
    ) {
        super(id, nama, umur, noTelepon);
        if (spesialisasi == null || spesialisasi.trim().isEmpty()) {
            throw new IllegalArgumentException("Spesialisasi dokter tidak boleh kosong.");
        }
        if (jadwalPraktik == null || jadwalPraktik.trim().isEmpty()) {
            throw new IllegalArgumentException("Jadwal praktik dokter tidak boleh kosong.");
        }
        this.spesialisasi = spesialisasi.trim();
        this.jadwalPraktik = jadwalPraktik.trim();
        this.jadwal = new ArrayList<>();
    }

    @Override
    public String tampilkanInfo() {
        return "Dokter: " + nama + " (ID " + id + ") - " + spesialisasi + ", praktik: " + jadwalPraktik;
    }

    public boolean isTersedia(LocalDateTime waktu) {
        if (waktu == null) {
            return false;
        }
        for (Appointment janji : jadwal) {
            boolean dibatalkan = "Batal".equalsIgnoreCase(janji.getStatus());
            if (!dibatalkan && waktu.equals(janji.getWaktu())) {
                return false;
            }
        }
        return true;
    }

    public void tambahJadwal(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Data janji tidak boleh null.");
        }
        if (!isTersedia(appointment.getWaktu()) && !jadwal.contains(appointment)) {
            throw new IllegalStateException("Dokter tidak tersedia pada waktu tersebut.");
        }
        if (!jadwal.contains(appointment)) {
            jadwal.add(appointment);
        }
    }

    public String getSpesialisasi() {
        return spesialisasi;
    }

    public void setSpesialisasi(String spesialisasi) {
        if (spesialisasi != null && !spesialisasi.trim().isEmpty()) {
            this.spesialisasi = spesialisasi.trim();
        }
    }

    public String getJadwalPraktik() {
        return jadwalPraktik;
    }

    public void setJadwalPraktik(String jadwalPraktik) {
        if (jadwalPraktik != null && !jadwalPraktik.trim().isEmpty()) {
            this.jadwalPraktik = jadwalPraktik.trim();
        }
    }

    public List<Appointment> getJadwal() {
        return Collections.unmodifiableList(jadwal);
    }
}