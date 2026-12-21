package com.klinik.ui.bilesen;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import java.util.Locale;
import java.util.function.IntPredicate;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

import com.klinik.i18n.Dil;
import com.klinik.ui.tema.Tema;

/**
 * Uygulamadaki tüm tabloların ortak görünümü: yüksek satırlar, dikey çizgi yok,
 * sade başlık, boşken açıklayıcı mesaj, sıralama ve filtreleme desteği.
 */
public class Tablo extends JTable {

    private static final long serialVersionUID = 1L;
    private static final Locale TR = Locale.of("tr", "TR");

    private String bosMesaj = Dil.t("tablo.bos");

    public Tablo(TableModel model) {
        super(model);
        setRowHeight(40);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(Tema.CIZGI);
        setIntercellSpacing(new Dimension(0, 1));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setAutoCreateRowSorter(true);
        setBackground(Tema.YUZEY);
        setDefaultRenderer(Object.class, new HucreRenderer());
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setDefaultRenderer(new BaslikRenderer());
    }

    public void setBosMesaj(String bosMesaj) {
        this.bosMesaj = bosMesaj;
        repaint();
    }

    /** Sıralama/filtre açıkken ekrandaki satır ile modeldeki satır farklı olabilir; modeldeki numarayı verir. */
    public int seciliModelSatiri() {
        int satir = getSelectedRow();
        return satir < 0 ? -1 : convertRowIndexToModel(satir);
    }

    /** Yalnızca koşulu sağlayan (model) satırlarını gösterir; null verilirse filtre kalkar. */
    @SuppressWarnings("unchecked")
    public void setSatirFiltresi(IntPredicate gosterilsinMi) {
        TableRowSorter<TableModel> siralayici = (TableRowSorter<TableModel>) getRowSorter();
        siralayici.setRowFilter(gosterilsinMi == null ? null : new RowFilter<TableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> satir) {
                return gosterilsinMi.test(satir.getIdentifier());
            }
        });
    }

    /** Arama kutuları için: model satırındaki herhangi bir hücre metni içeriyor mu? (büyük/küçük harf duyarsız) */
    public boolean satirMetniIceriyor(int modelSatiri, String aranan) {
        if (aranan == null || aranan.isBlank()) {
            return true;
        }
        String kucuk = aranan.trim().toLowerCase(TR);
        TableModel m = getModel();
        for (int s = 0; s < m.getColumnCount(); s++) {
            Object deger = m.getValueAt(modelSatiri, s);
            if (deger != null && deger.toString().toLowerCase(TR).contains(kucuk)) {
                return true;
            }
        }
        return false;
    }

    /** Sütunların göreli genişlikleri (ör. 80, 200, 120): tablo genişledikçe bu oranlarla paylaştırılır. */
    public void sutunGenislikleri(int... genislikler) {
        for (int i = 0; i < genislikler.length && i < getColumnCount(); i++) {
            getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
    }

    /** Tabloyu temaya uygun çerçeveli bir kaydırma alanına koyar. */
    public JScrollPane kaydirmali() {
        JScrollPane kaydirma = new JScrollPane(this);
        kaydirma.setBorder(BorderFactory.createLineBorder(Tema.CIZGI));
        kaydirma.getViewport().setBackground(Tema.YUZEY);
        return kaydirma;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getRowCount() == 0 && bosMesaj != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            g2.setFont(Tema.YAZI);
            g2.setColor(Tema.METIN_SOLUK);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(bosMesaj, (getWidth() - fm.stringWidth(bosMesaj)) / 2, 60);
            g2.dispose();
        }
    }

    /** Sütun başlıkları: açık gri zemin, kalın küçük yazı, sıralama yönü oku. */
    private static class BaslikRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili, boolean odakli,
                int satir, int sutun) {
            String metin = deger == null ? "" : deger.toString();
            RowSorter<?> siralayici = tablo.getRowSorter();
            if (siralayici != null) {
                List<? extends RowSorter.SortKey> anahtarlar = siralayici.getSortKeys();
                if (!anahtarlar.isEmpty() && anahtarlar.get(0).getColumn() == tablo.convertColumnIndexToModel(sutun)) {
                    metin += anahtarlar.get(0).getSortOrder() == SortOrder.ASCENDING ? "  ↑" : "  ↓";
                }
            }
            JLabel l = (JLabel) super.getTableCellRendererComponent(tablo, metin, false, false, satir, sutun);
            l.setFont(Tema.YAZI_KUCUK_KALIN);
            l.setForeground(Tema.METIN_SOLUK);
            l.setBackground(Tema.YUZEY_IKINCIL);
            l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Tema.CIZGI), new EmptyBorder(11, 12, 11, 12)));
            return l;
        }
    }
}
