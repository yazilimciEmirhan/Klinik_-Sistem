# Klinik Randevu Sistemi: Sunum Senaryosu

Bu sistem, Sağlık Bakanlığı'nın MHRS'sinden esinlenen bir randevu sistemidir. MHRS'den alınan fikirler:
- İl, ilçe, hastane, klinik ve hekim seçimi
- "Farketmez" seçeneği ve en erken randevu arama
- "Neyim Var?" ile klinik önerisi
- TC kimlik numarasıyla giriş
- Randevuya gelmeme kısıtlaması
- Dil desteği

Her adım aynı dört parçadan oluşur:
1. **Ekranda:** Uygulamada ne yapılacak?
2. **Arka planda:** Hangi Java sınıfı ve metodu çalışıyor?
3. **Kanıt:** MySQL konsolunda hangi sorgu gösterilecek? Bölüm numaraları [kanit_sorgulari.sql](kanit_sorgulari.sql) dosyasındakilerle aynıdır.
4. **Anlatılacak:** Bu adımda hangi OOP veya veritabanı kavramı öne çıkıyor?

Tahmini süre: 20-25 dakika.

---

## Sunumdan önce (5 dk)

1. MySQL'i başlatın: `C:\Users\mutluhan.cosar\mysql\mysql-baslat.bat`
2. Veritabanını temiz haline döndürün: `sunum\veritabanini-sifirla.bat`
   (Örnek randevular "bugüne" göre oluşturulduğu için bunu **sunum günü** yapın.)
3. Konsolu açın: `sunum\mysql-konsol.bat`. Ardından **Bölüm 0**'ı yapıştırın; MySQL'e gelen her SQL komutu kaydedilmeye başlar.
4. Eclipse'te `Uygulama.java`'yı çalıştırın.
5. Ekranı ikiye bölün: solda uygulama, sağda konsol.

> **İpucu:** "Son SQL" sorgusunu (dosyanın başındaki *UYGULAMANIN AZ ÖNCE ÇALIŞTIRDIĞI SQL*) her adımda kullanacaksınız. Bir kez yapıştırdıktan sonra konsolda **↑** ile geri getirip Enter'a basmanız yeterli.

| Kullanıcı | Giriş | Şifre |
|---|---|---|
| Yönetici | `admin` | admin123 |
| Doktor | `dr.ayse` (Kardiyoloji, Başakşehir Çam ve Sakura) | doktor123 |
| Hasta | `10000000146` (Ali Yılmaz) | hasta123 |

---

## Giriş: Mimari (1 dk)

```
  Ekran (ui)          Servis (service)          DAO (dao)               MySQL
  ─────────────       ──────────────────        ────────────────        ──────────
  HastaPenceresi  →   RandevuService       →    RandevuDao         →    randevular
  "Randevu Ara"       "kurallara uyuyor mu?"    DoktorDao, HastaneDao   hastaneler...
                      SikayetService            SikayetDao

  i18n (Dil): tüm metinler mesajlar.properties (TR) ve mesajlar_en.properties (EN) dosyalarında
```

- **Ekranlar SQL bilmez.** Yalnızca servisi çağırır.
- **Servis, iş kurallarını uygular.**
- **SQL yalnızca DAO sınıflarındadır.**
- **Metinler kodun içinde değil**, dil dosyalarındadır.

---

## Adım 1: Veritabanı tasarımı

**Kanıt:** Bölüm 1

**Anlatılacak:**
- 9 tablo var. Konum hiyerarşisi: **il → ilçe → hastane → doktor**. Her bağlantı bir FOREIGN KEY'dir.
- **Kalıtım veritabanına da yansıdı:** `kullanicilar` (ortak bilgiler) + `doktorlar` / `hastalar` (role özel bilgiler), aynı `id` ile 1'e 1 bağlı. Java'da `Doktor extends Kullanici`.
- **`DESCRIBE doktorlar`:** `calisma_gunleri` sütunu MySQL'in **SET** tipindedir (`'PZT,CAR'` gibi). Java'da bunun karşılığı `Set<DayOfWeek>` (EnumSet).
- İlişkiler tablosunun **silinince** sütunu:
  - `CASCADE`: Kullanıcı silinince alt kayıtları da silinir (Adım 14).
  - `NO ACTION`: Doktoru olan klinik ya da hastane silinemez (Adım 5).

