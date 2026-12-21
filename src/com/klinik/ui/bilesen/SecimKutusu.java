package com.klinik.ui.bilesen;

import java.util.List;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;

/**
 * İlk satırında "Farketmez" / "Seçiniz" gibi bir boş seçenek bulunabilen açılır liste.
 * Generic'tir: SecimKutusu<Hastane> yalnızca Hastane döndürür; boş seçenek seçiliyse null döner.
 * Böylece ekran kodu "seçili olan String mi, Hastane mi?" diye kontrol etmek zorunda kalmaz.
 */
public class SecimKutusu<T> extends JComboBox<Object> {

    private static final long serialVersionUID = 1L;

    /**
     * Seçenekleri değiştirir. Önceki seçim yeni listede de varsa korunur.
     * Model değiştirilirken olay (ActionEvent) tetiklenmez; zincirleme yüklemeyi çağıran taraf yönetir.
     */
    public void setSecenekler(String bosSecenek, List<? extends T> secenekler) {
        Object onceki = getSelectedItem();
        DefaultComboBoxModel<Object> model = new DefaultComboBoxModel<>();
        if (bosSecenek != null) {
            model.addElement(bosSecenek);
        }
        secenekler.forEach(model::addElement);
        if (onceki != null && !(onceki instanceof String) && model.getIndexOf(onceki) >= 0) {
            model.setSelectedItem(onceki);
        }
        setModel(model);
    }

    /** Seçili nesne; boş seçenek ("Farketmez") seçiliyse null. */
    @SuppressWarnings("unchecked")
    public T getSecilen() {
        Object secili = getSelectedItem();
        return (secili == null || secili instanceof String) ? null : (T) secili;
    }

    /** null verilirse boş seçeneğe döner. Seçim değişince dinleyiciler çalışır. */
    public void setSecilen(T deger) {
        if (deger == null) {
            if (getItemCount() > 0) {
                setSelectedIndex(0);
            }
        } else {
            setSelectedItem(deger);
        }
    }
}
