package com.klinik.ui;

import java.awt.FlowLayout;
import java.awt.Window;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.klinik.dao.HastaneDao;
import com.klinik.dao.KonumDao;
import com.klinik.exception.IsKuraliException;
import com.klinik.i18n.Dil;
import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hastane;
import com.klinik.model.Il;
import com.klinik.service.KayitService;
import com.klinik.ui.bilesen.SecimKutusu;
import com.klinik.ui.tema.Tema;

/** Yöneticinin yeni doktor eklediği pencere: klinik, hastane (il seçerek) ve çalışma günleri dahil. */
public class DoktorFormDialog extends FormDialog {

    private static final long serialVersionUID = 1L;

    private final KayitService kayitService = new KayitService();
    private final HastaneDao hastaneDao = new HastaneDao();

    private final JTextField ad = new JTextField(16);
    private final JTextField soyad = new JTextField(16);
    private final JComboBox<Brans> klinik = new JComboBox<>();
    private final JTextField odaNo = new JTextField(16);
    private final SecimKutusu<Il> il = new SecimKutusu<>();
    private final SecimKutusu<Hastane> hastane = new SecimKutusu<>();
    private final Map<DayOfWeek, JCheckBox> gunKutulari = new EnumMap<>(DayOfWeek.class);
    private final JTextField telefon = new JTextField(16);
    private final JTextField email = new JTextField(16);
    private final JTextField kullaniciAdi = new JTextField(16);
    private final JPasswordField sifre = new JPasswordField(16);

    public DoktorFormDialog(Window sahip, List<Brans> klinikler) {
        super(sahip, Dil.t("doktorForm.baslik"), Dil.t("doktorForm.aciklama"), Dil.t("doktorForm.buton"));
        klinik.setModel(new DefaultComboBoxModel<>(klinikler.toArray(new Brans[0])));

        // İl seçilince o ildeki hastaneler listelenir
        il.setSecenekler(null, new KonumDao().iller());
        il.addActionListener(e -> hastaneleriYukle());
        hastaneleriYukle();

        // Çalışma günleri: Pazartesi-Cuma onay kutuları, varsayılan hepsi seçili
        JPanel gunler = Tema.panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        for (DayOfWeek g : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
            JCheckBox kutu = new JCheckBox(g.getDisplayName(TextStyle.FULL, Dil.locale()), true);
            kutu.setOpaque(false);
            gunKutulari.put(g, kutu);
            gunler.add(kutu);
        }

        form.alanEkle(Dil.t("kayit.ad") + " *", ad)
            .alanEkle(Dil.t("kayit.soyad") + " *", soyad)
            .alanEkle(Dil.t("alan.klinik") + " *", klinik)
            .alanEkle(Dil.t("doktorForm.oda"), odaNo, Dil.t("doktorForm.odaIpucu"))
            .alanEkle(Dil.t("alan.il") + " *", il)
            .alanEkle(Dil.t("alan.hastane") + " *", hastane)
            .genisAlanEkle(Dil.t("doktorForm.calismaGunleri") + " *", gunler)
            .alanEkle(Dil.t("kayit.telefon"), telefon, "05XXXXXXXXX")
            .alanEkle(Dil.t("kayit.email"), email)
            .alanEkle(Dil.t("doktorForm.kullaniciAdi") + " *", kullaniciAdi, Dil.t("doktorForm.kullaniciAdiIpucu"))
            .alanEkle(Dil.t("doktorForm.geciciSifre") + " *", sifre,
                    Dil.t("kayit.sifreIpucu", KayitService.MIN_SIFRE_UZUNLUGU));
        hazirla();
    }

    private void hastaneleriYukle() {
        hastane.setSecenekler(null, hastaneDao.ara(il.getSecilen(), null, null));
    }

    @Override
    protected void kaydet() throws Exception {
        Brans secilenKlinik = (Brans) klinik.getSelectedItem();
        if (secilenKlinik == null) {
            throw new IsKuraliException(Dil.t("doktorForm.klinikYok"));
        }
        Set<DayOfWeek> gunler = EnumSet.noneOf(DayOfWeek.class);
        gunKutulari.forEach((gun, kutu) -> {
            if (kutu.isSelected()) {
                gunler.add(gun);
            }
        });

        Doktor d = new Doktor(kullaniciAdi.getText(), ad.getText(), soyad.getText(),
                secilenKlinik, hastane.getSecilen(), odaNo.getText());
        d.setCalismaGunleri(gunler);
        d.setTelefon(telefon.getText());
        d.setEmail(email.getText());
        kayitService.doktorKaydet(d, new String(sifre.getPassword()));
    }
}
