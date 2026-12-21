package com.klinik.model;

import com.klinik.i18n.Dil;

/** Hastane: adı, türü ve bulunduğu ilçe (ilçe üzerinden il de bilinir). */
public class Hastane {

    private int id;
    private String ad;
    private HastaneTuru tur;
    private Ilce ilce;

    public Hastane() {
    }

    public Hastane(String ad, HastaneTuru tur, Ilce ilce) {
        setAd(ad);
        setTur(tur);
        setIlce(ilce);
    }

    /** "Kadıköy / İstanbul" */
    public String getKonum() {
        return ilce == null ? "" : ilce.ad() + " / " + ilce.il().ad();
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
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t("alan.hastaneAdi")));
        }
        this.ad = ad.trim();
    }

    public HastaneTuru getTur() {
        return tur;
    }

    public void setTur(HastaneTuru tur) {
        if (tur == null) {
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t("alan.hastaneTuru")));
        }
        this.tur = tur;
    }

    public Ilce getIlce() {
        return ilce;
    }

    public void setIlce(Ilce ilce) {
        if (ilce == null) {
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t("alan.ilce")));
        }
        this.ilce = ilce;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Hastane h && id != 0 && id == h.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return ad;
    }
}
