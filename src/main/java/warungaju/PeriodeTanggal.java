package warungaju;

import java.time.LocalDate;

/** Pencocokan tanggal untuk filter opsional bulan dan tahun. */
final class PeriodeTanggal {
    private PeriodeTanggal() {}

    static boolean sesuai(LocalDate tanggal, int bulan, Integer tahun) {
        return tanggal != null
            && (bulan == 0 || tanggal.getMonthValue() == bulan)
            && (tahun == null || tanggal.getYear() == tahun);
    }
}
