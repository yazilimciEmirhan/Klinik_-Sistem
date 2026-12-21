package com.klinik.model;

import com.klinik.i18n.Dil;

/** Hastane türleri; veritabanındaki hastaneler.tur ENUM sütunuyla aynı isimler. */
public enum HastaneTuru {
    SEHIR,
    EGITIM_ARASTIRMA,
    DEVLET;

    public String getAciklama() {
        return Dil.t("hastaneTuru." + name());
    }

    @Override
    public String toString() {
        return getAciklama();
    }
}
