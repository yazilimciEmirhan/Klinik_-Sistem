package com.klinik;

import java.util.List;

import com.klinik.dao.DoktorDao;
import com.klinik.dao.HastaneDao;
import com.klinik.exception.IsKuraliException;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Doktor;
import com.klinik.model.Hasta;
import com.klinik.model.Kullanici;
import com.klinik.service.GirisService;
import com.klinik.service.RandevuService;

/**
 * Arayüzü açmadan veritabanı ve servislerin çalıştığını konsolda doğrulamak için.
 * Eclipse'te bu dosyaya sağ tık > Run As > Java Application.
 */
public class BaglantiTesti {

    public static void main(String[] args) {
        Dil.ayarla(Dil.Secenek.TURKCE);
        try {
            System.out.println("Hastane sayısı: " + new HastaneDao().tumunuGetir().size());
            List<Doktor> doktorlar = new DoktorDao().tumunuGetir();
            System.out.println("Doktor sayısı : " + doktorlar.size());

            GirisService giris = new GirisService();
            for (String[] bilgi : new String[][] {
                    { "admin", "admin123" }, { "dr.ayse", "doktor123" }, { "10000000146", "hasta123" } }) {
                Kullanici k = giris.girisYap(bilgi[0], bilgi[1]);
                // Aynı değişken tipi (Kullanici), farklı gerçek nesneler: çok biçimlilik
                System.out.println("Giriş OK -> " + k.getGorunenAd() + " | " + k.getRol().getAciklama()
                        + " | sınıf: " + k.getClass().getSimpleName());
            }

            Doktor ayse = (Doktor) giris.girisYap("dr.ayse", "doktor123");
            System.out.println(ayse + " - " + ayse.getHastane().getAd() + " (" + ayse.getHastane().getKonum() + ")");
            System.out.println("En yakın boş gün: " + new RandevuService().enYakinMusaitGun(ayse).orElse(null));

            Hasta ali = (Hasta) giris.girisYap("10000000146", "hasta123");
            System.out.println(ali.getGorunenAd() + " randevuları: " + new RandevuService().hastaninRandevulari(ali).size());
            System.out.println("\nHer şey çalışıyor.");
        } catch (VeritabaniException e) {
            System.err.println("VERİTABANI HATASI: " + e.getMessage());
            System.err.println("Sebep: " + e.getCause().getMessage());
            System.err.println("Kontrol edin: MySQL çalışıyor mu? sql/klinik_db.sql çalıştırıldı mı? "
                    + "db.properties'teki şifre doğru mu?");
        } catch (IsKuraliException e) {
            System.err.println("Beklenmeyen giriş hatası: " + e.getMessage());
        }
    }

    private BaglantiTesti() {
    }

}
