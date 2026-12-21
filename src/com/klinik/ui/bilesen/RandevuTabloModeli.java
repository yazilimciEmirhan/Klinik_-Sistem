package com.klinik.ui.bilesen;

import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

import com.klinik.model.Randevu;
import com.klinik.model.RandevuDurumu;
import com.klinik.i18n.Dil;
import com.klinik.ui.tema.Tema;

/**
 * Randevu listesini tabloda göstermek için tablo modeli.
 * Her ekran hangi sütunları istediğini kurucuda söyler; aynı sınıf hasta, doktor
 * ve yönetici ekranlarında farklı görünümlerle yeniden kullanılır.
 */
public class RandevuTabloModeli extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    /** Her sütun ve bir Randevu'dan değerini nasıl okuyacağı. Başlık, seçili dilden "sutun.XXX" anahtarıyla gelir. */
    public enum Sutun {
        NO(Randevu::getRandevuNo),
        TARIH(Randevu::getTarihSaatMetni),
        SAAT(r -> r.getTarihSaat().toLocalTime().toString()),
        HASTA(r -> r.getHasta().getGorunenAd()),
        TC(r -> r.getHasta().getTcNo()),
        DOKTOR(r -> r.getDoktor().getGorunenAd()),
        BRANS(r -> r.getDoktor().getBrans().getAd()),
        HASTANE(r -> r.getDoktor().getHastane().getAd()),
        KONUM(r -> r.getDoktor().getHastane().getKonum()),
        ODA(r -> r.getDoktor().getOdaNo()),
        DURUM(Randevu::getDurum),
        SIKAYET(Randevu::getSikayet);

        private final Function<Randevu, Object> okuyucu;

        Sutun(Function<Randevu, Object> okuyucu) {
            this.okuyucu = okuyucu;
        }

        String baslik() {
            return Dil.t("sutun." + name());
        }
    }

    private final Sutun[] sutunlar;
    private List<Randevu> randevular = new ArrayList<>();

    public RandevuTabloModeli(Sutun... sutunlar) {
        this.sutunlar = sutunlar;
    }

    public void setRandevular(List<Randevu> randevular) {
        this.randevular = new ArrayList<>(randevular);
        fireTableDataChanged();
    }

    public Randevu getRandevu(int satir) {
        return randevular.get(satir);
    }

    public List<Randevu> getRandevular() {
        return randevular;
    }

    @Override
    public int getRowCount() {
        return randevular.size();
    }

    @Override
    public int getColumnCount() {
        return sutunlar.length;
    }

    @Override
    public String getColumnName(int sutun) {
        return sutunlar[sutun].baslik();
    }

    @Override
    public Object getValueAt(int satir, int sutun) {
        return sutunlar[sutun].okuyucu.apply(randevular.get(satir));
    }

    /** Bu modelle tablo oluşturur: durum sütunu renkli rozet, iptal edilen satırlar soluk görünür. */
    public Tablo tabloOlustur() {
        Tablo tablo = new Tablo(this);
        tablo.setDefaultRenderer(Object.class, new RandevuHucresi());
        return tablo;
    }

    private class RandevuHucresi extends HucreRenderer {

        private static final long serialVersionUID = 1L;
        private final Rozet rozet = new Rozet();

        @Override
        public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili, boolean odakli,
                int satir, int sutun) {
            Color zemin = secili ? Tema.BIRINCIL_ACIK : Tema.YUZEY;
            if (deger instanceof RandevuDurumu durum) {
                rozet.ayarla(durum, zemin);
                return rozet;
            }
            super.getTableCellRendererComponent(tablo, deger, secili, odakli, satir, sutun);
            if (getRandevu(tablo.convertRowIndexToModel(satir)).getDurum() == RandevuDurumu.IPTAL) {
                setForeground(Tema.PASIF);
            }
            return this;
        }
    }

    /** Durumu yuvarlak, renkli bir etiket (rozet) olarak çizer. */
    private static class Rozet extends JLabel {

        private static final long serialVersionUID = 1L;
        private Color zemin;
        private Color rozetRengi;
        private Color yaziRengi;

        void ayarla(RandevuDurumu durum, Color hucreZemini) {
            setText(durum.getAciklama());
            zemin = hucreZemini;
            switch (durum) {
                case AKTIF -> { rozetRengi = Tema.BIRINCIL_ACIK; yaziRengi = Tema.BIRINCIL_KOYU; }
                case TAMAMLANDI -> { rozetRengi = Tema.BASARI_ACIK; yaziRengi = Tema.BASARI; }
                case IPTAL -> { rozetRengi = Tema.PASIF_ACIK; yaziRengi = Tema.METIN_SOLUK; }
                case GELMEDI -> { rozetRengi = Tema.TEHLIKE_ACIK; yaziRengi = Tema.TEHLIKE_KOYU; }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            g2.setColor(zemin);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(Tema.YAZI_KUCUK_KALIN);
            FontMetrics fm = g2.getFontMetrics();
            int genislik = fm.stringWidth(getText()) + 20;
            int yukseklik = 22;
            int y = (getHeight() - yukseklik) / 2;
            g2.setColor(rozetRengi);
            g2.fillRoundRect(12, y, genislik, yukseklik, yukseklik, yukseklik);
            g2.setColor(yaziRengi);
            g2.drawString(getText(), 22, y + (yukseklik + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
