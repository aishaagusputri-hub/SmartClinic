package model;

public class Konsultasi extends MedicalService {
    private double biayaDokter;

    public Konsultasi(String kode, String namaLayanan, double biayaDasar, double biayaDokter) {
        super(kode, namaLayanan, biayaDasar);
        if (biayaDokter < 0) {
            throw new IllegalArgumentException("Biaya dokter tidak boleh negatif.");
        }
        this.biayaDokter = biayaDokter;
    }

    @Override
    public double hitungBiaya() {
        return biayaDasar + biayaDokter;
    }

    public double getBiayaDokter() {
        return biayaDokter;
    }
}