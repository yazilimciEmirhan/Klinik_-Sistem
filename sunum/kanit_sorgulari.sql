-- =====================================================================
--  SUNUM KANIT SORGULARI
--  sunum\mysql-konsol.bat ile açılan konsola, ilgili bölümü kopyalayıp yapıştırın.
--  Bölüm numaraları SUNUM.md'deki adımlarla aynıdır.
-- =====================================================================


-- ---------------------------------------------------------------------
-- 0) HAZIRLIK  (sunum başlamadan, konsol açılır açılmaz bir kez)
--    MySQL'e gelen her SQL komutunu kaydetmeye başlar. Böylece "uygulama
--    şu an bu SQL'i çalıştırdı" diye canlı kanıt gösterebiliriz.
-- ---------------------------------------------------------------------
SET GLOBAL log_output = 'TABLE';
SET GLOBAL general_log = 'ON';
TRUNCATE TABLE mysql.general_log;


-- ---------------------------------------------------------------------
-- (Her adımda kullanılır)  UYGULAMANIN AZ ÖNCE ÇALIŞTIRDIĞI SQL
--    Java'daki PreparedStatement'ın MySQL'e gönderdiği gerçek komutlar.
-- ---------------------------------------------------------------------
SELECT DATE_FORMAT(event_time, '%H:%i:%s') AS saat,
       LEFT(CONVERT(argument USING utf8mb4), 160) AS uygulamanin_calistirdigi_sql
FROM mysql.general_log
WHERE command_type = 'Query'
  AND CONVERT(argument USING utf8mb4) REGEXP '^(INSERT|UPDATE|DELETE)'
ORDER BY event_time DESC
LIMIT 5;


-- ---------------------------------------------------------------------
-- 1) VERİTABANI TASARIMI
-- ---------------------------------------------------------------------
SHOW TABLES;

-- Kaç kayıt var?
SELECT (SELECT COUNT(*) FROM iller) AS il, (SELECT COUNT(*) FROM ilceler) AS ilce,
       (SELECT COUNT(*) FROM hastaneler) AS hastane, (SELECT COUNT(*) FROM branslar) AS klinik,
       (SELECT COUNT(*) FROM doktorlar) AS doktor, (SELECT COUNT(*) FROM hastalar) AS hasta,
       (SELECT COUNT(*) FROM randevular) AS randevu,
       (SELECT COUNT(*) FROM sikayet_anahtar_kelimeleri) AS anahtar_kelime;

-- Doktor tablosu: hastane_id (hangi hastane) ve SET tipinde çalışma günleri
DESCRIBE doktorlar;

-- Tablolar arasındaki ilişkiler (FOREIGN KEY) ve silme kuralları
SELECT k.TABLE_NAME AS tablo, k.COLUMN_NAME AS sutun,
       CONCAT(k.REFERENCED_TABLE_NAME, '.', k.REFERENCED_COLUMN_NAME) AS bagli_oldugu,
       r.DELETE_RULE AS silinince
FROM information_schema.KEY_COLUMN_USAGE k
JOIN information_schema.REFERENTIAL_CONSTRAINTS r
     ON r.CONSTRAINT_NAME = k.CONSTRAINT_NAME AND r.CONSTRAINT_SCHEMA = k.TABLE_SCHEMA
WHERE k.TABLE_SCHEMA = 'klinik_db'
ORDER BY k.TABLE_NAME, k.COLUMN_NAME;


-- ---------------------------------------------------------------------
-- 2) GİRİŞ VE ŞİFRE GÜVENLİĞİ
-- ---------------------------------------------------------------------
-- Hastaların kullanıcı adı TC kimlik numaralarıdır; şifreler "tuz$özet" olarak tutulur
SELECT id, kullanici_adi, rol, CONCAT(ad, ' ', soyad) AS ad_soyad,
       LEFT(sifre_hash, 30) AS sifre_hash_ilk_30
FROM kullanicilar
WHERE kullanici_adi IN ('admin', 'dr.ayse', '10000000146');

