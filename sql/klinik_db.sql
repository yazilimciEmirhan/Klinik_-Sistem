-- =====================================================================
--  Klinik Randevu Sistemi - Veritabanı Şeması
--  Tamamını çalıştırın (sunum\veritabanini-sifirla.bat bunu yapar).
--  DİKKAT: Varsa eski klinik_db veritabanını silip yeniden oluşturur.
-- =====================================================================

DROP DATABASE IF EXISTS klinik_db;
CREATE DATABASE klinik_db CHARACTER SET utf8mb4 COLLATE utf8mb4_turkish_ci;
USE klinik_db;

-- ---------------------------------------------------------------------
--  KONUM:  il  1 ──< N  ilçe  1 ──< N  hastane
-- ---------------------------------------------------------------------
CREATE TABLE iller (
    id  INT AUTO_INCREMENT PRIMARY KEY,
    ad  VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE ilceler (
    id     INT AUTO_INCREMENT PRIMARY KEY,
    il_id  INT NOT NULL,
    ad     VARCHAR(50) NOT NULL,
    UNIQUE (il_id, ad),
    FOREIGN KEY (il_id) REFERENCES iller(id)
);

CREATE TABLE hastaneler (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    ilce_id   INT NOT NULL,
    ad        VARCHAR(150) NOT NULL UNIQUE,
    tur       ENUM('SEHIR', 'EGITIM_ARASTIRMA', 'DEVLET') NOT NULL,
    FOREIGN KEY (ilce_id) REFERENCES ilceler(id)
);

-- Klinikler / uzmanlık alanları (Kardiyoloji, Dahiliye ...)
CREATE TABLE branslar (
    id  INT AUTO_INCREMENT PRIMARY KEY,
    ad  VARCHAR(60) NOT NULL UNIQUE
);

-- ---------------------------------------------------------------------
--  KULLANICILAR:  Java'daki soyut Kullanici sınıfı ve alt sınıfları
--  Hastaların kullanıcı adı TC kimlik numaralarıdır (TC ile giriş).
-- ---------------------------------------------------------------------
CREATE TABLE kullanicilar (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_adi     VARCHAR(30)  NOT NULL UNIQUE,
    sifre_hash        VARCHAR(100) NOT NULL,          -- "tuz$sha256" biçiminde, düz şifre ASLA saklanmaz
    rol               ENUM('YONETICI', 'DOKTOR', 'HASTA') NOT NULL,
    ad                VARCHAR(50)  NOT NULL,
    soyad             VARCHAR(50)  NOT NULL,
    telefon           VARCHAR(15),
    email             VARCHAR(100),
    olusturma_tarihi  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Doktora ÖZEL bilgiler (Doktor extends Kullanici)
CREATE TABLE doktorlar (
    kullanici_id     INT PRIMARY KEY,
    brans_id         INT NOT NULL,
    hastane_id       INT NOT NULL,
    oda_no           VARCHAR(10),
    -- Hekim çalışma cetveli: doktorun poliklinikte olduğu günler
    calisma_gunleri  SET('PZT', 'SAL', 'CAR', 'PER', 'CUM') NOT NULL DEFAULT 'PZT,SAL,CAR,PER,CUM',
    FOREIGN KEY (kullanici_id) REFERENCES kullanicilar(id) ON DELETE CASCADE,
    FOREIGN KEY (brans_id)     REFERENCES branslar(id),
    FOREIGN KEY (hastane_id)   REFERENCES hastaneler(id)
);

-- Hastaya ÖZEL bilgiler (Hasta extends Kullanici)
CREATE TABLE hastalar (
    kullanici_id  INT PRIMARY KEY,
    tc_no         CHAR(11) NOT NULL UNIQUE,
    dogum_tarihi  DATE,
    FOREIGN KEY (kullanici_id) REFERENCES kullanicilar(id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
--  RANDEVULAR
--  (doktor_id, tarih_saat) için UNIQUE kısıt yok: iptal edilen saat başka hastaya
--  verilebilmeli. Çakışma kontrolünü RandevuService, İPTAL edilmemiş randevulara
--  bakarak yapar.
--  GELMEDI: hasta randevuya gelmedi -> 15 gün o klinikten randevu alamaz.
-- ---------------------------------------------------------------------
CREATE TABLE randevular (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    hasta_id    INT NOT NULL,
    doktor_id   INT NOT NULL,
    tarih_saat  DATETIME NOT NULL,
    durum       ENUM('AKTIF', 'TAMAMLANDI', 'IPTAL', 'GELMEDI') NOT NULL DEFAULT 'AKTIF',
    sikayet     VARCHAR(255),
    FOREIGN KEY (hasta_id)  REFERENCES hastalar(kullanici_id)  ON DELETE CASCADE,
    FOREIGN KEY (doktor_id) REFERENCES doktorlar(kullanici_id) ON DELETE CASCADE,
    INDEX idx_doktor_tarih (doktor_id, tarih_saat)
);

-- "Neyim Var?" özelliği: şikayette geçen kelimeye göre klinik önerisi
CREATE TABLE sikayet_anahtar_kelimeleri (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    kelime    VARCHAR(50) NOT NULL,
    brans_id  INT NOT NULL,
    UNIQUE (kelime, brans_id),
    FOREIGN KEY (brans_id) REFERENCES branslar(id) ON DELETE CASCADE
);


-- =====================================================================
--  ÖRNEK VERİLER
--  Hastane adları gerçektir; doktor ve hasta bilgileri tamamen hayalidir.
--
--  Test giriş bilgileri:
--     yönetici : admin           / admin123
--     doktor   : dr.ayse         / doktor123   (tüm doktorların şifresi doktor123)
--     hasta    : 10000000146     / hasta123    (Ali Yılmaz; tüm hastaların şifresi hasta123)
--  Şifre biçimi Java'daki SifreUtil ile aynıdır: tuz + "$" + SHA-256(tuz + şifre)
-- =====================================================================

INSERT INTO iller (ad) VALUES ('Ankara'), ('İstanbul'), ('İzmir');

INSERT INTO ilceler (il_id, ad)
SELECT i.id, t.ad
FROM (SELECT 'Ankara' AS il, 'Çankaya' AS ad UNION ALL SELECT 'Ankara', 'Keçiören'
      UNION ALL SELECT 'Ankara', 'Yenimahalle'
      UNION ALL SELECT 'İstanbul', 'Başakşehir' UNION ALL SELECT 'İstanbul', 'Fatih'
      UNION ALL SELECT 'İstanbul', 'Kadıköy' UNION ALL SELECT 'İstanbul', 'Üsküdar'
      UNION ALL SELECT 'İzmir', 'Bayraklı' UNION ALL SELECT 'İzmir', 'Karabağlar'
      UNION ALL SELECT 'İzmir', 'Karşıyaka' UNION ALL SELECT 'İzmir', 'Konak') t
JOIN iller i ON i.ad = t.il;

INSERT INTO hastaneler (ilce_id, ad, tur)
SELECT c.id, t.ad, t.tur
FROM (SELECT 'Çankaya' AS ilce, 'Ankara Bilkent Şehir Hastanesi' AS ad, 'SEHIR' AS tur
      UNION ALL SELECT 'Yenimahalle', 'Ankara Etlik Şehir Hastanesi', 'SEHIR'
      UNION ALL SELECT 'Keçiören', 'Keçiören Eğitim ve Araştırma Hastanesi', 'EGITIM_ARASTIRMA'
      UNION ALL SELECT 'Başakşehir', 'Başakşehir Çam ve Sakura Şehir Hastanesi', 'SEHIR'
      UNION ALL SELECT 'Kadıköy', 'Göztepe Prof. Dr. Süleyman Yalçın Şehir Hastanesi', 'SEHIR'
      UNION ALL SELECT 'Üsküdar', 'Haydarpaşa Numune Eğitim ve Araştırma Hastanesi', 'EGITIM_ARASTIRMA'
      UNION ALL SELECT 'Fatih', 'İstanbul Eğitim ve Araştırma Hastanesi', 'EGITIM_ARASTIRMA'
      UNION ALL SELECT 'Bayraklı', 'İzmir Şehir Hastanesi', 'SEHIR'
      UNION ALL SELECT 'Konak', 'İzmir Tepecik Eğitim ve Araştırma Hastanesi', 'EGITIM_ARASTIRMA'
      UNION ALL SELECT 'Karabağlar', 'İzmir Bozyaka Eğitim ve Araştırma Hastanesi', 'EGITIM_ARASTIRMA'
      UNION ALL SELECT 'Karşıyaka', 'Karşıyaka Devlet Hastanesi', 'DEVLET') t
JOIN ilceler c ON c.ad = t.ilce;

INSERT INTO branslar (ad) VALUES
    ('Çocuk Sağlığı ve Hastalıkları'), ('Dahiliye'), ('Dermatoloji'), ('Genel Cerrahi'),
    ('Göğüs Hastalıkları'), ('Göz Hastalıkları'), ('Kadın Hastalıkları ve Doğum'), ('Kardiyoloji'),
    ('Kulak Burun Boğaz'), ('Nöroloji'), ('Ortopedi ve Travmatoloji'), ('Psikiyatri'), ('Üroloji');

-- Yönetici
INSERT INTO kullanicilar (kullanici_adi, sifre_hash, rol, ad, soyad, email) VALUES
    ('admin', CONCAT('a1b2c3d4e5f60718', '$', SHA2(CONCAT('a1b2c3d4e5f60718', 'admin123'), 256)),
     'YONETICI', 'Sistem', 'Yöneticisi', 'admin@klinik.com');

-- Doktorlar: önce geçici bir tabloya yazılır, sonra iki asıl tabloya dağıtılır.
-- Her doktorun tuzu kullanıcı adından türetilir; şifre: doktor123
CREATE TEMPORARY TABLE gecici_doktor (
    kadi VARCHAR(30), ad VARCHAR(50), soyad VARCHAR(50), brans VARCHAR(60),
    hastane VARCHAR(150), oda VARCHAR(10), gunler VARCHAR(40), telefon VARCHAR(15)
);
INSERT INTO gecici_doktor VALUES
 -- İstanbul
 ('dr.ayse',   'Ayşe',   'Demir',   'Kardiyoloji',                   'Başakşehir Çam ve Sakura Şehir Hastanesi',          'K-101', 'PZT,SAL,CAR,PER,CUM', '05551112233'),
 ('dr.murat',  'Murat',  'Koç',     'Ortopedi ve Travmatoloji',      'Başakşehir Çam ve Sakura Şehir Hastanesi',          'O-207', 'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.burcu',  'Burcu',  'Tekin',   'Nöroloji',                      'Başakşehir Çam ve Sakura Şehir Hastanesi',          'N-311', 'PZT,CAR,CUM',         NULL),
 ('dr.gizem',  'Gizem',  'Uçar',    'Kadın Hastalıkları ve Doğum',   'Başakşehir Çam ve Sakura Şehir Hastanesi',          'KD-02', 'SAL,PER',             NULL),
 ('dr.mehmet', 'Mehmet', 'Kaya',    'Dahiliye',                      'Göztepe Prof. Dr. Süleyman Yalçın Şehir Hastanesi', 'A-102', 'PZT,SAL,CAR,PER,CUM', '05552223344'),
 ('dr.can',    'Can',    'Yıldız',  'Kardiyoloji',                   'Göztepe Prof. Dr. Süleyman Yalçın Şehir Hastanesi', 'K-012', 'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.emre',   'Emre',   'Kurt',    'Kulak Burun Boğaz',             'Göztepe Prof. Dr. Süleyman Yalçın Şehir Hastanesi', 'KBB-4', 'SAL,CAR,PER',         NULL),
 ('dr.irem',   'İrem',   'Kalkan',  'Çocuk Sağlığı ve Hastalıkları', 'Göztepe Prof. Dr. Süleyman Yalçın Şehir Hastanesi', 'C-021', 'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.zeynep', 'Zeynep', 'Şahin',   'Göz Hastalıkları',              'Haydarpaşa Numune Eğitim ve Araştırma Hastanesi',   'G-201', 'PZT,SAL,CAR,PER,CUM', '05553334455'),
 ('dr.selin',  'Selin',  'Aydın',   'Kardiyoloji',                   'Haydarpaşa Numune Eğitim ve Araştırma Hastanesi',   'K-003', 'SAL,PER',             NULL),
 ('dr.hakan',  'Hakan',  'Doğan',   'Genel Cerrahi',                 'Haydarpaşa Numune Eğitim ve Araştırma Hastanesi',   'C-014', 'PZT,CAR',             NULL),
 ('dr.esra',   'Esra',   'Polat',   'Dermatoloji',                   'İstanbul Eğitim ve Araştırma Hastanesi',            'D-002', 'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.deniz',  'Deniz',  'Aksu',    'Göğüs Hastalıkları',            'İstanbul Eğitim ve Araştırma Hastanesi',            'G-005', 'PZT,SAL,PER',         NULL),
 ('dr.okan',   'Okan',   'Erdem',   'Dahiliye',                      'İstanbul Eğitim ve Araştırma Hastanesi',            'A-008', 'CAR,PER,CUM',         NULL),
 -- Ankara
 ('dr.serkan', 'Serkan', 'Yavuz',   'Kardiyoloji',                   'Ankara Bilkent Şehir Hastanesi',                    'K-1',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.nur',    'Nur',    'Özkan',   'Dahiliye',                      'Ankara Bilkent Şehir Hastanesi',                    'A-3',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.pinar',  'Pınar',  'Güneş',   'Psikiyatri',                    'Ankara Bilkent Şehir Hastanesi',                    'P-9',   'SAL,PER',             NULL),
 ('dr.tolga',  'Tolga',  'Bulut',   'Nöroloji',                      'Ankara Etlik Şehir Hastanesi',                      'N-2',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.ebru',   'Ebru',   'Karaca',  'Göz Hastalıkları',              'Ankara Etlik Şehir Hastanesi',                      'G-6',   'PZT,CAR,CUM',         NULL),
 ('dr.kaan',   'Kaan',   'Ateş',    'Ortopedi ve Travmatoloji',      'Keçiören Eğitim ve Araştırma Hastanesi',            'O-4',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.cem',    'Cem',    'Arslan',  'Üroloji',                       'Keçiören Eğitim ve Araştırma Hastanesi',            'U-1',   'SAL,CAR,PER',         NULL),
 -- İzmir
 ('dr.melis',  'Melis',  'Kılıç',   'Kardiyoloji',                   'İzmir Şehir Hastanesi',                             'K-5',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.asli',   'Aslı',   'Toprak',  'Göğüs Hastalıkları',            'İzmir Şehir Hastanesi',                             'G-2',   'PZT,CAR,CUM',         NULL),
 ('dr.onur',   'Onur',   'Çakır',   'Dahiliye',                      'İzmir Tepecik Eğitim ve Araştırma Hastanesi',       'A-6',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.volkan', 'Volkan', 'Er',      'Çocuk Sağlığı ve Hastalıkları', 'İzmir Tepecik Eğitim ve Araştırma Hastanesi',       'C-3',   'SAL,PER',             NULL),
 ('dr.seda',   'Seda',   'Yalın',   'Dermatoloji',                   'İzmir Bozyaka Eğitim ve Araştırma Hastanesi',       'D-4',   'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.baris',  'Barış',  'Oral',    'Kulak Burun Boğaz',             'Karşıyaka Devlet Hastanesi',                        'KBB-1', 'PZT,SAL,CAR,PER,CUM', NULL),
 ('dr.ozge',   'Özge',   'Sarı',    'Kadın Hastalıkları ve Doğum',   'Karşıyaka Devlet Hastanesi',                        'KD-1',  'PZT,CAR,PER',         NULL);

INSERT INTO kullanicilar (kullanici_adi, sifre_hash, rol, ad, soyad, telefon)
SELECT kadi,
       CONCAT(LEFT(SHA2(kadi, 256), 16), '$', SHA2(CONCAT(LEFT(SHA2(kadi, 256), 16), 'doktor123'), 256)),
       'DOKTOR', ad, soyad, telefon
FROM gecici_doktor;

INSERT INTO doktorlar (kullanici_id, brans_id, hastane_id, oda_no, calisma_gunleri)
SELECT k.id, b.id, h.id, g.oda, g.gunler
FROM gecici_doktor g
JOIN kullanicilar k ON k.kullanici_adi = g.kadi
JOIN branslar b     ON b.ad = g.brans
JOIN hastaneler h   ON h.ad = g.hastane;

-- Hastalar: kullanıcı adı = TC kimlik no (TC numaraları algoritmaya uygun ama hayalidir); şifre: hasta123
CREATE TEMPORARY TABLE gecici_hasta (
    tc CHAR(11), ad VARCHAR(50), soyad VARCHAR(50), dogum DATE, telefon VARCHAR(15)
);
INSERT INTO gecici_hasta VALUES
 ('10000000146', 'Ali',     'Yılmaz',  '1998-05-14', '05554445566'),
 ('23456789060', 'Fatma',   'Çelik',   '1975-11-02', '05325556677'),
 ('34567890170', 'Burak',   'Şen',     '1990-07-21', NULL),
 ('67890123400', 'Hüseyin', 'Aydemir', '1962-03-30', NULL),
 ('78901234510', 'Merve',   'Doğru',   '2001-09-12', NULL),
 ('89012345620', 'Kemal',   'Tuna',    '1985-01-08', NULL),
 ('11223344550', 'Derya',   'Yücel',   '1994-12-25', NULL);

INSERT INTO kullanicilar (kullanici_adi, sifre_hash, rol, ad, soyad, telefon)
SELECT tc,
       CONCAT(LEFT(SHA2(tc, 256), 16), '$', SHA2(CONCAT(LEFT(SHA2(tc, 256), 16), 'hasta123'), 256)),
       'HASTA', ad, soyad, telefon
FROM gecici_hasta;

INSERT INTO hastalar (kullanici_id, tc_no, dogum_tarihi)
SELECT k.id, g.tc, g.dogum
FROM gecici_hasta g
JOIN kullanicilar k ON k.kullanici_adi = g.tc;

-- Randevular: tarihler bugüne göre hesaplanır, hafta sonuna denk gelmez.
-- DAYOFWEEK: 1=Pazar, 2=Pazartesi ... 6=Cuma, 7=Cumartesi
SET @onceki_is_gunu  = DATE_SUB(CURDATE(), INTERVAL CASE DAYOFWEEK(CURDATE()) WHEN 2 THEN 3 WHEN 1 THEN 2 ELSE 1 END DAY);
SET @sonraki_is_gunu = DATE_ADD(CURDATE(), INTERVAL CASE DAYOFWEEK(CURDATE()) WHEN 6 THEN 3 WHEN 7 THEN 2 ELSE 1 END DAY);
SET @ikinci_is_gunu  = DATE_ADD(@sonraki_is_gunu, INTERVAL CASE DAYOFWEEK(@sonraki_is_gunu) WHEN 6 THEN 3 ELSE 1 END DAY);

CREATE TEMPORARY TABLE gecici_randevu (
    hasta_tc CHAR(11), doktor VARCHAR(30), tarih_saat DATETIME, durum VARCHAR(12), sikayet VARCHAR(255)
);
INSERT INTO gecici_randevu VALUES
 -- Geçmiş (önceki iş günü): doktor henüz işaretlemedi -> sunumda "Gelmedi" ve "Tamamlandı" yapılacak
 ('10000000146', 'dr.ayse',   TIMESTAMP(@onceki_is_gunu, '14:00:00'), 'AKTIF',      'Göğüste ara ara sıkışma hissi'),
 ('23456789060', 'dr.ayse',   TIMESTAMP(@onceki_is_gunu, '10:00:00'), 'AKTIF',      'Çarpıntı'),
 ('34567890170', 'dr.ayse',   TIMESTAMP(@onceki_is_gunu, '11:00:00'), 'TAMAMLANDI', 'Tansiyon kontrolü'),
 ('10000000146', 'dr.zeynep', TIMESTAMP(@onceki_is_gunu, '15:00:00'), 'IPTAL',      'Bulanık görme'),
 -- Gelecek
 ('23456789060', 'dr.mehmet', TIMESTAMP(@sonraki_is_gunu, '10:00:00'), 'AKTIF', 'Halsizlik'),
 ('34567890170', 'dr.can',    TIMESTAMP(@sonraki_is_gunu, '09:30:00'), 'AKTIF', 'Nefes darlığı'),
 ('67890123400', 'dr.can',    TIMESTAMP(@sonraki_is_gunu, '09:00:00'), 'AKTIF', 'Göğüs ağrısı'),
 ('78901234510', 'dr.can',    TIMESTAMP(@sonraki_is_gunu, '10:00:00'), 'AKTIF', 'Çarpıntı'),
 ('89012345620', 'dr.ayse',   TIMESTAMP(@sonraki_is_gunu, '09:00:00'), 'AKTIF', 'Yüksek tansiyon'),
 ('11223344550', 'dr.ayse',   TIMESTAMP(@sonraki_is_gunu, '09:30:00'), 'AKTIF', 'Kontrol'),
 ('78901234510', 'dr.zeynep', TIMESTAMP(@sonraki_is_gunu, '14:00:00'), 'AKTIF', 'Gözde kızarıklık'),
 ('11223344550', 'dr.esra',   TIMESTAMP(@ikinci_is_gunu, '11:00:00'), 'AKTIF', 'Ciltte kaşıntı'),
 ('89012345620', 'dr.murat',  TIMESTAMP(@ikinci_is_gunu, '13:00:00'), 'AKTIF', 'Diz ağrısı');

INSERT INTO randevular (hasta_id, doktor_id, tarih_saat, durum, sikayet)
SELECT h.id, d.id, g.tarih_saat, g.durum, g.sikayet
FROM gecici_randevu g
JOIN kullanicilar h ON h.kullanici_adi = g.hasta_tc
JOIN kullanicilar d ON d.kullanici_adi = g.doktor;

-- "Neyim Var?" anahtar kelimeleri (Türkçe ve İngilizce)
CREATE TEMPORARY TABLE gecici_kelime (kelime VARCHAR(50), brans VARCHAR(60));
INSERT INTO gecici_kelime VALUES
 ('göğüs ağrısı', 'Kardiyoloji'), ('göğüste', 'Kardiyoloji'), ('çarpıntı', 'Kardiyoloji'),
 ('tansiyon', 'Kardiyoloji'), ('kalp', 'Kardiyoloji'), ('chest pain', 'Kardiyoloji'),
 ('palpitation', 'Kardiyoloji'), ('heart', 'Kardiyoloji'), ('blood pressure', 'Kardiyoloji'),
 ('tansiyon', 'Dahiliye'), ('halsizlik', 'Dahiliye'), ('ateş', 'Dahiliye'), ('mide', 'Dahiliye'),
 ('ishal', 'Dahiliye'), ('bulantı', 'Dahiliye'), ('şeker', 'Dahiliye'), ('kilo kaybı', 'Dahiliye'),
 ('fatigue', 'Dahiliye'), ('fever', 'Dahiliye'), ('stomach', 'Dahiliye'), ('nausea', 'Dahiliye'), ('diabetes', 'Dahiliye'),
 ('baş ağrısı', 'Nöroloji'), ('migren', 'Nöroloji'), ('baş dönmesi', 'Nöroloji'), ('uyuşma', 'Nöroloji'),
 ('titreme', 'Nöroloji'), ('unutkanlık', 'Nöroloji'), ('headache', 'Nöroloji'), ('migraine', 'Nöroloji'),
 ('dizziness', 'Nöroloji'), ('numbness', 'Nöroloji'),
 ('öksürük', 'Göğüs Hastalıkları'), ('nefes darlığı', 'Göğüs Hastalıkları'), ('astım', 'Göğüs Hastalıkları'),
 ('balgam', 'Göğüs Hastalıkları'), ('cough', 'Göğüs Hastalıkları'), ('shortness of breath', 'Göğüs Hastalıkları'),
 ('asthma', 'Göğüs Hastalıkları'), ('nefes darlığı', 'Kardiyoloji'),
 ('göz', 'Göz Hastalıkları'), ('bulanık görme', 'Göz Hastalıkları'), ('gözde', 'Göz Hastalıkları'),
 ('eye', 'Göz Hastalıkları'), ('blurred vision', 'Göz Hastalıkları'),
 ('kulak', 'Kulak Burun Boğaz'), ('boğaz', 'Kulak Burun Boğaz'), ('burun', 'Kulak Burun Boğaz'),
 ('sinüzit', 'Kulak Burun Boğaz'), ('horlama', 'Kulak Burun Boğaz'), ('ear', 'Kulak Burun Boğaz'),
 ('throat', 'Kulak Burun Boğaz'), ('nose', 'Kulak Burun Boğaz'),
 ('cilt', 'Dermatoloji'), ('kaşıntı', 'Dermatoloji'), ('sivilce', 'Dermatoloji'), ('egzama', 'Dermatoloji'),
 ('saç dökülmesi', 'Dermatoloji'), ('skin', 'Dermatoloji'), ('itching', 'Dermatoloji'), ('rash', 'Dermatoloji'), ('acne', 'Dermatoloji'),
 ('diz', 'Ortopedi ve Travmatoloji'), ('bel ağrısı', 'Ortopedi ve Travmatoloji'), ('kırık', 'Ortopedi ve Travmatoloji'),
 ('eklem', 'Ortopedi ve Travmatoloji'), ('omuz', 'Ortopedi ve Travmatoloji'), ('burkulma', 'Ortopedi ve Travmatoloji'),
 ('knee', 'Ortopedi ve Travmatoloji'), ('back pain', 'Ortopedi ve Travmatoloji'), ('fracture', 'Ortopedi ve Travmatoloji'),
 ('joint', 'Ortopedi ve Travmatoloji'),
 ('idrar', 'Üroloji'), ('böbrek taşı', 'Üroloji'), ('prostat', 'Üroloji'), ('urine', 'Üroloji'), ('kidney stone', 'Üroloji'),
 ('hamile', 'Kadın Hastalıkları ve Doğum'), ('gebelik', 'Kadın Hastalıkları ve Doğum'), ('adet', 'Kadın Hastalıkları ve Doğum'),
 ('pregnant', 'Kadın Hastalıkları ve Doğum'), ('pregnancy', 'Kadın Hastalıkları ve Doğum'),
 ('çocuğum', 'Çocuk Sağlığı ve Hastalıkları'), ('bebek', 'Çocuk Sağlığı ve Hastalıkları'), ('aşı', 'Çocuk Sağlığı ve Hastalıkları'),
 ('child', 'Çocuk Sağlığı ve Hastalıkları'), ('baby', 'Çocuk Sağlığı ve Hastalıkları'),
 ('kaygı', 'Psikiyatri'), ('uykusuzluk', 'Psikiyatri'), ('depresyon', 'Psikiyatri'), ('panik', 'Psikiyatri'), ('stres', 'Psikiyatri'),
 ('anxiety', 'Psikiyatri'), ('insomnia', 'Psikiyatri'), ('depression', 'Psikiyatri'), ('stress', 'Psikiyatri'),
 ('fıtık', 'Genel Cerrahi'), ('apandisit', 'Genel Cerrahi'), ('safra', 'Genel Cerrahi'), ('hernia', 'Genel Cerrahi'),
 -- Türkçe ekler kelimeyi değiştirir (göğüs -> göğsümde, baş ağrısı -> başım ağrıyor); bu yüzden kökler de eklendi
 ('göğs', 'Kardiyoloji'), ('göğüs', 'Kardiyoloji'), ('baş ağr', 'Nöroloji'), ('başım', 'Nöroloji'),
 ('başım dön', 'Nöroloji'), ('öksür', 'Göğüs Hastalıkları'), ('nefes al', 'Göğüs Hastalıkları'), ('kulağ', 'Kulak Burun Boğaz'),
 ('kaşın', 'Dermatoloji'), ('karın ağr', 'Dahiliye'), ('karnım', 'Dahiliye'), ('midem', 'Dahiliye'), ('belim', 'Ortopedi ve Travmatoloji'),
 ('bel ağr', 'Ortopedi ve Travmatoloji'), ('sırt', 'Ortopedi ve Travmatoloji'), ('uyuyam', 'Psikiyatri'), ('gözüm', 'Göz Hastalıkları');

INSERT INTO sikayet_anahtar_kelimeleri (kelime, brans_id)
SELECT g.kelime, b.id
FROM gecici_kelime g
JOIN branslar b ON b.ad = g.brans;

DROP TEMPORARY TABLE gecici_doktor, gecici_hasta, gecici_randevu, gecici_kelime;
