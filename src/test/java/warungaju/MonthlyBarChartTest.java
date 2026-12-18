package warungaju;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class MonthlyBarChartTest {
    private final YearMonth firstMonth = YearMonth.of(2026, 1);

    @Test
    void aggregatesTransactionCountAndMoneyByMonth() {
        Transaksi income = new Transaksi(LocalDate.of(2026, 1, 12),
            Transaksi.PEMASUKAN, "Penjualan", 1000, "Tunai");
        Transaksi moreIncome = new Transaksi(LocalDate.of(2026, 1, 23),
            Transaksi.PEMASUKAN, "Penjualan", 2500, "Transfer");
        Transaksi expense = new Transaksi(LocalDate.of(2026, 2, 5),
            Transaksi.PENGELUARAN, "Operasional", 750, "Listrik");
        Transaksi outsidePeriod = new Transaksi(LocalDate.of(2025, 12, 31),
            Transaksi.PEMASUKAN, "Penjualan", 9000, "Lama");
        java.util.List<Transaksi> transactions = Arrays.asList(
            income, moreIncome, expense, outsidePeriod);

        assertArrayEquals(new double[]{2, 1, 0, 0, 0, 0},
            MonthlyBarChart.aggregate(transactions, MonthlyBarChart.Metric.TRANSACTIONS, firstMonth));
        assertArrayEquals(new double[]{3500, 0, 0, 0, 0, 0},
            MonthlyBarChart.aggregate(transactions, MonthlyBarChart.Metric.INCOME, firstMonth));
        assertArrayEquals(new double[]{0, 750, 0, 0, 0, 0},
            MonthlyBarChart.aggregate(transactions, MonthlyBarChart.Metric.EXPENSE, firstMonth));
    }

    @Test
    void returnsZeroValuesWhenThereAreNoTransactions() {
        assertArrayEquals(new double[6], MonthlyBarChart.aggregate(Collections.<Transaksi>emptyList(),
            MonthlyBarChart.Metric.TRANSACTIONS, firstMonth));
    }
}
