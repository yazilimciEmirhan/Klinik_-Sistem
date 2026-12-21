package com.klinik.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.klinik.db.VeritabaniBaglantisi;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Hastane;
import com.klinik.model.HastaneTuru;
import com.klinik.model.Il;
import com.klinik.model.Ilce;

/**
 * Hastane kayıtları. Hastane, ilçe ve il tabloları JOIN ile birlikte okunur;
 * böylece her Hastane nesnesi "Kadıköy / İstanbul" gibi konumunu da bilir.
 */
public class HastaneDao implements Dao<Hastane> {

    /** Doktor ve randevu sorguları da aynı sütun adlarını kullanır; böylece hastaneOku() her yerde çalışır. */
    static final String HASTANE_SUTUNLARI =
            "h.id AS hastane_id, h.ad AS hastane_ad, h.tur AS hastane_tur, "
          + "c.id AS ilce_id, c.ad AS ilce_ad, i.id AS il_id, i.ad AS il_ad";

    static final String HASTANE_JOINLERI =
            " JOIN ilceler c ON c.id = h.ilce_id JOIN iller i ON i.id = c.il_id";

    private static final String TEMEL_SORGU =
            "SELECT " + HASTANE_SUTUNLARI + " FROM hastaneler h" + HASTANE_JOINLERI;

    /** Satırdaki hastane/ilçe/il sütunlarından Hastane nesnesi kurar (DoktorDao ve RandevuDao da kullanır). */
    static Hastane hastaneOku(ResultSet rs) throws SQLException {
        Il il = new Il(rs.getInt("il_id"), rs.getString("il_ad"));
        Ilce ilce = new Ilce(rs.getInt("ilce_id"), rs.getString("ilce_ad"), il);
        Hastane h = new Hastane(rs.getString("hastane_ad"), HastaneTuru.valueOf(rs.getString("hastane_tur")), ilce);
        h.setId(rs.getInt("hastane_id"));
        return h;
    }

    // ---------------------------------------------------------------- CRUD

    @Override
    public Hastane ekle(Hastane h) {
        String sql = "INSERT INTO hastaneler (ilce_id, ad, tur) VALUES (?, ?, ?)";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            DaoYardimcisi.parametreleriAyarla(ps, h.getIlce().id(), h.getAd(), h.getTur());
            ps.executeUpdate();
            try (ResultSet anahtarlar = ps.getGeneratedKeys()) {
                if (anahtarlar.next()) {
                    h.setId(anahtarlar.getInt(1));
                }
            }
            return h;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.kaydedilemedi", Dil.t("alan.hastane")), e);
        }
    }

    @Override
    public void guncelle(Hastane h) {
        String sql = "UPDATE hastaneler SET ilce_id = ?, ad = ?, tur = ? WHERE id = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, h.getIlce().id(), h.getAd(), h.getTur(), h.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.guncellenemedi", Dil.t("alan.hastane")), e);
        }
    }

    /** Doktoru olan hastane, FOREIGN KEY yüzünden silinemez. */
    @Override
    public void sil(int id) {
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement("DELETE FROM hastaneler WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.hastaneSilinemedi"), e);
        }
    }

    @Override
    public Optional<Hastane> idIleBul(int id) {
        List<Hastane> sonuc = listele(TEMEL_SORGU + " WHERE h.id = ?", id);
        return sonuc.isEmpty() ? Optional.empty() : Optional.of(sonuc.get(0));
    }

    @Override
    public List<Hastane> tumunuGetir() {
        return listele(TEMEL_SORGU + " ORDER BY i.ad, h.ad");
    }

    /**
     * Arama ekranı için: verilen il/ilçede, (klinik seçildiyse) o klinikte doktoru olan hastaneler.
     * null verilen ölçüt filtreye katılmaz ("Farketmez").
     */
    public List<Hastane> ara(Il il, Ilce ilce, Integer bransId) {
        StringBuilder sql = new StringBuilder(TEMEL_SORGU).append(" WHERE 1 = 1");
        List<Object> parametreler = new ArrayList<>();
        if (il != null) {
            sql.append(" AND i.id = ?");
            parametreler.add(il.id());
        }
        if (ilce != null) {
            sql.append(" AND c.id = ?");
            parametreler.add(ilce.id());
        }
        if (bransId != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM doktorlar d WHERE d.hastane_id = h.id AND d.brans_id = ?)");
            parametreler.add(bransId);
        }
        sql.append(" ORDER BY h.ad");
        return listele(sql.toString(), parametreler.toArray());
    }

    private List<Hastane> listele(String sql, Object... parametreler) {
        List<Hastane> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, parametreler);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(hastaneOku(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.hastane")), e);
        }
    }
}
