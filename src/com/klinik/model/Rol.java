package com.klinik.model;

import com.klinik.i18n.Dil;

/**
 * Sistemdeki kullanıcı rolleri.
 * Veritabanındaki kullanicilar.rol ENUM sütunuyla birebir aynı isimlere sahiptir.
 */
public enum Rol {
    YONETICI,
    DOKTOR,
    HASTA;

    /** Seçili dildeki adı: "Doktor" / "Doctor". */
    public String getAciklama() {
        return Dil.t("rol." + name());
    }
}
