/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;
/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.BudgetResponse;
import com.nvp.ledger.dto.DashboardResponse;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.BudgetService;
import com.nvp.ledger.service.DashboardChartView;
import com.nvp.ledger.service.DashboardService;
import com.nvp.ledger.service.TransactionService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    private UserRepository userRepository;
    private TransactionRepository transactionRepository;
    private BudgetService budgetService;
    private TransactionService transactionService;
    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        transactionRepository = mock(TransactionRepository.class);
        budgetService = mock(BudgetService.class);
        transactionService = mock(TransactionService.class);

        // A fixed clock keeps tests independent of the date they are run
        dashboardService = new DashboardService(
                userRepository,
                transactionRepository,
                budgetService,
                transactionService,
                Clock.fixed(
                        Instant.parse("2026-11-18T12:00:00Z"),
                        ZoneOffset.UTC));

        User user = new User();
        user.setId(41L);
        user.setFullName("Avery Example");
        user.setEmail("avery@example.com");

        when(userRepository.findByEmail("avery@example.com"))
                .thenReturn(Optional.of(user));

        // Return no grouped data by default; individual tests add data when needed
        when(transactionRepository.aggregateDailyTotals(anyLong(), any(), any()))
                .thenReturn(List.of());
        when(transactionRepository.aggregatePeriodTotals(anyLong(), any(), any()))
                .thenReturn(List.of());
        when(transactionRepository.aggregateMonthlyTotals(anyLong(), any(), any()))
                .thenReturn(List.of());
        when(budgetService.getDashboardBudgetsByPeriod(anyLong(), anyInt(), anyInt()))
                .thenReturn(List.of());
        when(transactionService.getThreeMostRecentTransactions(anyLong()))
                .thenReturn(List.of());
    }

    @Test
    void monthlyTotalsCalculateIncomeExpenseAndNetCashFlowAndFillDailyBuckets() {
        // Set up grouped transaction data for November
        when(transactionRepository.aggregateDailyTotals(
                41L,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(List.of(
                        new Object[] {
                                LocalDate.of(2026, 11, 1),
                                TransactionType.INCOME,
                                new BigDecimal("900.00")
                        },
                        new Object[] {
                                LocalDate.of(2026, 11, 1),
                                TransactionType.EXPENSE,
                                new BigDecimal("120.00")
                        },
                        new Object[] {
                                LocalDate.of(2026, 11, 18),
                                TransactionType.EXPENSE,
                                new BigDecimal("80.00")
                        }));

        when(transactionRepository.aggregatePeriodTotals(
                41L,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(List.of(
                        new Object[] {
                                TransactionType.INCOME,
                                new BigDecimal("900.00")
                        },
                        new Object[] {
                                TransactionType.EXPENSE,
                                new BigDecimal("200.00")
                        }));

        BudgetResponse budget = new BudgetResponse(
                2L,
                3L,
                "Groceries",
                new BigDecimal("150.00"),
                11,
                2026);
        budget.setAmountSpent(new BigDecimal("175.00"));
        budget.setRemainingAmount(new BigDecimal("-25.00"));

        when(budgetService.getDashboardBudgetsByPeriod(41L, 11, 2026))
                .thenReturn(List.of(budget));

        DashboardResponse response = dashboardService.getDashboard(
                "avery@example.com",
                11,
                2026,
                DashboardChartView.MONTHLY,
                null);

        // Check the summary calculations, including overspending against the budget
        assertEquals(new BigDecimal("900.00"), response.summary().incomeTotal());
        assertEquals(new BigDecimal("200.00"), response.summary().expenseTotal());
        assertEquals(new BigDecimal("700.00"), response.summary().netCashFlow());
        assertEquals(
                new BigDecimal("150.00"),
                response.summary().totalBudgetLimits());
        assertEquals(
                new BigDecimal("-25.00"),
                response.summary().budgetRemainingTotal());

        // The chart includes every day and uses zeroes for days without transactions
        assertEquals(30, response.chart().buckets().size());
        assertEquals("2026-11-02", response.chart().buckets().get(1).period());
        assertEquals(
                BigDecimal.ZERO,
                response.chart().buckets().get(1).incomeTotal());

        verify(userRepository).findByEmail("avery@example.com");
        verify(budgetService).getDashboardBudgetsByPeriod(41L, 11, 2026);
    }

    @Test
    void emptyMonthReturnsZeroSummaryAndBuckets() {
        DashboardResponse response = dashboardService.getDashboard(
                "avery@example.com",
                2,
                2025,
                DashboardChartView.MONTHLY,
                null);

        // An empty month should still return all its daily buckets with zero values
        assertEquals(BigDecimal.ZERO, response.summary().incomeTotal());
        assertEquals(BigDecimal.ZERO, response.summary().expenseTotal());
        assertEquals(28, response.chart().buckets().size());
        assertTrue(response.chart().buckets().stream()
                .allMatch(bucket -> bucket.incomeTotal().signum() == 0
                        && bucket.expenseTotal().signum() == 0));
    }

    @Test
    void weeklyChartUsesMondayThroughSundayAndSelectedMonthSummaryIsSeparate() {
        when(transactionRepository.aggregateDailyTotals(
                41L,
                LocalDate.of(2026, 11, 16),
                LocalDate.of(2026, 11, 22)))
                .thenReturn(List.of());

        DashboardResponse response = dashboardService.getDashboard(
                "avery@example.com",
                10,
                2026,
                DashboardChartView.WEEKLY,
                LocalDate.of(2026, 11, 22));

        // Sunday and Monday in the same week must produce the same chart boundaries
        assertEquals(LocalDate.of(2026, 11, 16), response.chart().startDate());
        assertEquals(LocalDate.of(2026, 11, 22), response.chart().endDate());
        assertEquals(7, response.chart().buckets().size());

        // The summary period remains October even though the chart week is in November
        assertEquals(10, response.selectedMonth().month());

        DashboardResponse mondayAnchored = dashboardService.getDashboard(
                "avery@example.com",
                10,
                2026,
                DashboardChartView.WEEKLY,
                LocalDate.of(2026, 11, 16));

        assertEquals(
                response.chart().startDate(),
                mondayAnchored.chart().startDate());
        assertEquals(
                response.chart().endDate(),
                mondayAnchored.chart().endDate());

        verify(transactionRepository, times(2)).aggregateDailyTotals(
                41L,
                LocalDate.of(2026, 11, 16),
                LocalDate.of(2026, 11, 22));
    }

    @Test
    void yearlyChartIncludesAllTwelveMonthsAcrossCalendarYearBoundaries() {
        when(transactionRepository.aggregateMonthlyTotals(
                41L,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31)))
                .thenReturn(List.of(
                        new Object[] {
                                2025,
                                1,
                                TransactionType.INCOME,
                                new BigDecimal("300.00")
                        },
                        new Object[] {
                                2025,
                                12,
                                TransactionType.EXPENSE,
                                new BigDecimal("40.00")
                        }));

        DashboardResponse response = dashboardService.getDashboard(
                "avery@example.com",
                11,
                2025,
                DashboardChartView.YEARLY,
                null);

        // The year view includes all twelve months, including those with no activity
        assertEquals(LocalDate.of(2025, 1, 1), response.chart().startDate());
        assertEquals(LocalDate.of(2025, 12, 31), response.chart().endDate());
        assertEquals(12, response.chart().buckets().size());

        assertEquals("2025-01", response.chart().buckets().get(0).period());
        assertEquals(
                new BigDecimal("300.00"),
                response.chart().buckets().get(0).incomeTotal());
        assertEquals("2025-12", response.chart().buckets().get(11).period());
        assertEquals(
                new BigDecimal("40.00"),
                response.chart().buckets().get(11).expenseTotal());
        assertEquals(2025, response.selectedMonth().year());
    }

    @Test
    void invalidMonthIsRejected() {
        // Month 13 is outside the valid calendar range
        assertThrows(
                IllegalArgumentException.class,
                () -> dashboardService.getDashboard(
                        "avery@example.com",
                        13,
                        2026,
                        DashboardChartView.MONTHLY,
                        null));
    }
}