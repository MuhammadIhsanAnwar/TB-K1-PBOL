package warungaju;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import javax.swing.*;

/**
 * Visualisasi grafik batang bulanan yang ringan dan responsif untuk membandingkan
 * Pemasukan, Pengeluaran, dan Arus Kas dalam satu tahun, lengkap dengan tooltip Rupiah.
 */
public class GrafikKeuanganPanel extends JPanel {
    private static final String[] BULAN_SINGKAT = {
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };
    private static final String[] BULAN_PENUH = {
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private static final Color WARNA_PEMASUKAN = new Color(46, 139, 87);
    private static final Color WARNA_PENGELUARAN = new Color(180, 55, 48);
    private static final Color WARNA_ARUS_KAS = new Color(196, 122, 44);
    private static final Color GRID_LINE = new Color(236, 228, 221);
    private static final Color ZERO_LINE = new Color(175, 158, 148);
    private static final Color HOVER_BG = new Color(180, 55, 48, 16);

    private final List<Transaksi> semuaTransaksi;
    private final JComboBox<Integer> filterTahun = new JComboBox<>();
    private final ChartCanvas canvas = new ChartCanvas();
    private List<BulanData> dataBulan = new ArrayList<>();

    public GrafikKeuanganPanel(List<Transaksi> transaksi) {
        this.semuaTransaksi = transaksi == null ? Collections.<Transaksi>emptyList() : transaksi;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);

        JPanel container = UI.glassPanel();
        container.setLayout(new BorderLayout(0, 12));
        container.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JLabel title = UI.htmlLabel("<html><h2 style='color:#FFFFF0;margin:0'>Grafik Keuangan Bulanan</h2>"
            + "<font color='#C8D0FF'>Perbandingan pemasukan, pengeluaran, dan arus kas per bulan</font></html>");
        header.add(title, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightControls.setOpaque(false);
        rightControls.add(legendItem("Pemasukan", WARNA_PEMASUKAN));
        rightControls.add(legendItem("Pengeluaran", WARNA_PENGELUARAN));
        rightControls.add(legendItem("Arus Kas", WARNA_ARUS_KAS));

        JLabel lblTahun = new JLabel("Tahun");
        lblTahun.setForeground(UI.TEXT_MUTED);
        lblTahun.setFont(new Font(UI.FONT, Font.BOLD, 12));
        rightControls.add(lblTahun);

        Set<Integer> years = new TreeSet<>(Collections.reverseOrder());
        int currentYear = Year.now().getValue();
        years.add(currentYear);
        for (Transaksi t : this.semuaTransaksi) {
            if (t != null && t.getTanggal() != null) {
                years.add(t.getTanggal().getYear());
            }
        }
        for (Integer y : years) {
            filterTahun.addItem(y);
        }
        filterTahun.setPreferredSize(new Dimension(96, 34));
        filterTahun.setBackground(UI.INPUT_BG);
        filterTahun.setForeground(UI.TEXT_LIGHT);
        filterTahun.setFont(new Font(UI.FONT, Font.BOLD, 13));
        filterTahun.setSelectedItem(currentYear);
        filterTahun.addActionListener(e -> perbaruiData());
        rightControls.add(filterTahun);

        header.add(rightControls, BorderLayout.EAST);
        container.add(header, BorderLayout.NORTH);

        canvas.setPreferredSize(new Dimension(600, 260));
        canvas.setMinimumSize(new Dimension(320, 210));
        container.add(canvas, BorderLayout.CENTER);
        add(container, BorderLayout.CENTER);

        perbaruiData();
    }

    private void perbaruiData() {
        Integer selectedYear = (Integer) filterTahun.getSelectedItem();
        int tahun = selectedYear != null ? selectedYear : Year.now().getValue();
        dataBulan = hitungBulanan(semuaTransaksi, tahun);
        canvas.repaint();
    }

    static List<BulanData> hitungBulanan(List<Transaksi> transaksi, int tahun) {
        double[] masuk = new double[12];
        double[] keluar = new double[12];
        double[] hpp = new double[12];
        if (transaksi != null) {
            for (Transaksi t : transaksi) {
                if (t == null || t.getTanggal() == null || t.getTanggal().getYear() != tahun) {
                    continue;
                }
                int idx = t.getTanggal().getMonthValue() - 1;
                if (Transaksi.PEMASUKAN.equals(t.getJenis())) {
                    masuk[idx] += t.getNominal();
                    hpp[idx] += t.getHpp();
                } else if (Transaksi.PENGELUARAN.equals(t.getJenis())) {
                    keluar[idx] += t.getNominal();
                }
            }
        }
        List<BulanData> result = new ArrayList<>(12);
        for (int i = 0; i < 12; i++) {
            result.add(new BulanData(i + 1, BULAN_SINGKAT[i], BULAN_PENUH[i],
                masuk[i], keluar[i], hpp[i]));
        }
        return result;
    }

    private JPanel legendItem(String text, final Color color) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        p.setOpaque(false);
        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(10, 10));
        JLabel label = new JLabel(text);
        label.setForeground(UI.TEXT_MUTED);
        label.setFont(new Font(UI.FONT, Font.PLAIN, 12));
        p.add(dot);
        p.add(label);
        return p;
    }

    static final class BulanData {
        final int bulan;
        final String singkat;
        final String penuh;
        final double pemasukan;
        final double pengeluaran;
        final double hpp;
        final double arusKas;
        final double labaBersih;

        BulanData(int bulan, String singkat, String penuh,
                  double pemasukan, double pengeluaran, double hpp) {
            this.bulan = bulan;
            this.singkat = singkat;
            this.penuh = penuh;
            this.pemasukan = pemasukan;
            this.pengeluaran = pengeluaran;
            this.hpp = hpp;
            this.arusKas = pemasukan - pengeluaran;
            this.labaBersih = pemasukan - hpp - pengeluaran;
        }
    }

    private final class ChartCanvas extends JPanel {
        private int hoveredMonth = -1;
        private Point mousePoint;

        ChartCanvas() {
            setOpaque(false);
            MouseAdapter mouseHandler = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    mousePoint = e.getPoint();
                    int idx = resolveMonthIndex(e.getX());
                    if (idx != hoveredMonth) {
                        hoveredMonth = idx;
                    }
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hoveredMonth = -1;
                    mousePoint = null;
                    repaint();
                }
            };
            addMouseMotionListener(mouseHandler);
            addMouseListener(mouseHandler);
        }

        private int resolveMonthIndex(int x) {
            int leftPad = 82;
            int rightPad = 18;
            int plotW = getWidth() - leftPad - rightPad;
            if (plotW <= 0 || x < leftPad || x > leftPad + plotW) {
                return -1;
            }
            int idx = (int) ((x - leftPad) / (plotW / 12.0));
            return Math.max(0, Math.min(11, idx));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int leftPad = 82;
            int rightPad = 18;
            int topPad = 16;
            int bottomPad = 32;
            int plotW = Math.max(100, w - leftPad - rightPad);
            int plotH = Math.max(80, h - topPad - bottomPad);

            double maxVal = 0;
            double minVal = 0;
            boolean hasAnyData = false;
            for (BulanData b : dataBulan) {
                if (b.pemasukan != 0 || b.pengeluaran != 0 || b.arusKas != 0) {
                    hasAnyData = true;
                }
                maxVal = Math.max(maxVal, Math.max(b.pemasukan, Math.max(b.pengeluaran, b.arusKas)));
                minVal = Math.min(minVal, b.arusKas);
            }
            if (maxVal == 0 && minVal == 0) {
                maxVal = 1_000_000;
            } else {
                maxVal = niceUpper(maxVal);
                minVal = minVal < 0 ? -niceUpper(Math.abs(minVal)) : 0;
            }
            double range = Math.max(1, maxVal - minVal);
            int zeroY = topPad + (int) Math.round((maxVal / range) * plotH);

            // Grid lines & Y-axis labels
            int steps = 4;
            g.setFont(new Font(UI.FONT, Font.PLAIN, 11));
            for (int s = 0; s <= steps; s++) {
                double val = minVal + (range * s / steps);
                int y = topPad + plotH - (int) Math.round(((val - minVal) / range) * plotH);
                g.setColor(Math.abs(val) < 0.5 ? ZERO_LINE : GRID_LINE);
                g.setStroke(new BasicStroke(Math.abs(val) < 0.5 ? 1.2f : 1f));
                g.drawLine(leftPad, y, leftPad + plotW, y);

                String lbl = formatAxis(val);
                FontMetrics fm = g.getFontMetrics();
                g.setColor(UI.TEXT_MUTED);
                g.drawString(lbl, leftPad - 8 - fm.stringWidth(lbl), y + 4);
            }

            double groupW = plotW / 12.0;
            int barW = Math.max(4, Math.min(18, (int) ((groupW - 14) / 3)));
            int gap = Math.max(2, barW / 4);
            int totalBarsW = barW * 3 + gap * 2;

            for (int i = 0; i < dataBulan.size(); i++) {
                BulanData b = dataBulan.get(i);
                int gx = leftPad + (int) Math.round(i * groupW);
                int gw = (int) Math.round(groupW);

                if (i == hoveredMonth) {
                    g.setColor(HOVER_BG);
                    g.fillRoundRect(gx + 2, topPad, gw - 4, plotH, 8, 8);
                }

                int startX = gx + (gw - totalBarsW) / 2;
                drawBar(g, startX, zeroY, barW, b.pemasukan, range, plotH, WARNA_PEMASUKAN);
                drawBar(g, startX + barW + gap, zeroY, barW, b.pengeluaran, range, plotH, WARNA_PENGELUARAN);
                drawBar(g, startX + (barW + gap) * 2, zeroY, barW, b.arusKas, range, plotH, WARNA_ARUS_KAS);

                g.setFont(new Font(UI.FONT, i == hoveredMonth ? Font.BOLD : Font.PLAIN, 11));
                g.setColor(i == hoveredMonth ? UI.ACCENT : UI.TEXT_MUTED);
                FontMetrics fm = g.getFontMetrics();
                int labelX = gx + (gw - fm.stringWidth(b.singkat)) / 2;
                g.drawString(b.singkat, labelX, topPad + plotH + 18);
            }

            if (!hasAnyData) {
                g.setFont(new Font(UI.FONT, Font.ITALIC, 12));
                g.setColor(UI.TEXT_MUTED);
                String msg = "Belum ada transaksi tercatat pada tahun " + filterTahun.getSelectedItem();
                FontMetrics fm = g.getFontMetrics();
                g.drawString(msg, leftPad + (plotW - fm.stringWidth(msg)) / 2, topPad + plotH / 2);
            }

            if (hoveredMonth >= 0 && hoveredMonth < dataBulan.size()) {
                drawTooltip(g, dataBulan.get(hoveredMonth), w, h);
            }
            g.dispose();
        }

        private void drawBar(Graphics2D g, int x, int zeroY, int w, double value,
                             double range, int plotH, Color color) {
            if (Math.abs(value) < 0.01) return;
            int barH = Math.max(2, (int) Math.round((Math.abs(value) / range) * plotH));
            int y = value >= 0 ? zeroY - barH : zeroY;
            g.setColor(color);
            g.fillRoundRect(x, y, w, barH, 4, 4);
        }

        private void drawTooltip(Graphics2D g, BulanData b, int canvasW, int canvasH) {
            Integer tahunObj = (Integer) filterTahun.getSelectedItem();
            String header = b.penuh + " " + (tahunObj != null ? tahunObj : "");
            String l1 = "Pemasukan   : " + UI.money(b.pemasukan);
            String l2 = "Pengeluaran : " + UI.money(b.pengeluaran);
            String l3 = "Arus Kas    : " + UI.money(b.arusKas);

            Font titleFont = new Font(UI.FONT, Font.BOLD, 12);
            Font bodyFont = new Font(UI.FONT, Font.PLAIN, 12);
            FontMetrics tfm = g.getFontMetrics(titleFont);
            FontMetrics bfm = g.getFontMetrics(bodyFont);

            int boxW = Math.max(tfm.stringWidth(header),
                Math.max(bfm.stringWidth(l1), Math.max(bfm.stringWidth(l2), bfm.stringWidth(l3)))) + 28;
            int boxH = 88;

            int anchorX = mousePoint != null ? mousePoint.x + 14 : canvasW / 2;
            int anchorY = mousePoint != null ? mousePoint.y - boxH / 2 : 20;
            if (anchorX + boxW > canvasW - 8) anchorX -= (boxW + 28);
            if (anchorX < 8) anchorX = 8;
            if (anchorY < 8) anchorY = 8;
            if (anchorY + boxH > canvasH - 8) anchorY = canvasH - boxH - 8;

            g.setColor(new Color(45, 34, 29, 240));
            g.fill(new RoundRectangle2D.Float(anchorX, anchorY, boxW, boxH, 10, 10));
            g.setColor(UI.ACCENT);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(anchorX, anchorY, boxW, boxH, 10, 10));

            int tx = anchorX + 12;
            g.setFont(titleFont);
            g.setColor(Color.WHITE);
            g.drawString(header, tx, anchorY + 20);

            g.setFont(bodyFont);
            g.setColor(new Color(145, 232, 179));
            g.drawString(l1, tx, anchorY + 40);
            g.setColor(new Color(255, 168, 160));
            g.drawString(l2, tx, anchorY + 58);
            g.setColor(new Color(255, 214, 150));
            g.drawString(l3, tx, anchorY + 76);
        }

        private double niceUpper(double value) {
            if (value <= 0) return 1000;
            double exp = Math.pow(10, Math.floor(Math.log10(value)));
            double frac = value / exp;
            double nice;
            if (frac <= 1.2) nice = 1.2;
            else if (frac <= 1.5) nice = 1.5;
            else if (frac <= 2) nice = 2;
            else if (frac <= 3) nice = 3;
            else if (frac <= 5) nice = 5;
            else if (frac <= 8) nice = 8;
            else nice = 10;
            return nice * exp;
        }

        private String formatAxis(double val) {
            double abs = Math.abs(val);
            String sign = val < -0.5 ? "-" : "";
            if (abs >= 1_000_000_000) {
                return sign + String.format("Rp %.1fM", abs / 1_000_000_000.0);
            }
            if (abs >= 1_000_000) {
                double jt = abs / 1_000_000.0;
                return sign + (jt == Math.floor(jt)
                    ? String.format("Rp %.0f Jt", jt)
                    : String.format("Rp %.1f Jt", jt));
            }
            if (abs >= 1_000) {
                return sign + String.format("Rp %.0f rb", abs / 1_000.0);
            }
            return sign + String.format("Rp %.0f", abs);
        }
    }
}
