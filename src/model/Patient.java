package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Patient extends Person {
    private String riwayatPenyakit;
    private final List<Appointment> riwayatKunjungan;

    public Patient(String id, String nama, int umur, String noTelepon, String riwayatPenyakit) {
        super(id, nama, umur, noTelepon);
        this.riwayatPenyakit = (riwayatPenyakit != null && !riwayatPenyakit.isBlank())
                ? riwayatPenyakit.trim()
                : "Tidak ada";
        this.riwayatKunjungan = new ArrayList<>();
    }

    @Override
    public String tampilkanInfo() {
        return "Pasien: " + nama + " (ID " + id + ", " + umur + " th) - Riwayat: " + riwayatPenyakit;
    }

    public void tambahKunjungan(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Data janji kunjungan tidak boleh null.");
        }
        if (!riwayatKunjungan.contains(appointment)) {
            riwayatKunjungan.add(appointment);
        }
    }

    public String getRiwayatPenyakit() {
        return riwayatPenyakit;
    }

    public void setRiwayatPenyakit(String riwayatPenyakit) {
        this.riwayatPenyakit = (riwayatPenyakit != null && !riwayatPenyakit.isBlank())
                ? riwayatPenyakit.trim()
                : "Tidak ada";
    }

    public List<Appointment> getRiwayatKunjungan() {
        return Collections.unmodifiableList(riwayatKunjungan);
    }
}