---

## Adım 2: Dil desteği

**Ekranda:**
1. Giriş ekranının sağ üstünden **English**'i seçin. Ekran İngilizce olarak yeniden açılır.
2. Ardından tekrar **Türkçe**'ye dönün.
3. İsterseniz giriş yaptıktan sonra kenar çubuğundaki **DİL / LANGUAGE** seçicisini de gösterin.

**Arka planda:**
- `DilSecici` → `Dil.ayarla()` → `ResourceBundle.getBundle("com.klinik.i18n.mesajlar", locale)`
- Kodda metin yerine anahtar yazılıdır: `Dil.t("giris.baslik")`
- Enum'lar da çevrilir: `RandevuDurumu.GELMEDI.getAciklama()` → "Gelinmedi" / "No-show"

**Kanıt:** Eclipse'te `src/com/klinik/i18n/mesajlar.properties` ve `mesajlar_en.properties` dosyalarını yan yana açın. İkisinde de aynı anahtarlar var (~300 adet).

**Anlatılacak:**
- Yeni bir dil eklemek için yalnızca bir `.properties` dosyası ve `Dil.Secenek` enum'una bir satır eklemek yeter; başka Java kodu değişmez.
- İş kuralı mesajları da çevrilir: kısıtlama uyarısı İngilizcede de çıkar.
- Veritabanındaki veriler (hastane ve klinik adları) Türkçe kalır; MHRS'de de böyledir.

---

## Adım 3: Giriş ve şifre güvenliği

**Ekranda:** `admin` / `admin123` ile giriş yapın.

**Arka planda:**
1. `GirisService.girisYap()` → `KullaniciDao.kullaniciAdiIleBul()`
2. Kullanıcının rolüne bakılır ve doğru DAO'ya yönlendirilir.
3. `SifreUtil.dogrula()` şifreyi karşılaştırır.
4. `PencereFabrikasi.olustur()` role göre pencereyi açar.

**Kanıt:** Bölüm 2

**Anlatılacak:**
- **Hastanın kullanıcı adı TC kimlik numarasıdır** (`10000000146`). Bu yüzden hasta ve personel aynı sorguyla bulunur.
- Şifreler düz metin olarak değil, `tuz$SHA-256` olarak saklanır. SQL ile yaptığımız kontrolde doğru şifre `1`, yanlış şifre `0` döner.
- **Factory deseni ve çok biçimlilik:** `PencereFabrikasi` yalnızca bir `Kullanici` alır; gerçek tipine göre farklı pencere açar.

---

## Adım 4: Konum hiyerarşisi ve hastaneler

**Ekranda:** **Hastaneler** sayfasında il filtresini **İstanbul** yapın, sonra **Tüm iller**'e dönün.

**Arka planda:** `HastaneDao.tumunuGetir()`. Hastane, ilçe ve il tek sorguda JOIN'lenir; her `Hastane` nesnesi konumunu ("Kadıköy / İstanbul") bilir.

**Kanıt:** Bölüm 3. Dört tablo birleşir: il → ilçe → hastane, artı `LEFT JOIN` ile doktor sayısı.

**Anlatılacak:**
- `Il` ve `Ilce` sınıfları Java **record**'udur: değişmeyen veri taşıyıcılar. Kurucu, getter, `equals` ve `hashCode` otomatik üretilir.
- `LEFT JOIN`, doktoru olmayan bir hastaneyi de 0 doktorla listeler.

---

