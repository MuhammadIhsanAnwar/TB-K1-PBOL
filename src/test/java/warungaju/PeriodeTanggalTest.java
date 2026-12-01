package warungaju;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PeriodeTanggalTest {
    @Test
    void filtersByMonthAndYearIndependentlyOrTogether() {
        LocalDate target = LocalDate.of(2025, 3, 12);

        assertTrue(PeriodeTanggal.sesuai(target, 0, null));
        assertTrue(PeriodeTanggal.sesuai(target, 3, null));
        assertTrue(PeriodeTanggal.sesuai(target, 0, 2025));
        assertTrue(PeriodeTanggal.sesuai(target, 3, 2025));
        assertFalse(PeriodeTanggal.sesuai(target, 2, 2025));
        assertFalse(PeriodeTanggal.sesuai(target, 3, 2024));
        assertFalse(PeriodeTanggal.sesuai(null, 0, null));
    }
}
