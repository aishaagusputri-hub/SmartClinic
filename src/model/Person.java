package model;

public abstract class Person {
    protected String id;
    protected String nama;
    protected int umur;
    protected String noTelepon;

    public Person(String id, String nama, int umur, String noTelepon) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID tidak boleh kosong atau null.");
        }
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama tidak boleh kosong atau null.");
        }
        if (umur < 0) {
            throw new IllegalArgumentException("Umur tidak boleh negatif.");
        }
        this.id = id.trim();
        this.nama = nama.trim();
        this.umur = umur;
        this.noTelepon = noTelepon != null ? noTelepon.trim() : "";
    }

    public abstract String tampilkanInfo();

    public String getId() {
        return id;
    }

    public String getNama() {
        return nama;
    }

    public int getUmur() {
        return umur;
    }

    public String getNoTelepon() {
        return noTelepon;
    }

    public void setNoTelepon(String noTelepon) {
        this.noTelepon = noTelepon != null ? noTelepon.trim() : "";
    }
}