## Adım 5: Klinik ekleme ve silme koruması

**Ekranda:**
1. **Klinikler** sayfasında `Fiziksel Tıp ve Rehabilitasyon` yazıp **Ekle**'ye basın.
2. Sonra **Kardiyoloji**'yi seçip **Sil**'e basın. Hata mesajı çıkar.

**Arka planda:** `BransDao.ekle()` / `BransDao.sil()`

**Kanıt:**
- **Son SQL:** `INSERT INTO branslar ...`
- **Bölüm 4:** Yeni klinik ve Kardiyoloji'ye bağlı 5 hekim.

**Anlatılacak:**
- SQL'ler `PreparedStatement` ve `?` ile yazıldığı için SQL injection mümkün değildir.
- **Klinik neden silinemedi:** `FOREIGN KEY` buna izin vermedi.
- **Hata nasıl ekrana geldi:** `SQLException`, bizim `VeritabaniException` sınıfımıza sarılarak anlaşılır bir mesajla gösterildi.

---

## Adım 6: Doktor ekleme (en önemli adım)

**Ekranda:** **Doktorlar** sayfasında **+ Yeni Hekim**'e basın ve formu doldurun:

| Alan | Değer |
|---|---|
| Ad / Soyad | Kerem / Aksoy |
| Klinik | Ortopedi ve Travmatoloji |
| Oda | O-112 |
| İl / Hastane | İstanbul / Göztepe Prof. Dr. Süleyman Yalçın Şehir Hastanesi |
| Poliklinik günleri | yalnızca **Pazartesi** ve **Çarşamba** |
| Kullanıcı adı / şifre | dr.kerem / doktor123 |

**Arka planda:**
1. `DoktorFormDialog.kaydet()`: Bu sınıf, soyut `FormDialog` sınıfından türer.
2. `KayitService.doktorKaydet()` → generic `kaydet()` metodu
3. `AbstractKullaniciDao.ekle()`:
   - Transaction başlatılır.
   - `kullanicilar` tablosuna INSERT yapılır.
   - `DoktorDao.altTabloyaEkle()` (override) `doktorlar` tablosuna INSERT yapar.
   - `COMMIT` ile kayıt kesinleşir.

**Kanıt:** Bölüm 5. Sırayla gösterin:
1. `kullanicilar` tablosundaki satır
2. `doktorlar` tablosundaki satır: `hastane_id`, `oda_no` ve `calisma_gunleri = PZT,CAR`
3. **Transaction kanıtı:** Aynı bağlantı numarasıyla `autocommit=0` → INSERT → INSERT → COMMIT
4. Altı tabloyu birleştiren doktor JOIN'i: klinik, hastane ve "Kadıköy / İstanbul"

**Anlatılacak:**
- **Template Method:** Ortak kayıt adımları üst sınıfta, doktora özel kısım alt sınıfta (`altTabloyaEkle`).
- **Transaction neden gerekli:** İkinci INSERT başarısız olsaydı ilki de geri alınırdı; yarım doktor kaydı kalmazdı.
- Java'daki `Set<DayOfWeek>`, DAO'da `"PZT,CAR"` metnine çevrilip MySQL'in SET sütununa yazılır.

---

## Adım 7: Hasta kaydı ve TC algoritması

**Ekranda:**
1. **Çıkış Yap**'a basın, giriş ekranında **Kayıt olun**'u açın.
2. Formu doldurun:

   | Alan | Değer |
   |---|---|
   | TC | önce `45678901281` |
   | Doğum tarihi | 09.03.2002 |
   | Ad / Soyad | Elif / Kara |
   | Şifre | elif123 (iki kez) |

3. **Kayıt Ol**'a basın. "Geçersiz TC kimlik numarası" uyarısı çıkar.
4. TC'yi `45678901280` olarak düzeltip tekrar kaydedin. Kullanıcı adı alanına TC kendiliğinden yazılır.

