package com.library.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TransactionServiceTest {

    @Test
    void calculateFineReturnsZeroWhenReturnedOnOrBeforeDueDate() {
        LocalDate due = LocalDate.of(2026, 12, 10);
        assertEquals(new BigDecimal("0.00"), TransactionService.calculateFine(due, due));
        assertEquals(new BigDecimal("0.00"), TransactionService.calculateFine(due, due.minusDays(2)));
    }

    @Test
    void calculateFineChargesDailyRateWhenOverdue() {
        LocalDate due = LocalDate.of(2026, 12, 10);
        LocalDate returned = LocalDate.of(2026, 12, 13);
        assertEquals(new BigDecimal("15.00"), TransactionService.calculateFine(due, returned));
    }
}
