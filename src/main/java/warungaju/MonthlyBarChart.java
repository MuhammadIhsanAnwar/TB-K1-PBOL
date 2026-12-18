package warungaju;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.JPanel;

/** Bar chart ringkas per bulan untuk ringkasan Dashboard. */
final class MonthlyBarChart extends JPanel {
    enum Metric {
        TRANSACTIONS,
        INCOME,
        EXPENSE
    }

    private static final int MONTH_COUNT = 6;

    private final double[] values;
    private final Color barColor;
    private final YearMonth firstMonth;
    private final boolean countMetric;

    MonthlyBarChart(List<Transaksi> transactions, Metric metric, Color barColor, YearMonth endMonth) {
        Objects.requireNonNull(transactions, "transactions");
        Objects.requireNonNull(metric, "metric");
        this.barColor = Objects.requireNonNull(barColor, "barColor");
        Objects.requireNonNull(endMonth, "endMonth");
        firstMonth = endMonth.minusMonths(MONTH_COUNT - 1);
        countMetric = metric == Metric.TRANSACTIONS;
        values = aggregate(transactions, metric, firstMonth);
        setOpaque(false);
        setPreferredSize(new Dimension(180, 170));
    }

    static double[] aggregate(List<Transaksi> transactions, Metric metric, YearMonth firstMonth) {
        Objects.requireNonNull(transactions, "transactions");
        Objects.requireNonNull(metric, "metric");
        Objects.requireNonNull(firstMonth, "firstMonth");
        double[] result = new double[MONTH_COUNT];
        YearMonth lastMonth = firstMonth.plusMonths(MONTH_COUNT - 1);

        for (Transaksi transaction : transactions) {
            YearMonth month = YearMonth.from(transaction.getTanggal());
            if (month.isBefore(firstMonth) || month.isAfter(lastMonth)) {
                continue;
            }
            int index = (int) ChronoUnit.MONTHS.between(firstMonth, month);
            if (metric == Metric.TRANSACTIONS) {
                result[index]++;
            } else if ((metric == Metric.INCOME && Transaksi.PEMASUKAN.equals(transaction.getJenis()))
                    || (metric == Metric.EXPENSE && Transaksi.PENGELUARAN.equals(transaction.getJenis()))) {
                result[index] += transaction.getNominal();
            }
        }
        return result;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(new Font(UI.FONT, Font.PLAIN, 10));

        int left = 43;
        int right = getWidth() - 6;
        int top = 12;
        int bottom = getHeight() - 25;
        int plotWidth = right - left;
        int plotHeight = bottom - top;
        if (plotWidth <= 0 || plotHeight <= 0) {
            g.dispose();
            return;
        }

        double maximum = 0;
        for (double value : values) {
            maximum = Math.max(maximum, value);
        }
        double axisMaximum = countMetric
            ? Math.max(3, Math.ceil(maximum / 3) * 3)
            : (maximum > 0 ? maximum * 1.15 : 1);
        FontMetrics metrics = g.getFontMetrics();

        for (int tick = 0; tick <= 3; tick++) {
            int y = bottom - plotHeight * tick / 3;
            g.setColor(UI.GLASS_BORDER);
            g.drawLine(left, y, right, y);
            String label = compactValue(axisMaximum * tick / 3);
            g.setColor(UI.TEXT_MUTED);
            g.drawString(label, left - metrics.stringWidth(label) - 5, y + metrics.getAscent() / 2);
        }

        int slotWidth = plotWidth / MONTH_COUNT;
        for (int i = 0; i < MONTH_COUNT; i++) {
            int center = left + slotWidth * i + slotWidth / 2;
            int barHeight = (int) Math.round(plotHeight * values[i] / axisMaximum);
            int barWidth = Math.max(5, slotWidth * 2 / 5);
            g.setColor(barColor);
            g.fillRoundRect(center - barWidth / 2, bottom - barHeight,
                barWidth, Math.max(0, barHeight), 6, 6);

            String month = firstMonth.plusMonths(i).getMonth()
                .getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID"));
            int labelWidth = metrics.stringWidth(month);
            g.setColor(UI.TEXT_MUTED);
            g.drawString(month, center - labelWidth / 2, getHeight() - 6);
        }

        if (maximum == 0) {
            String empty = "Belum ada data";
            g.setColor(UI.TEXT_MUTED);
            g.drawString(empty, left + (plotWidth - metrics.stringWidth(empty)) / 2,
                top + plotHeight / 2);
        }
        g.dispose();
    }

    private String compactValue(double value) {
        if (countMetric) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        if (value >= 1_000_000) {
            return String.format(Locale.ROOT, "%.1f jt", value / 1_000_000);
        }
        if (value >= 1_000) {
            return String.format(Locale.ROOT, "%.0f rb", value / 1_000);
        }
        return String.format(Locale.ROOT, "%.0f", value);
    }
}