**Arka planda:**
- `Hasta.tcGecerliMi()`: Gerçek TC algoritması (10. ve 11. hane kontrolü). Geçersiz TC nesneye hiç giremez (kapsülleme).
- Sonra `KayitService.hastaKaydet()` → Adım 6'daki aynı generic `kaydet()` metodu → `HastaDao`

**Kanıt:** Bölüm 6
- Kullanıcı adı ile TC numarasının aynı olduğu (`ayni_mi = 1`)
- **Aynı TC algoritmasının SQL ile hesaplanması:** `45678901280` → 1, `45678901281` → 0

**Anlatılacak:**
- Doktoru kaydeden kodun aynısı hastayı da kaydetti; yalnızca alt tablo kısmı farklı (generic + kalıtım).

---

## Adım 8: "Neyim Var?"

**Ekranda:**
1. `45678901280` / `elif123` ile giriş yapın ve **Neyim Var?** sayfasına gidin.
2. `belim çok ağrıyor, dizimde de ağrı var` yazıp **Klinik Öner**'e basın.
3. **Ortopedi ve Travmatoloji** "en uygun" olarak önerilir.

**Arka planda:**
- `SikayetService.klinikOner()`:
  - Anahtar kelimeler okunur (`SikayetDao`).
  - Şikayette **kelime başında** geçenler regex ile bulunur.
  - Bulunanlar kliniklere göre sayılır ve en çok eşleşen klinik en üste yazılır.

**Kanıt:** Bölüm 7. Java algoritmasının SQL karşılığı (`REGEXP` + `GROUP BY` + `GROUP_CONCAT`) aynı sonucu verir: Ortopedi, 2 eşleşme (`belim`, `diz`).

**Anlatılacak:**
- **Türkçe ekler sorunu:** Türkçe ekler kelimeyi değiştirir (göğüs → göğsümde). Bu yüzden tabloya kökler de eklendi (`göğs`, `baş ağr`).
- **Kelime başı kuralı:** "aşı" kelimesi "b**aşı**m" içinde eşleşmesin diye yalnızca kelime başına bakılıyor.
- Eşleşmeler bir tabloda (`sikayet_anahtar_kelimeleri`) tutulduğu için yeni kelime eklemek kod değişikliği gerektirmez.
- Ekrandaki uyarı: Bu bir tıbbi tanı değildir.

---

## Adım 9: Randevu arama (MHRS akışı)

**Ekranda:**
1. **Bu klinikte randevu ara**'ya basın. Klinik otomatik seçilir.
2. **İl: İstanbul** seçin. İlçe, Hastane ve Hekim **Farketmez** kalsın.
3. **Randevu Ara**'ya basın.
4. Sonuçlarda Dr. Kerem Aksoy ve Dr. Murat Koç listelenir; en erken boş randevusu olan en üsttedir.
5. Dr. Kerem'i seçip **Takvimi Aç**'a basın. Takvimde yalnızca **Pazartesi ve Çarşamba** günlerinde nokta vardır.

**Arka planda:**
- `RandevuService.randevuAra(hasta, AramaKriteri)`:
  - Önce hastanın kısıtlaması olup olmadığına bakılır.
  - `DoktorDao.ara()` ölçütlere göre parça parça SQL kurar: null olan ölçüt (Farketmez) filtreye eklenmez.
  - Her doktor için `enYakinMusaitGun()` hesaplanır.
  - Sonuçlar `Comparator` ile sıralanır.
- `AramaKriteri` ve `AramaSonucu` birer record'dur.

**Kanıt:** Bölüm 8
- Uygun hekimler ve çalışma günleri
- Takvim noktalarının kaynağı: bir ayın doluluğunun tek sorguda okunduğu `GROUP BY DATE(...)` sorgusu

---

## Adım 10: Randevu alma ve randevu fişi

