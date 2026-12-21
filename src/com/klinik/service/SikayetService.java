package com.klinik.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.klinik.dao.SikayetDao;
import com.klinik.model.AnahtarKelime;
import com.klinik.model.Brans;

/**
 * "Neyim Var?": hastanın yazdığı şikayetteki anahtar kelimelere bakarak hangi kliniğe
 * gitmesi gerektiğini önerir. Tıbbi tanı koymaz; yalnızca yönlendirme yapar.
 *
 * Yöntem: her anahtar kelime bir kliniğe bağlıdır. Şikayet metninde geçen kelimeler
 * kliniklere göre gruplanır; en çok eşleşen klinik en üstte önerilir.
 */
public class SikayetService {

    /** En fazla kaç klinik önerilir. */
    public static final int EN_FAZLA_ONERI = 3;

    /** Bir öneri: klinik ve şikayette bulunan, bu kliniğe işaret eden kelimeler. */
    public record KlinikOnerisi(Brans brans, Set<String> eslesenKelimeler) {
    }

    private final SikayetDao sikayetDao = new SikayetDao();

    public List<KlinikOnerisi> klinikOner(String sikayet) {
        if (sikayet == null || sikayet.isBlank()) {
            return List.of();
        }
        // Türkçe "İ/I" harfleri için hem Türkçe hem genel kurala göre küçük harfe çevrilir
        String turkce = sikayet.toLowerCase(Locale.of("tr", "TR"));
        String genel = sikayet.toLowerCase(Locale.ROOT);

        Map<Integer, Brans> branslar = new LinkedHashMap<>();
        Map<Integer, Set<String>> eslesmeler = new LinkedHashMap<>();
        for (AnahtarKelime ak : sikayetDao.tumAnahtarKelimeler()) {
            if (kelimeBasindaGeciyor(turkce, ak.kelime()) || kelimeBasindaGeciyor(genel, ak.kelime())) {
                int id = ak.brans().getId();
                branslar.putIfAbsent(id, ak.brans());
                eslesmeler.computeIfAbsent(id, k -> new LinkedHashSet<>()).add(ak.kelime());
            }
        }

        List<KlinikOnerisi> oneriler = new ArrayList<>();
        eslesmeler.forEach((id, kelimeler) -> oneriler.add(new KlinikOnerisi(branslar.get(id), kelimeler)));
        oneriler.sort(Comparator.comparingInt((KlinikOnerisi o) -> o.eslesenKelimeler().size()).reversed());
        return oneriler.size() > EN_FAZLA_ONERI ? oneriler.subList(0, EN_FAZLA_ONERI) : oneriler;
    }

    /**
     * Kelime, metindeki bir kelimenin BAŞINDA geçiyor mu? Kökler eklerle eşleşir ("göğs" -> "göğsümde"),
     * ama kelimenin ortasındaki tesadüfi eşleşmeler sayılmaz ("aşı" kelimesi "başım" içinde aranmaz).
     */
    private static boolean kelimeBasindaGeciyor(String metin, String kelime) {
        return Pattern.compile("(?<!\\p{L})" + Pattern.quote(kelime)).matcher(metin).find();
    }
}
