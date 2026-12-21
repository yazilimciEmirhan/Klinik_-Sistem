package com.klinik.ui.bilesen;

import java.awt.Component;

import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

import com.klinik.ui.tema.Tema;

/** Tablo hücrelerine iç boşluk verir ve seçim renklerini temaya uydurur. */
public class HucreRenderer extends DefaultTableCellRenderer {

    private static final long serialVersionUID = 1L;

    @Override
    public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili, boolean odakli,
            int satir, int sutun) {
        super.getTableCellRendererComponent(tablo, deger == null ? "–" : deger, secili, false, satir, sutun);
        setBorder(new EmptyBorder(0, 12, 0, 12));
        setBackground(secili ? Tema.BIRINCIL_ACIK : Tema.YUZEY);
        setForeground(Tema.METIN);
        return this;
    }
}
