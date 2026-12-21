package com.klinik.model;

import com.klinik.i18n.Dil;

/** Klinik / uzmanlık alanı (Kardiyoloji, Dahiliye ...). */
public class Brans {

    private int id;
    private String ad;

    public Brans() {
    }

    public Brans(String ad) {
        setAd(ad);
    }

    public Brans(int id, String ad) {
        this.id = id;
        setAd(ad);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        if (ad == null || ad.isBlank()) {
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t("alan.klinikAdi")));
        }
        this.ad = ad.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Brans diger)) {
            return false;
        }
        return id != 0 && id == diger.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    /** JComboBox gibi bileşenler nesneyi ekranda toString() ile gösterir. */
    @Override
    public String toString() {
        return ad;
    }
}
