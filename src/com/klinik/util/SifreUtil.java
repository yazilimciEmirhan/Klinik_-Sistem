package com.klinik.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Şifreleri veritabanına düz metin olarak değil, "tuz$özet" biçiminde kaydeder.
 *
 * Tuz (salt): her kullanıcı için rastgele üretilen bir değerdir; aynı şifreye sahip
 * iki kullanıcının özetleri farklı çıkar. Özet: SHA-256(tuz + şifre).
 * Bu biçim, SQL dosyasındaki örnek verilerde MySQL'in SHA2() fonksiyonuyla da üretilebiliyor.
 *
 * Not: Gerçek sistemlerde BCrypt/Argon2 gibi yavaş algoritmalar tercih edilir;
 * ders projesi için ek kütüphane gerektirmeyen SHA-256 yeterlidir.
 */
public final class SifreUtil {

    private static final SecureRandom RASTGELE = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private SifreUtil() {
    }

    public static String hashle(String sifre) {
        byte[] tuzBaytlari = new byte[8];
        RASTGELE.nextBytes(tuzBaytlari);
        String tuz = HEX.formatHex(tuzBaytlari);
        return tuz + "$" + sha256(tuz + sifre);
    }

    public static boolean dogrula(String sifre, String kayitliHash) {
        if (sifre == null || kayitliHash == null) {
            return false;
        }
        int ayirac = kayitliHash.indexOf('$');
        if (ayirac < 0) {
            return false;
        }
        String tuz = kayitliHash.substring(0, ayirac);
        String beklenen = kayitliHash.substring(ayirac + 1);
        // Zamanlama saldırılarına karşı sabit sürede karşılaştırma
        return MessageDigest.isEqual(
                beklenen.getBytes(StandardCharsets.UTF_8),
                sha256(tuz + sifre).getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(String metin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HEX.formatHex(md.digest(metin.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 bu Java sürümünde yok", e);
        }
    }
}
