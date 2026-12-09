package com.volunteerhub.service;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dto.MonthlyFinanceStat;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StatsServiceTest {

    @Test
    void calculateAttendanceRate_handlesZeroAndBounds() {
        assertEquals(0, StatsService.calculateAttendanceRate(0, 0));
        assertEquals(0, StatsService.calculateAttendanceRate(5, 0));
        assertEquals(50, StatsService.calculateAttendanceRate(10, 20));
        assertEquals(67, StatsService.calculateAttendanceRate(2, 3));
        assertEquals(100, StatsService.calculateAttendanceRate(15, 10));
    }

    @Test
    void buildMonthlySeries_fillsMissingMonthsInChronologicalOrder() {
        List<MonthlyFinanceStat> series = StatsService.buildMonthlySeries(
                YearMonth.of(2026, 12),
                3,
                Map.of("2026-10", new BigDecimal("1000000"), "2026-12", new BigDecimal("2500000")),
                Map.of("2026-11", new BigDecimal("400000")));

        assertEquals(3, series.size());
        assertEquals("2026-10", series.get(0).getMonth());
        assertEquals("10/2026", series.get(0).getLabel());
        assertEquals(new BigDecimal("1000000"), series.get(0).getDonationsConfirmed());
        assertEquals(BigDecimal.ZERO, series.get(0).getExpenses());

        assertEquals("2026-11", series.get(1).getMonth());
        assertEquals(BigDecimal.ZERO, series.get(1).getDonationsConfirmed());
        assertEquals(new BigDecimal("400000"), series.get(1).getExpenses());

        assertEquals("2026-12", series.get(2).getMonth());
        assertEquals(new BigDecimal("2500000"), series.get(2).getDonationsConfirmed());
    }

    @Test
    void csvCell_escapesQuotesCommasAndNeutralizesFormulas() {
        assertEquals("", StatsService.csvCell(null));
        assertEquals("Nguyen Van A", StatsService.csvCell("Nguyen Van A"));
        assertEquals("\"Quy Nhon, Gia Lai\"", StatsService.csvCell("Quy Nhon, Gia Lai"));
        assertEquals("\"Say \"\"Hi\"\"\"", StatsService.csvCell("Say \"Hi\""));
        assertEquals("'=SUM(A1:A2)", StatsService.csvCell("=SUM(A1:A2)"));
        assertEquals("'+123", StatsService.csvCell("+123"));
        assertEquals("'-cmd", StatsService.csvCell("-cmd"));
        assertEquals("'@hack", StatsService.csvCell("@hack"));
    }
}
