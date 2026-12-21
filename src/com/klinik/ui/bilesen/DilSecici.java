package com.klinik.ui.bilesen;

import java.util.function.Consumer;

import javax.swing.JComboBox;

import com.klinik.i18n.Dil;

/**
 * Dil seçim kutusu (Türkçe / English). Seçim değişince Dil ayarlanır ve
 * pencere kendini yeni dilde yeniden kurabilsin diye verilen işlem çalıştırılır.
 */
public class DilSecici extends JComboBox<Dil.Secenek> {

    private static final long serialVersionUID = 1L;

    public DilSecici(Consumer<Dil.Secenek> degisince) {
        super(Dil.Secenek.values());
        setSelectedItem(Dil.secili());
        setToolTipText(Dil.t("dil.secin"));
        addActionListener(e -> {
            Dil.Secenek yeni = (Dil.Secenek) getSelectedItem();
            if (yeni != null && yeni != Dil.secili()) {
                Dil.ayarla(yeni);
                degisince.accept(yeni);
            }
        });
    }
}
