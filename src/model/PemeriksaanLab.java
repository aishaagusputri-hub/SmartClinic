package model;

public class PemeriksaanLab extends MedicalService {
    private double biayaAlat;

    public PemeriksaanLab(String kode, String namaLayanan, double biayaDasar, double biayaAlat) {
        super(kode, namaLayanan, biayaDasar);
        if (biayaAlat < 0) {
            throw new IllegalArgumentException("Biaya alat tidak boleh negatif.");
        }
        this.biayaAlat = biayaAlat;
    }

    @Override
    public double hitungBiaya() {
        return biayaDasar + biayaAlat;
    }

    public double getBiayaAlat() {
        return biayaAlat;
    }
}