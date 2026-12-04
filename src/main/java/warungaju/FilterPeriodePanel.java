package warungaju;

import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.Year;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.RowFilter;
import javax.swing.table.TableModel;

/** Filter bulan dan tahun yang dipakai bersama oleh halaman transaksi dan laporan. */
final class FilterPeriodePanel extends JPanel {
    private static final String[] NAMA_BULAN = {
        "Semua bulan", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private final JComboBox<String> bulan = new JComboBox<>(NAMA_BULAN);
    private final JComboBox<String> tahun = new JComboBox<>();
    private final Set<Integer> daftarTahun = new TreeSet<>(Collections.reverseOrder());
    private final Runnable saatBerubah;

    FilterPeriodePanel(Collection<LocalDate> tanggal, Runnable saatBerubah) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 2));
        this.saatBerubah = saatBerubah;
        setOpaque(false);

        daftarTahun.add(Year.now().getValue());
        if (tanggal != null) {
            for (LocalDate tanggalItem : tanggal) {
                if (tanggalItem != null) daftarTahun.add(tanggalItem.getYear());
            }
        }
        tahun.addItem("Semua tahun");
        for (Integer nilai : daftarTahun) tahun.addItem(String.valueOf(nilai));

        style(bulan);
        style(tahun);
        add(label("Bulan"));
        add(bulan);
        add(label("Tahun"));
        add(tahun);

        bulan.addActionListener(event -> this.saatBerubah.run());
        tahun.addActionListener(event -> this.saatBerubah.run());
    }

    void pastikanTahunAda(int tahunBaru) {
        if (daftarTahun.add(tahunBaru)) {
            Object selected = tahun.getSelectedItem();
            tahun.removeAllItems();
            tahun.addItem("Semua tahun");
            for (Integer nilai : daftarTahun) tahun.addItem(String.valueOf(nilai));
            if (selected != null) tahun.setSelectedItem(selected);
        }
    }

    int getSelectedBulan() {
        return bulan.getSelectedIndex();
    }

    Integer getSelectedTahun() {
        if (tahun.getSelectedIndex() > 0) {
            return Integer.valueOf((String) tahun.getSelectedItem());
        }
        return null;
    }

    boolean cocokPeriode(int tahunItem, int bulanItem) {
        int pilihanBulan = getSelectedBulan();
        Integer pilihanTahun = getSelectedTahun();
        return (pilihanBulan == 0 || bulanItem == pilihanBulan)
            && (pilihanTahun == null || tahunItem == pilihanTahun);
    }

    String deskripsiPeriode() {
        int pilihanBulan = getSelectedBulan();
        Integer pilihanTahun = getSelectedTahun();
        if (pilihanBulan == 0 && pilihanTahun == null) {
            return "Semua Periode";
        }
        if (pilihanBulan > 0 && pilihanTahun != null) {
            return NAMA_BULAN[pilihanBulan] + " " + pilihanTahun;
        }
        if (pilihanBulan > 0) {
            return "Bulan " + NAMA_BULAN[pilihanBulan] + " (Semua Tahun)";
        }
        return "Tahun " + pilihanTahun;
    }

    boolean cocok(LocalDate tanggalItem) {
        return PeriodeTanggal.sesuai(tanggalItem, getSelectedBulan(), getSelectedTahun());
    }

    boolean semuaDipilih() {
        return bulan.getSelectedIndex() == 0 && tahun.getSelectedIndex() == 0;
    }

    RowFilter<TableModel, Integer> filterTabel(final int kolomTanggal) {
        return new RowFilter<TableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                Object value = entry.getValue(kolomTanggal);
                return value instanceof LocalDate && cocok((LocalDate) value);
            }
        };
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UI.TEXT_MUTED);
        label.setFont(new java.awt.Font(UI.FONT, java.awt.Font.BOLD, 13));
        return label;
    }

    private void style(JComboBox<String> combo) {
        combo.setBackground(UI.INPUT_BG);
        combo.setForeground(UI.TEXT_LIGHT);
        combo.setFont(new java.awt.Font(UI.FONT, java.awt.Font.PLAIN, 13));
        combo.setPreferredSize(new java.awt.Dimension(140, 38));
    }
}