-- Giriş kontrolünün SQL karşılığı (Java'da SifreUtil.dogrula yapıyor)
SELECT kullanici_adi,
       SHA2(CONCAT(SUBSTRING_INDEX(sifre_hash, '$', 1), 'admin123'), 256)
           = SUBSTRING_INDEX(sifre_hash, '$', -1) AS dogru_sifre_admin123,
       SHA2(CONCAT(SUBSTRING_INDEX(sifre_hash, '$', 1), 'admin124'), 256)
           = SUBSTRING_INDEX(sifre_hash, '$', -1) AS yanlis_sifre_admin124
FROM kullanicilar
WHERE kullanici_adi = 'admin';


-- ---------------------------------------------------------------------
-- 3) KONUM HİYERARŞİSİ:  il  ->  ilçe  ->  hastane  ->  doktor
--    (Yönetici > Hastaneler sayfasındaki tablonun SQL karşılığı)
-- ---------------------------------------------------------------------
SELECT i.ad AS il, c.ad AS ilce, h.ad AS hastane, h.tur, COUNT(d.kullanici_id) AS hekim
FROM hastaneler h
JOIN ilceler c ON c.id = h.ilce_id
JOIN iller i   ON i.id = c.il_id
LEFT JOIN doktorlar d ON d.hastane_id = h.id
GROUP BY h.id
ORDER BY i.ad, h.ad;


-- ---------------------------------------------------------------------
-- 4) KLİNİK EKLEME  (ekranda "Fiziksel Tıp ve Rehabilitasyon" eklendikten sonra)
-- ---------------------------------------------------------------------
SELECT * FROM branslar ORDER BY id DESC LIMIT 3;

-- Doktoru olan klinik neden silinemiyor? doktorlar.brans_id bu satıra bağlı (FOREIGN KEY)
SELECT CONCAT('Dr. ', k.ad, ' ', k.soyad) AS hekim, h.ad AS hastane
FROM doktorlar d
JOIN kullanicilar k ON k.id = d.kullanici_id
JOIN hastaneler h   ON h.id = d.hastane_id
JOIN branslar b     ON b.id = d.brans_id
WHERE b.ad = 'Kardiyoloji';


-- ---------------------------------------------------------------------
-- 5) DOKTOR EKLEME  (ekranda dr.kerem eklendikten sonra)
-- ---------------------------------------------------------------------
-- Bir doktor İKİ tabloya yazılır: ortak bilgiler kullanicilar'a ...
SELECT id, kullanici_adi, rol, ad, soyad FROM kullanicilar WHERE kullanici_adi = 'dr.kerem';

-- ... doktora özel bilgiler doktorlar'a (aynı id ile): klinik, hastane, oda, çalışma günleri
SELECT * FROM doktorlar
WHERE kullanici_id = (SELECT id FROM kullanicilar WHERE kullanici_adi = 'dr.kerem');

-- İki INSERT tek bir TRANSACTION içinde: autocommit=0 -> INSERT -> INSERT -> COMMIT (aynı bağlantı)
SELECT thread_id AS baglanti_no, LEFT(CONVERT(argument USING utf8mb4), 120) AS komut
FROM mysql.general_log
WHERE command_type = 'Query'
  AND thread_id = (SELECT MAX(thread_id) FROM mysql.general_log
                   WHERE CONVERT(argument USING utf8mb4) LIKE 'INSERT INTO doktorlar%')
  AND CONVERT(argument USING utf8mb4) REGEXP '^(INSERT|COMMIT|ROLLBACK|SET autocommit)'
ORDER BY event_time;

-- Uygulamanın doktoru okurken çalıştırdığı JOIN: 6 tablo birleşir (DoktorDao)
SELECT CONCAT('Dr. ', k.ad, ' ', k.soyad) AS hekim, b.ad AS klinik, h.ad AS hastane,
       CONCAT(c.ad, ' / ', i.ad) AS konum, d.oda_no, d.calisma_gunleri
FROM kullanicilar k
JOIN doktorlar d  ON d.kullanici_id = k.id
JOIN branslar b   ON b.id = d.brans_id
JOIN hastaneler h ON h.id = d.hastane_id
JOIN ilceler c    ON c.id = h.ilce_id
JOIN iller i      ON i.id = c.il_id
WHERE k.kullanici_adi = 'dr.kerem';


-- ---------------------------------------------------------------------
-- 6) HASTA KAYDI ve TC ALGORİTMASI  (ekranda Elif Kara kaydolduktan sonra)
-- ---------------------------------------------------------------------
-- Kullanıcı adı = TC kimlik no
SELECT k.id, k.kullanici_adi, h.tc_no, k.kullanici_adi = h.tc_no AS ayni_mi,
       CONCAT(k.ad, ' ', k.soyad) AS hasta, TIMESTAMPDIFF(YEAR, h.dogum_tarihi, CURDATE()) AS yas
FROM kullanicilar k
JOIN hastalar h ON h.kullanici_id = k.id
ORDER BY k.id DESC LIMIT 3;

