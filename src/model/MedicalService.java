package model;

public abstract class MedicalService {
    protected String kode;
    protected String namaLayanan;
    protected double biayaDasar;

    public MedicalService(String kode, String namaLayanan, double biayaDasar) {
        if (kode == null || kode.trim().isEmpty()) {
            throw new IllegalArgumentException("Kode layanan tidak boleh kosong.");
        }
        if (namaLayanan == null || namaLayanan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama layanan tidak boleh kosong.");
        }
        if (biayaDasar < 0) {
            throw new IllegalArgumentException("Biaya dasar tidak boleh negatif.");
        }
        this.kode = kode.trim();
        this.namaLayanan = namaLayanan.trim();
        this.biayaDasar = biayaDasar;
    }

    public abstract double hitungBiaya();

    public String getKode() {
        return kode;
    }

    public String getNamaLayanan() {
        return namaLayanan;
    }

    public double getBiayaDasar() {
        return biayaDasar;
    }
}