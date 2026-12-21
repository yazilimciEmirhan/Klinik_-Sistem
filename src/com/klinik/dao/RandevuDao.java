package com.klinik.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.klinik.db.VeritabaniBaglantisi;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hasta;
import com.klinik.model.Randevu;
import com.klinik.model.RandevuDurumu;

public class RandevuDao implements Dao<Randevu> {

    /**
     * Randevuyu hasta, doktor, klinik ve hastane bilgileriyle birlikte TEK sorguda getirir.
     * kullanicilar tablosu iki kez, farklı takma adlarla birleştirilir:
     * hk = hastanın kullanıcı satırı, dku = doktorun kullanıcı satırı.
     */
    private static final String TEMEL_SORGU =
            "SELECT r.id, r.tarih_saat, r.durum, r.sikayet, "
          + "       hk.id AS hasta_id, hk.kullanici_adi AS hasta_kadi, hk.ad AS hasta_ad, hk.soyad AS hasta_soyad, "
          + "       hs.tc_no, "
          + "       dku.id AS doktor_id, dku.kullanici_adi AS doktor_kadi, dku.ad AS doktor_ad, dku.soyad AS doktor_soyad, "
          + "       dk.oda_no, b.id AS brans_id, b.ad AS brans_ad, "
          + HastaneDao.HASTANE_SUTUNLARI
          + " FROM randevular r"
          + " JOIN kullanicilar hk  ON hk.id = r.hasta_id"
          + " JOIN hastalar hs      ON hs.kullanici_id = r.hasta_id"
          + " JOIN kullanicilar dku ON dku.id = r.doktor_id"
          + " JOIN doktorlar dk     ON dk.kullanici_id = r.doktor_id"
          + " JOIN branslar b       ON b.id = dk.brans_id"
          + " JOIN hastaneler h     ON h.id = dk.hastane_id"
          + HastaneDao.HASTANE_JOINLERI;

    // ---------------------------------------------------------------- CRUD

