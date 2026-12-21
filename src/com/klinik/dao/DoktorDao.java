package com.klinik.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hastane;
import com.klinik.model.Il;
import com.klinik.model.Ilce;
import com.klinik.model.Rol;

public class DoktorDao extends AbstractKullaniciDao<Doktor> {

    /** Veritabanındaki SET('PZT','SAL','CAR','PER','CUM') değerleri, DayOfWeek sırasıyla. */
    private static final String[] GUN_KODLARI = { "PZT", "SAL", "CAR", "PER", "CUM" };

    @Override
    protected Rol yonetilenRol() {
        return Rol.DOKTOR;
    }

    /** Doktor + klinik + hastane + ilçe + il: tek sorguda beş tablo birleştirilir. */
    @Override
    protected String temelSorgu() {
        return "SELECT k.*, d.oda_no, d.calisma_gunleri, b.id AS brans_id, b.ad AS brans_ad, "
             + HastaneDao.HASTANE_SUTUNLARI
             + " FROM kullanicilar k"
             + " JOIN doktorlar d  ON d.kullanici_id = k.id"
             + " JOIN branslar b   ON b.id = d.brans_id"
             + " JOIN hastaneler h ON h.id = d.hastane_id"
             + HastaneDao.HASTANE_JOINLERI;
    }

    @Override
    protected Doktor altAlanlarlaOlustur(ResultSet rs) throws SQLException {
        Doktor d = new Doktor();
        d.setBrans(new Brans(rs.getInt("brans_id"), rs.getString("brans_ad")));
        d.setHastane(HastaneDao.hastaneOku(rs));
        d.setOdaNo(rs.getString("oda_no"));
        d.setCalismaGunleri(gunleriOku(rs.getString("calisma_gunleri")));
        return d;
    }

    @Override
    protected void altTabloyaEkle(Connection c, Doktor d) throws SQLException {
        String sql = "INSERT INTO doktorlar (kullanici_id, brans_id, hastane_id, oda_no, calisma_gunleri) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, d.getId(), d.getBrans().getId(), d.getHastane().getId(),
                    d.getOdaNo(), gunleriYaz(d.getCalismaGunleri()));
            ps.executeUpdate();
        }
    }

    @Override
    protected void altTabloyuGuncelle(Connection c, Doktor d) throws SQLException {
        String sql = "UPDATE doktorlar SET brans_id = ?, hastane_id = ?, oda_no = ?, calisma_gunleri = ? "
                   + "WHERE kullanici_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, d.getBrans().getId(), d.getHastane().getId(), d.getOdaNo(),
                    gunleriYaz(d.getCalismaGunleri()), d.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Randevu arama ekranı için: verilen ölçütlere uyan doktorlar.
     * null olan ölçüt filtreye katılmaz ("Farketmez"). Sorgu, seçilen ölçütlere göre parça parça kurulur.
     */
    public List<Doktor> ara(Il il, Ilce ilce, Hastane hastane, Brans brans) {
        List<String> kosullar = new ArrayList<>();
        List<Object> parametreler = new ArrayList<>();
        if (il != null) {
            kosullar.add("i.id = ?");
            parametreler.add(il.id());
        }
        if (ilce != null) {
            kosullar.add("c.id = ?");
            parametreler.add(ilce.id());
        }
        if (hastane != null) {
            kosullar.add("h.id = ?");
            parametreler.add(hastane.getId());
        }
        if (brans != null) {
            kosullar.add("b.id = ?");
            parametreler.add(brans.getId());
        }
        return kosullaListele(kosullar.isEmpty() ? null : String.join(" AND ", kosullar), parametreler.toArray());
    }

    // ---------------------------------------------------------------- SET sütunu <-> Set<DayOfWeek>

    private static Set<DayOfWeek> gunleriOku(String deger) {
        Set<DayOfWeek> gunler = EnumSet.noneOf(DayOfWeek.class);
        for (int i = 0; i < GUN_KODLARI.length; i++) {
            if (deger != null && deger.contains(GUN_KODLARI[i])) {
                gunler.add(DayOfWeek.of(i + 1));
            }
        }
        return gunler;
    }

    private static String gunleriYaz(Set<DayOfWeek> gunler) {
        return gunler.stream()
                .sorted()
                .map(g -> GUN_KODLARI[g.getValue() - 1])
                .collect(Collectors.joining(","));
    }
}
