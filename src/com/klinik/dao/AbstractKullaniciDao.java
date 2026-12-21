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
import com.klinik.model.Kullanici;
import com.klinik.model.Rol;

/**
 * Doktor, Hasta ve Yonetici DAO'larının ortak atası.
 *
 * Bir doktor kaydı iki tabloya yazılır: ortak bilgiler "kullanicilar"a, doktora özel
 * bilgiler "doktorlar"a. Bu iki tabloya yazma işi bu sınıfta bir kez yazılır;
 * alt sınıflar yalnızca kendilerine özel kısmı doldurur ("Template Method" tasarım deseni).
 *
 * İki INSERT tek bir TRANSACTION içinde yapılır: biri başarısız olursa diğeri de
 * geri alınır (rollback), yarım kayıt kalmaz.
 */
public abstract class AbstractKullaniciDao<T extends Kullanici> implements Dao<T> {

    // ------------------------------------------------ alt sınıfların doldurduğu kısımlar

    /** Bu DAO hangi roldeki kullanıcılarla çalışır? */
    protected abstract Rol yonetilenRol();

    /** WHERE içermeyen SELECT sorgusu; kullanicilar tablosuna "k" takma adıyla erişilmeli. */
    protected abstract String temelSorgu();

    /** Satırdan boş bir nesne oluşturup alt sınıfa özel alanları doldurur. */
    protected abstract T altAlanlarlaOlustur(ResultSet rs) throws SQLException;

    protected abstract void altTabloyaEkle(Connection c, T nesne) throws SQLException;

    protected abstract void altTabloyuGuncelle(Connection c, T nesne) throws SQLException;

    // ------------------------------------------------ ortak işlemler

    @Override
    public T ekle(T nesne) {
        String sql = "INSERT INTO kullanicilar (kullanici_adi, sifre_hash, rol, ad, soyad, telefon, email) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = VeritabaniBaglantisi.baglantiAl()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                DaoYardimcisi.parametreleriAyarla(ps,
                        nesne.getKullaniciAdi(), nesne.getSifreHash(), nesne.getRol(),
                        nesne.getAd(), nesne.getSoyad(), nesne.getTelefon(), nesne.getEmail());
                ps.executeUpdate();
                try (ResultSet anahtarlar = ps.getGeneratedKeys()) {
                    anahtarlar.next();
                    nesne.setId(anahtarlar.getInt(1));
                }
                altTabloyaEkle(c, nesne);
                c.commit();
                return nesne;
            } catch (SQLException e) {
                c.rollback();
                nesne.setId(0);
                throw e;
            } finally {
                c.setAutoCommit(true);   // bağlantıyı normal moduna döndür
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.kaydedilemedi", yonetilenRol().getAciklama()), e);
        }
    }

    @Override
    public void guncelle(T nesne) {
        String sql = "UPDATE kullanicilar SET kullanici_adi = ?, sifre_hash = ?, ad = ?, soyad = ?, "
                   + "telefon = ?, email = ? WHERE id = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                DaoYardimcisi.parametreleriAyarla(ps,
                        nesne.getKullaniciAdi(), nesne.getSifreHash(), nesne.getAd(), nesne.getSoyad(),
                        nesne.getTelefon(), nesne.getEmail(), nesne.getId());
                ps.executeUpdate();
                altTabloyuGuncelle(c, nesne);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.guncellenemedi", yonetilenRol().getAciklama()), e);
        }
    }

    /** Alt tablodaki satır ON DELETE CASCADE sayesinde kendiliğinden silinir. */
    @Override
    public void sil(int id) {
        String sql = "DELETE FROM kullanicilar WHERE id = ? AND rol = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, id, yonetilenRol());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.silinemedi", yonetilenRol().getAciklama()), e);
        }
    }

    @Override
    public Optional<T> idIleBul(int id) {
        List<T> sonuc = kosullaListele("k.id = ?", id);
        return sonuc.isEmpty() ? Optional.empty() : Optional.of(sonuc.get(0));
    }

    @Override
    public List<T> tumunuGetir() {
        return kosullaListele(null);
    }

    /**
     * Alt sınıfların özel sorguları için: ör. kosullaListele("d.brans_id = ?", bransId).
     * Rol filtresi her zaman eklenir; böylece DoktorDao yanlışlıkla hasta döndüremez.
     */
    protected List<T> kosullaListele(String ekKosul, Object... parametreler) {
        String sql = temelSorgu() + " WHERE k.rol = ?"
                   + (ekKosul == null ? "" : " AND " + ekKosul)
                   + " ORDER BY k.ad, k.soyad";
        Object[] tumParametreler = new Object[parametreler.length + 1];
        tumParametreler[0] = yonetilenRol();
        System.arraycopy(parametreler, 0, tumParametreler, 1, parametreler.length);

        List<T> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, tumParametreler);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    T nesne = altAlanlarlaOlustur(rs);
                    ortakAlanlariDoldur(nesne, rs);
                    liste.add(nesne);
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", yonetilenRol().getAciklama()), e);
        }
    }

    private void ortakAlanlariDoldur(Kullanici k, ResultSet rs) throws SQLException {
        k.setId(rs.getInt("id"));
        k.setKullaniciAdi(rs.getString("kullanici_adi"));
        k.setSifreHash(rs.getString("sifre_hash"));
        k.setAd(rs.getString("ad"));
        k.setSoyad(rs.getString("soyad"));
        k.setTelefon(rs.getString("telefon"));
        k.setEmail(rs.getString("email"));
    }
}
