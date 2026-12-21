package com.klinik.ui;

import com.klinik.model.Doktor;
import com.klinik.model.Hasta;
import com.klinik.model.Kullanici;
import com.klinik.model.Yonetici;

/**
 * Kullanıcının rolüne göre doğru ana pencereyi oluşturur ("Factory" tasarım deseni).
 * Hem girişten sonra hem de dil değiştirilince pencere yeniden kurulurken kullanılır.
 *
 * Çok biçimliliğin arayüzdeki karşılığı: elimizde yalnızca "Kullanici" vardır,
 * nesnenin gerçek tipine göre farklı bir pencere açılır.
 */
public final class PencereFabrikasi {

    private PencereFabrikasi() {
    }

    public static AnaPencere<?> olustur(Kullanici k) {
        return switch (k.getRol()) {
            case HASTA -> new HastaPenceresi((Hasta) k);
            case DOKTOR -> new DoktorPenceresi((Doktor) k);
            case YONETICI -> new YoneticiPenceresi((Yonetici) k);
        };
    }
}