-- TC algoritmasının SQL ile kontrolü (Java'da Hasta.tcGecerliMi):
--   10. hane = ((1+3+5+7+9. haneler) x 7 - (2+4+6+8. haneler)) mod 10,  11. hane = (ilk 10 hane toplamı) mod 10
SELECT t.tc,
       MOD(MOD((s1 + s3 + s5 + s7 + s9) * 7 - (s2 + s4 + s6 + s8), 10) + 10, 10) = s10
       AND MOD(s1 + s2 + s3 + s4 + s5 + s6 + s7 + s8 + s9 + s10, 10) = s11 AS gecerli_mi
FROM (SELECT tc,
             SUBSTRING(tc, 1, 1) + 0 s1, SUBSTRING(tc, 2, 1) + 0 s2, SUBSTRING(tc, 3, 1) + 0 s3,
             SUBSTRING(tc, 4, 1) + 0 s4, SUBSTRING(tc, 5, 1) + 0 s5, SUBSTRING(tc, 6, 1) + 0 s6,
             SUBSTRING(tc, 7, 1) + 0 s7, SUBSTRING(tc, 8, 1) + 0 s8, SUBSTRING(tc, 9, 1) + 0 s9,
             SUBSTRING(tc, 10, 1) + 0 s10, SUBSTRING(tc, 11, 1) + 0 s11
      FROM (SELECT '45678901280' AS tc UNION ALL SELECT '45678901281') ornek) t;


-- ---------------------------------------------------------------------
-- 7) NEYİM VAR?  (Java'daki SikayetService.klinikOner algoritmasının SQL karşılığı)
--    Şikayette KELİME BAŞINDA geçen anahtar kelimeler kliniklere göre sayılır.
-- ---------------------------------------------------------------------
SET @sikayet = 'belim çok ağrıyor, dizimde de ağrı var' COLLATE utf8mb4_turkish_ci;

SELECT b.ad AS onerilen_klinik,
       COUNT(*) AS eslesme_sayisi,
       GROUP_CONCAT(s.kelime ORDER BY s.kelime SEPARATOR ', ') AS eslesen_kelimeler
FROM sikayet_anahtar_kelimeleri s
JOIN branslar b ON b.id = s.brans_id
WHERE @sikayet REGEXP CONCAT('(^|[^[:alpha:]])', s.kelime)
GROUP BY b.id
ORDER BY eslesme_sayisi DESC;


-- ---------------------------------------------------------------------
-- 8) RANDEVU ARAMA  (İstanbul + Ortopedi ve Travmatoloji + Farketmez)
--    Önce uygun hekimler bulunur (DoktorDao.ara), sonra her biri için en erken boş saat hesaplanır.
-- ---------------------------------------------------------------------
SELECT CONCAT('Dr. ', k.ad, ' ', k.soyad) AS hekim, h.ad AS hastane, c.ad AS ilce, d.calisma_gunleri
FROM kullanicilar k
JOIN doktorlar d  ON d.kullanici_id = k.id
JOIN branslar b   ON b.id = d.brans_id
JOIN hastaneler h ON h.id = d.hastane_id
JOIN ilceler c    ON c.id = h.ilce_id
JOIN iller i      ON i.id = c.il_id
WHERE i.ad = 'İstanbul' AND b.ad = 'Ortopedi ve Travmatoloji';

-- Takvimdeki renkli noktaların kaynağı: bir doktorun bir aylık doluluğu TEK sorguyla (RandevuDao.doluSaatSayilari)
SELECT DATE(tarih_saat) AS gun, COUNT(*) AS dolu_saat, 14 - COUNT(*) AS bos_saat
FROM randevular
WHERE doktor_id = (SELECT id FROM kullanicilar WHERE kullanici_adi = 'dr.ayse')
  AND durum <> 'IPTAL'
  AND tarih_saat >= CURDATE()
GROUP BY DATE(tarih_saat)
ORDER BY gun;


-- ---------------------------------------------------------------------
-- 9) RANDEVU ALMA  (Elif, Dr. Kerem'den randevu aldıktan sonra)
-- ---------------------------------------------------------------------
-- Randevu no, fişteki RND-000014 biçiminde id'den üretilir
SELECT CONCAT('RND-', LPAD(r.id, 6, '0')) AS randevu_no,
       DATE_FORMAT(r.tarih_saat, '%d.%m.%Y %H:%i') AS tarih,
       CONCAT(hk.ad, ' ', hk.soyad) AS hasta, CONCAT('Dr. ', dk.ad, ' ', dk.soyad) AS hekim,
       b.ad AS klinik, h.ad AS hastane, r.durum
FROM randevular r
JOIN kullanicilar hk ON hk.id = r.hasta_id
JOIN kullanicilar dk ON dk.id = r.doktor_id
JOIN doktorlar d     ON d.kullanici_id = r.doktor_id
JOIN branslar b      ON b.id = d.brans_id
JOIN hastaneler h    ON h.id = d.hastane_id
ORDER BY r.id DESC
LIMIT 3;


-- ---------------------------------------------------------------------
-- 10) TEK AKTİF RANDEVU KURALI
--     Elif'in bu klinikte henüz gerçekleşmemiş aktif randevusu var mı? (RandevuDao.branstakiYaklasanRandevu)
-- ---------------------------------------------------------------------
SELECT CONCAT('RND-', LPAD(r.id, 6, '0')) AS randevu_no, r.tarih_saat, b.ad AS klinik, r.durum
FROM randevular r
JOIN doktorlar d ON d.kullanici_id = r.doktor_id
JOIN branslar b  ON b.id = d.brans_id
WHERE r.hasta_id = (SELECT id FROM kullanicilar WHERE kullanici_adi = '45678901280')
  AND b.ad = 'Ortopedi ve Travmatoloji'
  AND r.durum = 'AKTIF' AND r.tarih_saat > NOW();