**Ekranda:**
1. Takvimden bir gün ve saat seçin, şikayete `Bel ve diz ağrısı` yazın.
2. **Randevuyu Onayla**'ya basın. **Randevu Bilgi Fişi** açılır. Fişte şunlar var:
   - Randevu no
   - Hastane ve konum
   - Klinik, hekim ve oda
   - Maskelenmiş TC
   - Hatırlatmalar
3. **Yazdır** butonunu gösterin; Windows'un "PDF'ye yazdır" seçeneği de çalışır.

**Arka planda:**
- `RandevuService.randevuAl()` sırasıyla kontrol eder:
  1. Tarih geçmiş mi, 3 aydan ileri mi?
  2. Hafta sonu mu? Doktorun **çalışma günü** mü?
  3. Saat geçerli mi?
  4. **Gelmeme kısıtlaması** ve **aynı klinikte tek aktif randevu** kuralı
  5. Çakışma var mı?
- Kontrollerden geçerse `RandevuDao.ekle()` çağrılır.

**Kanıt:**
- **Son SQL:** `INSERT INTO randevular ...`
- **Bölüm 9:** Randevu no (`RND-` + id), hasta, hekim, klinik, hastane

---

## Adım 11: Tek aktif randevu kuralı ve iptal

**Ekranda:**
1. **Randevu Al** → İstanbul + Ortopedi → **Randevu Ara**. Şu uyarı çıkar: *"Ortopedi ve Travmatoloji kliniğinde zaten aktif bir randevunuz var..."*
2. **Bu sırada konsolda Bölüm 10'u çalıştırın**; Elif'in aktif randevusu görünür.
3. **Randevularım** → randevuyu seçin → **İptal Et** → onaylayın.
4. Aynı aramayı tekrar yapın; bu kez sonuçlar gelir.

**Arka planda:**
- `RandevuDao.branstakiYaklasanRandevu()` kuralı kontrol eder.
- `Randevu.iptalEdilebilirMi()`: Randevu aktif mi ve saatine en az **60 dakika** var mı?

**Kanıt:**
- **Bölüm 10** (iptalden önce): 1 satır
- **Son SQL** (iptalden sonra): `UPDATE ... durum = 'IPTAL'`

**Anlatılacak:**
- Satır silinmez, yalnızca durum değişir; geçmiş korunur.
- İptal edilen saat başka hastaya yeniden verilebilir. Doluluk hesabı `durum <> 'IPTAL'` ile yapılır. Bu yüzden veritabanında UNIQUE kısıt yok; gerekçesi şema dosyasında yazılı.

---

## Adım 12: Doktor muayeneyi tamamlıyor, hasta gelmiyor

**Ekranda:**
1. Çıkış yapın, `dr.ayse` / `doktor123` ile giriş yapın.
2. Takvimden **önceki iş gününü** seçin.
3. **Fatma Çelik** satırını seçip **Muayene Tamamlandı**'ya basın.
4. **Ali Yılmaz** satırını seçip **Gelmedi**'ye basın ve onaylayın.
5. İsterseniz takvimde ileri bir gündeki randevuyu "Muayene Tamamlandı" yapmayı deneyin. Uyarı çıkar: Saati gelmemiş randevu tamamlanamaz.

**Arka planda:**
- `Randevu.tamamla()` / `Randevu.gelmediOlarakIsaretle()`: Nesne kendi kuralını korur. Yalnızca **saati gelmiş AKTIF** randevu işaretlenebilir.
- Ardından `RandevuDao.guncelle()` çağrılır.

**Kanıt:**
- **Son SQL:** İki adet UPDATE (`TAMAMLANDI`, `GELMEDI`)
- **Bölüm 11:** Dr. Ayşe'nin geçmiş randevuları ve yeni durumları

---

## Adım 13: Gelmeme kısıtlaması