    @Override
    public Randevu ekle(Randevu r) {
        String sql = "INSERT INTO randevular (hasta_id, doktor_id, tarih_saat, durum, sikayet) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            DaoYardimcisi.parametreleriAyarla(ps,
                    r.getHasta().getId(), r.getDoktor().getId(), r.getTarihSaat(), r.getDurum(), r.getSikayet());
            ps.executeUpdate();
            try (ResultSet anahtarlar = ps.getGeneratedKeys()) {
                if (anahtarlar.next()) {
                    r.setId(anahtarlar.getInt(1));
                }
            }
            return r;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.kaydedilemedi", Dil.t("alan.randevu")), e);
        }
    }

    @Override
    public void guncelle(Randevu r) {
        String sql = "UPDATE randevular SET tarih_saat = ?, durum = ?, sikayet = ? WHERE id = ?";
        calistir(sql, Dil.t("db.guncellenemedi", Dil.t("alan.randevu")),
                r.getTarihSaat(), r.getDurum(), r.getSikayet(), r.getId());
    }

    @Override
    public void sil(int id) {
        calistir("DELETE FROM randevular WHERE id = ?", Dil.t("db.silinemedi", Dil.t("alan.randevu")), id);
    }

    @Override
    public Optional<Randevu> idIleBul(int id) {
        return ilk(listele(TEMEL_SORGU + " WHERE r.id = ?", id));
    }

    @Override
    public List<Randevu> tumunuGetir() {
        return listele(TEMEL_SORGU + " ORDER BY r.tarih_saat DESC");
    }

    // ---------------------------------------------------------------- listeler

    public List<Randevu> hastaninRandevulari(int hastaId) {
        return listele(TEMEL_SORGU + " WHERE r.hasta_id = ? ORDER BY r.tarih_saat DESC", hastaId);
    }

    public List<Randevu> doktorunGunlukRandevulari(int doktorId, LocalDate gun) {
        return listele(TEMEL_SORGU + " WHERE r.doktor_id = ? AND DATE(r.tarih_saat) = ? ORDER BY r.tarih_saat",
                doktorId, gun);
    }

    // ---------------------------------------------------------------- doluluk (takvim ve çakışma)

    /**
     * Doktorun o gün dolu olan saatleri (müsait saat hesabı için).
     * Yalnızca İPTAL edilen randevunun saati boşa çıkar; aktif, tamamlanmış ve gelinmemiş randevular saati doldurur.
     */
    public List<LocalTime> doluSaatler(int doktorId, LocalDate gun) {
        String sql = "SELECT tarih_saat FROM randevular "
                   + "WHERE doktor_id = ? AND DATE(tarih_saat) = ? AND durum <> ?";
        List<LocalTime> saatler = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, doktorId, gun, RandevuDurumu.IPTAL);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    saatler.add(rs.getTimestamp("tarih_saat").toLocalDateTime().toLocalTime());
                }
            }
            return saatler;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.randevu")), e);
        }
    }

    /** Hasta takvimi için: iki tarih arasındaki her günün DOLU saat sayısı (iptal edilenler sayılmaz). */
    public Map<LocalDate, Integer> doluSaatSayilari(int doktorId, LocalDate baslangic, LocalDate bitis) {
        return gunlukSay("durum <> 'IPTAL'", doktorId, baslangic, bitis);
    }

    /** Doktor takvimi için: iki tarih arasındaki her günün BEKLEYEN (aktif) randevu sayısı. */
    public Map<LocalDate, Integer> aktifRandevuSayilari(int doktorId, LocalDate baslangic, LocalDate bitis) {
        return gunlukSay("durum = 'AKTIF'", doktorId, baslangic, bitis);
    }

    /** Günlere göre gruplayıp sayar (randevusu olmayan günler haritada yer almaz). Bir ayın tamamı tek sorgu. */
    private Map<LocalDate, Integer> gunlukSay(String durumKosulu, int doktorId, LocalDate baslangic, LocalDate bitis) {
        String sql = "SELECT DATE(tarih_saat) AS gun, COUNT(*) AS adet FROM randevular "
                   + "WHERE doktor_id = ? AND " + durumKosulu + " AND DATE(tarih_saat) BETWEEN ? AND ? "
                   + "GROUP BY DATE(tarih_saat)";
        Map<LocalDate, Integer> sayilar = new HashMap<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, doktorId, baslangic, bitis);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sayilar.put(rs.getDate("gun").toLocalDate(), rs.getInt("adet"));
                }
            }
            return sayilar;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.randevu")), e);
        }
    }

    public boolean doktorBuSaatteDoluMu(int doktorId, LocalDateTime zaman) {
        return varMi("SELECT 1 FROM randevular WHERE doktor_id = ? AND tarih_saat = ? AND durum <> ?",
                doktorId, zaman, RandevuDurumu.IPTAL);
    }

    public boolean hastaninBuSaatteRandevusuVarMi(int hastaId, LocalDateTime zaman) {
        return varMi("SELECT 1 FROM randevular WHERE hasta_id = ? AND tarih_saat = ? AND durum <> ?",
                hastaId, zaman, RandevuDurumu.IPTAL);
    }

    // ---------------------------------------------------------------- hasta kısıtlamaları

    /** Hastanın bu klinikte henüz gerçekleşmemiş AKTIF randevusu (aynı klinikte tek aktif randevu kuralı). */
    public Optional<Randevu> branstakiYaklasanRandevu(int hastaId, int bransId) {
        return ilk(listele(TEMEL_SORGU
                + " WHERE r.hasta_id = ? AND dk.brans_id = ? AND r.durum = 'AKTIF' AND r.tarih_saat > NOW()"
                + " ORDER BY r.tarih_saat LIMIT 1", hastaId, bransId));
    }

    /** Hastanın bu klinikte "gelmedi" olarak işaretlenen en son randevusunun tarihi (15 gün kısıtlaması için). */
    public Optional<LocalDate> sonGelinmeyenRandevuTarihi(int hastaId, int bransId) {
        String sql = "SELECT MAX(DATE(r.tarih_saat)) AS son FROM randevular r "
                   + "JOIN doktorlar dk ON dk.kullanici_id = r.doktor_id "
                   + "WHERE r.hasta_id = ? AND dk.brans_id = ? AND r.durum = 'GELMEDI'";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, hastaId, bransId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                Date son = rs.getDate("son");   // hiç yoksa MAX() NULL döner
                return son == null ? Optional.empty() : Optional.of(son.toLocalDate());
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.randevu")), e);
        }
    }

    // ---------------------------------------------------------------- yardımcılar

    private static Optional<Randevu> ilk(List<Randevu> liste) {
        return liste.isEmpty() ? Optional.empty() : Optional.of(liste.get(0));
    }

    private List<Randevu> listele(String sql, Object... parametreler) {
        List<Randevu> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, parametreler);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(satirdanOlustur(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.randevu")), e);
        }
    }

    private boolean varMi(String sql, Object... parametreler) {
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, parametreler);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.randevu")), e);
        }
    }

    private void calistir(String sql, String hataMesaji, Object... parametreler) {
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, parametreler);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException(hataMesaji, e);
        }
    }

    /** Randevu listesinde gereken kadar hasta/doktor bilgisi doldurulur (tam profil değil). */
    private Randevu satirdanOlustur(ResultSet rs) throws SQLException {
        Hasta hasta = new Hasta();
        hasta.setId(rs.getInt("hasta_id"));
        hasta.setKullaniciAdi(rs.getString("hasta_kadi"));
        hasta.setAd(rs.getString("hasta_ad"));
        hasta.setSoyad(rs.getString("hasta_soyad"));
        hasta.setTcNo(rs.getString("tc_no"));

        Doktor doktor = new Doktor();
        doktor.setId(rs.getInt("doktor_id"));
        doktor.setKullaniciAdi(rs.getString("doktor_kadi"));
        doktor.setAd(rs.getString("doktor_ad"));
        doktor.setSoyad(rs.getString("doktor_soyad"));
        doktor.setOdaNo(rs.getString("oda_no"));
        doktor.setBrans(new Brans(rs.getInt("brans_id"), rs.getString("brans_ad")));
        doktor.setHastane(HastaneDao.hastaneOku(rs));

        Randevu r = new Randevu();
        r.setId(rs.getInt("id"));
        r.setHasta(hasta);
        r.setDoktor(doktor);
        r.setTarihSaat(rs.getTimestamp("tarih_saat").toLocalDateTime());
        r.setDurum(RandevuDurumu.valueOf(rs.getString("durum")));
        r.setSikayet(rs.getString("sikayet"));
        return r;
    }
}
