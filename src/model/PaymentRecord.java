package model;

public class PaymentRecord {
    private final String idPembayaran;
    private final Appointment appointment;
    private final double jumlah;
    private final String metode;
    private boolean lunas;

    public PaymentRecord(String idPembayaran, Appointment appointment, double jumlah, String metode) {
        if (idPembayaran == null || idPembayaran.trim().isEmpty()) {
            throw new IllegalArgumentException("ID pembayaran tidak boleh kosong.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah pembayaran harus lebih dari 0.");
        }
        if (metode == null || metode.trim().isEmpty()) {
            throw new IllegalArgumentException("Metode pembayaran tidak boleh kosong.");
        }
        this.idPembayaran = idPembayaran.trim();
        this.appointment = appointment;
        this.jumlah = jumlah;
        this.metode = metode.trim();
        this.lunas = false;
    }

    public double hitungTotal() {
        if (appointment != null && appointment.getLayanan() != null) {
            return appointment.getLayanan().hitungBiaya();
        }
        return jumlah;
    }

    public void tandaiLunas() {
        this.lunas = true;
    }

    public boolean isLunas() {
        return lunas;
    }

    public String getIdPembayaran() {
        return idPembayaran;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public double getJumlah() {
        return jumlah;
    }

    public String getMetode() {
        return metode;
    }
}