-- ---------------------------------------------------------------------
-- 11) DOKTOR: "TAMAMLANDI" ve "GELMEDI"  (Dr. Ayşe, önceki iş gününün randevuları)
--     Satır silinmez, yalnızca durum sütunu değişir (UPDATE).
-- ---------------------------------------------------------------------
SELECT DATE_FORMAT(r.tarih_saat, '%d.%m.%Y %H:%i') AS tarih, CONCAT(hk.ad, ' ', hk.soyad) AS hasta, r.durum
FROM randevular r
JOIN kullanicilar hk ON hk.id = r.hasta_id
WHERE r.doktor_id = (SELECT id FROM kullanicilar WHERE kullanici_adi = 'dr.ayse')
  AND r.tarih_saat < NOW()
ORDER BY r.tarih_saat;


-- ---------------------------------------------------------------------
-- 12) GELMEME KISITLAMASI  (Ali, gelmediği Kardiyoloji randevusundan sonra)
--     En son "gelmedi" tarihi + 15 gün içinde aynı klinikten randevu alınamaz.
-- ---------------------------------------------------------------------
SELECT b.ad AS klinik,
       MAX(DATE(r.tarih_saat)) AS son_gelinmeyen_randevu,
       DATE_ADD(MAX(DATE(r.tarih_saat)), INTERVAL 15 DAY) AS kisitlamanin_son_gunu,
       CURDATE() <= DATE_ADD(MAX(DATE(r.tarih_saat)), INTERVAL 15 DAY) AS kisitli_mi
FROM randevular r
JOIN doktorlar d ON d.kullanici_id = r.doktor_id
JOIN branslar b  ON b.id = d.brans_id
WHERE r.hasta_id = (SELECT id FROM kullanicilar WHERE kullanici_adi = '10000000146')
  AND r.durum = 'GELMEDI'
GROUP BY b.id;


-- ---------------------------------------------------------------------
-- 13) DOKTOR SİLME  ->  ON DELETE CASCADE
--     Önce @kerem'i kaydedip sayıları alın, ekranda doktoru silin,
--     ardından SADECE son SELECT'i tekrar çalıştırın: hepsi 0 olur.
-- ---------------------------------------------------------------------
SET @kerem := (SELECT id FROM kullanicilar WHERE kullanici_adi = 'dr.kerem');

SELECT (SELECT COUNT(*) FROM kullanicilar WHERE id = @kerem)          AS kullanicilar_satiri,
       (SELECT COUNT(*) FROM doktorlar    WHERE kullanici_id = @kerem) AS doktorlar_satiri,
       (SELECT COUNT(*) FROM randevular   WHERE doktor_id = @kerem)    AS randevu_sayisi;


-- ---------------------------------------------------------------------
-- 14) YÖNETİCİ "GENEL BAKIŞ" KARTLARI
--     Ekrandaki beş sayının SQL karşılığı
-- ---------------------------------------------------------------------
SELECT (SELECT COUNT(*) FROM hastaneler)                                                    AS hastane,
       (SELECT COUNT(*) FROM doktorlar)                                                     AS hekim,
       (SELECT COUNT(*) FROM hastalar)                                                      AS kayitli_hasta,
       (SELECT COUNT(*) FROM randevular WHERE DATE(tarih_saat) = CURDATE() AND durum <> 'IPTAL') AS bugunku_randevu,
       (SELECT COUNT(*) FROM randevular WHERE durum = 'AKTIF' AND tarih_saat > NOW())       AS bekleyen_randevu;


-- ---------------------------------------------------------------------
-- KAPANIŞ  (sunum bitince: SQL kaydını kapat)
-- ---------------------------------------------------------------------
SET GLOBAL general_log = 'OFF';
