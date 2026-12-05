package model;

import interfaces.DapatDilaporkan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ClinicReport implements DapatDilaporkan {
    private final List<Appointment> semuaJanji;
    private final List<PaymentRecord> semuaPembayaran;

    public ClinicReport() {
        this.semuaJanji = new ArrayList<>();
        this.semuaPembayaran = new ArrayList<>();
    }

    public void tambahJanji(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Data janji tidak boleh null.");
        }
        if (!semuaJanji.contains(appointment)) {
            semuaJanji.add(appointment);
        }
    }

    public void tambahPembayaran(PaymentRecord paymentRecord) {
        if (paymentRecord == null) {
            throw new IllegalArgumentException("Data pembayaran tidak boleh null.");
        }
        if (!semuaPembayaran.contains(paymentRecord)) {
            semuaPembayaran.add(paymentRecord);
        }
    }

    public int hitungJumlahPasien() {
        Set<String> idPasienUnik = new HashSet<>();
        for (Appointment janji : semuaJanji) {
            if (janji != null && janji.getPasien() != null && janji.getPasien().getId() != null) {
                idPasienUnik.add(janji.getPasien().getId());
            }
        }
        return idPasienUnik.size();
    }

    public double hitungTotalPendapatan() {
        double total = 0.0;
        for (PaymentRecord bayar : semuaPembayaran) {
            if (bayar != null && bayar.isLunas()) {
                total += bayar.hitungTotal();
            }
        }
        return total;
    }

    @Override
    public String buatLaporan() {
        return "=== LAPORAN SMARTCLINIC ==="
                + "\nJumlah Pasien Unik : " + hitungJumlahPasien()
                + "\nTotal Janji Temu   : " + semuaJanji.size()
                + "\nTotal Pendapatan   : Rp " + String.format("%,.0f", hitungTotalPendapatan());
    }

    public List<Appointment> getSemuaJanji() {
        return semuaJanji;
    }

    public List<PaymentRecord> getSemuaPembayaran() {
        return semuaPembayaran;
    }
}