**Ekranda:**
1. Çıkış yapın, `10000000146` / `hasta123` (Ali) ile giriş yapın.
2. **Randevu Al** → İstanbul + **Kardiyoloji** → **Randevu Ara**. Şu uyarı çıkar: *"... tarihli Kardiyoloji randevunuza gelmediğiniz için 15 gün boyunca bu klinikten randevu alamazsınız. ... tarihinden itibaren tekrar randevu alabilirsiniz."*
3. Klinik olarak **Dahiliye** seçin. Arama normal çalışır; kısıtlama yalnızca o kliniğe özeldir.
4. İsterseniz dili English yapıp aynı uyarıyı İngilizce gösterin.

**Arka planda:** `RandevuService.hastaKliniktenRandevuAlabilirMi()` → `RandevuDao.sonGelinmeyenRandevuTarihi()`

**Kanıt:** Bölüm 12. `MAX(tarih)` + 15 gün ile hesaplanan kısıtlamanın son günü, ekrandaki mesajla aynıdır.

---

## Adım 14: Doktor silme ve CASCADE

1. `admin` ile giriş yapın.
2. Konsolda **Bölüm 13**'ü çalıştırın: `SET @kerem := ...` ve ardından `SELECT`. Sonuç **1, 1, 1** olur (kullanıcı satırı, doktor satırı ve Elif'in iptal edilmiş randevusu).
3. Uygulamada **Doktorlar** sayfasında arama kutusuna `kerem` yazın. Dr. Kerem'i seçip **Sil**'e basın ve onaylayın.
4. Konsolda son `SELECT`'i tekrar çalıştırın (↑). Sonuç **0, 0, 0** olur.
5. **Son SQL:** Yalnızca tek bir `DELETE FROM kullanicilar ...` görünür.

**Anlatılacak:**
- Java'da tek bir DELETE yazdık. Geri kalanını MySQL `ON DELETE CASCADE` ile kendisi sildi.
- Hastane ve klinik ise silinmedi; `NO ACTION` kuralı tam olarak bunu sağlar.

---

## Adım 15: Genel Bakış (kapanış)

**Ekranda:** **Genel Bakış** sayfasındaki beş kart.

**Kanıt:** Bölüm 14. Ekrandaki sayıların SQL karşılığı aynı sonucu verir.

Sunum bitince konsolda **KAPANIŞ** bölümünü çalıştırın.

---

## OOP ve Java kavramları: Nerede, hangi adımda?

