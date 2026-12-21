package com.klinik.model;

import com.klinik.i18n.Dil;

/** Hastane, doktor ve klinik tanımlarını yöneten kullanıcı. Ek alanı yok, yalnızca davranışı farklı. */
public class Yonetici extends Kullanici {

    public Yonetici() {
    }

    public Yonetici(String kullaniciAdi, String ad, String soyad) {
        super(kullaniciAdi, ad, soyad);
    }

    @Override
    public Rol getRol() {
        return Rol.YONETICI;
    }

    @Override
    public String getGorunenAd() {
        return getTamAd() + " (" + Dil.t("rol.YONETICI") + ")";
    }
}
