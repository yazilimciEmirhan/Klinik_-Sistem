package com.klinik.ui;

import java.awt.Window;

import javax.swing.JComboBox;
import javax.swing.JTextField;

import com.klinik.dao.HastaneDao;
import com.klinik.dao.KonumDao;
import com.klinik.i18n.Dil;
import com.klinik.model.Hastane;
import com.klinik.model.HastaneTuru;
import com.klinik.model.Il;
import com.klinik.model.Ilce;
import com.klinik.ui.bilesen.SecimKutusu;

/** Yöneticinin yeni hastane eklediği pencere. */
public class HastaneFormDialog extends FormDialog {

    private static final long serialVersionUID = 1L;

    private final HastaneDao hastaneDao = new HastaneDao();
    private final KonumDao konumDao = new KonumDao();

    private final JTextField ad = new JTextField(34);
    private final JComboBox<HastaneTuru> tur = new JComboBox<>(HastaneTuru.values());
    private final SecimKutusu<Il> il = new SecimKutusu<>();
    private final SecimKutusu<Ilce> ilce = new SecimKutusu<>();

    public HastaneFormDialog(Window sahip) {
        super(sahip, Dil.t("hastaneForm.baslik"), Dil.t("hastaneForm.aciklama"), Dil.t("hastaneForm.buton"));
        il.setSecenekler(null, konumDao.iller());
        il.addActionListener(e -> ilceleriYukle());
        ilceleriYukle();

        form.genisAlanEkle(Dil.t("alan.hastaneAdi") + " *", ad)
            .alanEkle(Dil.t("alan.hastaneTuru") + " *", tur)
            .alanEkle(Dil.t("alan.il") + " *", il)
            .alanEkle(Dil.t("alan.ilce") + " *", ilce);
        hazirla();
    }

    private void ilceleriYukle() {
        Il secili = il.getSecilen();
        ilce.setSecenekler(null, secili == null ? java.util.List.of() : konumDao.ilceler(secili));
    }

    @Override
    protected void kaydet() {
        hastaneDao.ekle(new Hastane(ad.getText(), (HastaneTuru) tur.getSelectedItem(), ilce.getSecilen()));
    }
}