| Kavram | Kodda nerede | Adım |
|---|---|---|
| Soyut sınıf | `Kullanici`, `AbstractKullaniciDao`, `AnaPencere`, `FormDialog` | 1, 6 |
| Kalıtım | `Doktor/Hasta/Yonetici extends Kullanici`, `IstatistikKarti extends Kart` | 1, 6, 7 |
| Çok biçimlilik | `getRol()`, `getGorunenAd()`, `altTabloyaEkle()` override, `profilBilgileri()` override | 3, 6 |
| Kapsülleme | private alanlar + doğrulayan setter'lar (`setTcNo`, `setCalismaGunleri`) | 7 |
| Interface | `Dao<T>` | 5, 6 |
| Generic | `Dao<T>`, `AbstractKullaniciDao<T>`, `KayitService.kaydet<T>()`, `SecimKutusu<T>` | 6, 7, 9 |
| Record | `Il`, `Ilce`, `AramaKriteri`, `AramaSonucu`, `KlinikOnerisi`, `AnahtarKelime` | 4, 9 |
| Enum | `Rol`, `RandevuDurumu`, `HastaneTuru`, `Dil.Secenek` (MySQL'de de `ENUM`) | 2, 12 |
| Koleksiyonlar | `Set<DayOfWeek>` (EnumSet), `Map<LocalDate,Integer>`, `Comparator` ile sıralama | 6, 9 |
| Özel exception | `IsKuraliException` (checked), `VeritabaniException` (unchecked) | 5, 11, 13 |
| Tasarım desenleri | Template Method (`AbstractKullaniciDao`), Factory (`PencereFabrikasi`), DAO, katmanlı mimari | 3, 6 |
| Çoklu dil | `ResourceBundle` + `.properties`, `Locale` | 2 |

---

## Hocanın sorabileceği sorular

**Bu proje MHRS'nin kopyası mı?**
Hayır. MHRS'nin randevu mantığından esinlendik: konum ve klinik seçimi, "Farketmez" seçeneği, en erken randevu, "Neyim Var?", gelmeme kısıtlaması. Arayüz ve kod tamamen bizim. Hastane adları gerçek; doktor ve hasta bilgileri hayali.

**Neden hastanın kullanıcı adı TC?**
MHRS'de de giriş TC ile yapılıyor. Böylece hasta ve personel girişi aynı sorguyla çözülüyor. Bedeli, TC'nin iki sütunda (`kullanici_adi`, `tc_no`) tutulması. Kayıt sırasında ikisi aynı değerle yazıldığı için tutarlılık korunuyor.

**Abstract class ile interface farkını projede nerede kullandınız?**
- `Dao<T>` bir interface; yalnızca sözleşme.
- `AbstractKullaniciDao<T>` bir abstract class; ortak kodu da içeriyor (transaction, iki tabloya yazma).

**Record neden kullandınız?**
İl, ilçe ve arama ölçütü gibi yalnızca veri taşıyan, değişmeyen nesneler için. Kurucu, getter, `equals` ve `hashCode` otomatik üretiliyor, kod kısalıyor.

**Yeni bir dil nasıl eklenir?**
`mesajlar_de.properties` dosyası ve `Dil.Secenek` enum'una `DEUTSCH(...)` satırı eklenir. Başka Java kodu değişmez.

**"Neyim Var?" nasıl çalışıyor, sınırı ne?**
Anahtar kelime eşleştirmesi. Kelimeler bir tabloda tutuluyor; şikayette kelime başında geçenler kliniklere göre sayılıyor. Yapay zekâ değil; yazım hatalarını ya da çok farklı ifadeleri yakalayamayabilir. Bu yüzden ekranda "tıbbi tanı değildir" uyarısı var.

**SQL injection'ı nasıl önlediniz?**
Tüm sorgular `PreparedStatement` ve `?` ile yazıldı. Aramada sorgu parça parça kuruluyor, ama yalnızca sabit SQL parçaları birleştiriliyor; kullanıcı girdisi her zaman `?` parametresiyle gidiyor.

**Transaction olmasaydı ne olurdu?**
`kullanicilar` satırı yazılıp `doktorlar` satırı yazılamazsa yarım bir doktor kaydı kalırdı. Transaction ile ya ikisi birden yazılır ya hiçbiri.

**İki hasta aynı anda aynı saate tıklarsa?**
Dürüst cevap: Servis kaydetmeden hemen önce saatin dolu olup olmadığını kontrol ediyor; tek kullanıcılı masaüstü uygulaması için yeterli. Çok kullanıcılı gerçek bir sistemde veritabanı seviyesinde kilit gerekir; geliştirilebilecek bir nokta.

---

## Sunum sırasında sorun çıkarsa

- **"Veritabanına bağlanılamadı" hatası:** MySQL kapalıdır; `mysql-baslat.bat`'ı çalıştırın.
- **Baştan başlamak:**
  1. `sunum\veritabanini-sifirla.bat`'ı çalıştırın.
  2. Konsolda Bölüm 0'ı tekrar çalıştırın.
  3. Uygulamayı yeniden açın.
- **Adım 12'de önceki iş gününde randevu görünmüyor:** Veritabanı sunum gününden önce sıfırlanmıştır. Örnek randevular sıfırlama gününe göre oluştuğu için veritabanını yeniden sıfırlayın.
- **Konsolda Türkçe karakterler bozuk:** Konsolu `mysql-konsol.bat` ile açın.
