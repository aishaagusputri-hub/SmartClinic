package model;

import java.time.LocalDateTime;

public class Appointment {
    private final String id;
    private final LocalDateTime waktu;
    private String status;
    private final Patient pasien;
    private final Doctor dokter;
    private final MedicalService layanan;

    public Appointment(
            String id,
            LocalDateTime waktu,
            Patient pasien,
            Doctor dokter,
            MedicalService layanan
    ) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("ID janji temu tidak boleh kosong.");
        }
        if (waktu == null) {
            throw new IllegalArgumentException("Waktu janji temu tidak boleh kosong.");
        }
        if (pasien == null) {
            throw new IllegalArgumentException("Data pasien tidak boleh null.");
        }
        if (dokter == null) {
            throw new IllegalArgumentException("Data dokter tidak boleh null.");
        }
        if (layanan == null) {
            throw new IllegalArgumentException("Data layanan tidak boleh null.");
        }
        this.id = id.trim();
        this.waktu = waktu;
        this.status = "Dijadwalkan";
        this.pasien = pasien;
        this.dokter = dokter;
        this.layanan = layanan;
    }

    public void jadwalkan() {
        if (waktu.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Waktu janji temu sudah lewat.");
        }
        if (!dokter.isTersedia(waktu)) {
            throw new IllegalStateException("Dokter tidak tersedia pada waktu tersebut.");
        }
        this.status = "Dijadwalkan";
        dokter.tambahJadwal(this);
        pasien.tambahKunjungan(this);
    }

    public void batalkan() {
        this.status = "Batal";
    }

    public void selesaikan() {
        this.status = "Selesai";
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public String getStatus() {
        return status;
    }

    public Patient getPasien() {
        return pasien;
    }

    public Doctor getDokter() {
        return dokter;
    }

    public MedicalService getLayanan() {
        return layanan;
    }
}