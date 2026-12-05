package model;

import java.util.ArrayDeque;
import java.util.Queue;

public class QueueManager {
    private final Queue<Patient> antrean;
    private int nomorBerikutnya;

    public QueueManager() {
        this.antrean = new ArrayDeque<>();
        this.nomorBerikutnya = 1;
    }

    public int tambahKeAntrean(Patient pasien) {
        if (pasien == null) {
            throw new IllegalArgumentException("Data pasien tidak boleh null.");
        }
        antrean.offer(pasien);
        int nomorAntrean = nomorBerikutnya;
        nomorBerikutnya++;
        return nomorAntrean;
    }

    public Patient panggilBerikutnya() {
        if (antrean.isEmpty()) {
            throw new IllegalStateException("Antrean kosong.");
        }
        return antrean.poll();
    }

    public int getPosisiAntrean(Patient pasien) {
        if (pasien == null || antrean.isEmpty()) {
            return -1;
        }
        int posisi = 1;
        for (Patient item : antrean) {
            if (item.equals(pasien) || item.getId().equals(pasien.getId())) {
                return posisi;
            }
            posisi++;
        }
        return -1;
    }

    public int getJumlahAntrean() {
        return antrean.size();
    }
}