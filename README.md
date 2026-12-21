# Klinik Randevu Sistemi

Java (Swing) + MySQL ile geliştirilmiş, MHRS'nin randevu mantığından esinlenen, katmanlı mimaride bir hastane randevu uygulaması.

## Özellikler
- **Konuma göre arama:** İl → İlçe → Klinik → Hastane → Hekim; "Farketmez" seçenekleriyle. Sonuçlar en erken boş randevuya göre sıralanır.
- **Aylık takvim:** Doluluk renkleri (müsait / az yer / dolu); hekim çalışma günlerine göre açılır.
- **"Neyim Var?":** Şikayet metninden klinik önerisi.
- **Randevu bilgi fişi:** Randevu no, hastane, hekim, oda ve hatırlatmalar; yazdırılabilir.
- **Gerçekçi kurallar:**
  - Aynı klinikte tek aktif randevu
  - Randevuya gelmeyen hasta 15 gün o klinikten randevu alamaz
  - Saatine 60 dakikadan az kalan randevu iptal edilemez
- **TC ile giriş:** Hastalar TC kimlik numarasıyla giriş yapar; TC gerçek algoritmayla doğrulanır.
- **Türkçe / English dil desteği:** `ResourceBundle` ile.
- **Üç rol:**
  - Hasta
  - Doktor (Tamamlandı / Gelmedi işaretleme)
  - Yönetici (hastane, hekim ve klinik yönetimi)

## Çalıştırma
1. MySQL'i başlat: `C:\Users\mutluhan.cosar\mysql\mysql-baslat.bat`
   (Bilgisayar yeniden açıldığında bir kez çalıştırmak yeterli. Durdurmak için `mysql-durdur.bat`.)
2. Eclipse'te `src/com/klinik/Uygulama.java` → sağ tık → **Run As → Java Application**

Veritabanını ilk haline döndürmek için `sunum\veritabanini-sifirla.bat` dosyasını çalıştırın.
Örnek randevular sıfırlama gününe göre oluşturulur. MySQL root şifresi `db.properties` dosyasındadır.

## Test kullanıcıları
| Rol      | Giriş (TC / kullanıcı adı) | Şifre     |
|----------|----------------------------|-----------|
| Yönetici | admin                      | admin123  |
| Doktor   | dr.ayse (diğerleri: dr.can, dr.selin, dr.mehmet ...) | doktor123 |
| Hasta    | 10000000146 (Ali Yılmaz)   | hasta123  |

## Katmanlar
| Paket       | Görevi |
|-------------|--------|
| `model`     | Varlık sınıfları. `Kullanici` soyut; `Doktor`, `Hasta`, `Yonetici` ondan türer. `Il`, `Ilce` record. |
| `dao`       | Veritabanı erişimi. `Dao<T>` arayüzü, `AbstractKullaniciDao<T>` (Template Method, transaction). |
| `service`   | İş kuralları: arama, randevu kuralları, "Neyim Var?", giriş, kayıt. |
| `i18n`      | Dil desteği: `Dil` sınıfı, `mesajlar.properties` (TR), `mesajlar_en.properties` (EN). |
| `ui`        | Swing ekranları. `AnaPencere<T>` ve `FormDialog` soyut; `PencereFabrikasi` role göre pencere açar. |
| `ui.bilesen`| Yeniden kullanılan bileşenler: `TakvimPaneli`, `SaatSecici`, `SecimKutusu<T>`, `Kart`, `Tablo`, `Buton`... |
| `ui.tema`   | Renkler, yazı tipleri ve Swing görünüm ayarları. |

## Sunum
Adım adım sunum senaryosu ve SQL kanıt sorguları `sunum/` klasöründe (`SUNUM.md`).

## Kullanılan bileşenler
- Java 25 (Eclipse ile gelen JDK)
- MySQL 8.4.9: `C:\Users\mutluhan.cosar\mysql`
- MySQL Connector/J 26.10.0: `lib/` klasöründe, Build Path'e ekli
