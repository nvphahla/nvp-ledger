/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */

import com.nvp.ledger.dto.BudgetResponse;
import com.nvp.ledger.dto.DashboardResponse;
import com.nvp.ledger.dto.TransactionResponse;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Combines authenticated-user data, SQL aggregates, and response mappings
@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetService budgetService;
    private final TransactionService transactionService;
    private final Clock clock;

    @Autowired
    public DashboardService(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            BudgetService budgetService,
            TransactionService transactionService) {
        this(
                userRepository,
                transactionRepository,
                budgetService,
                transactionService,
                Clock.systemDefaultZone());
    }

    // The clock can be supplied directly in tests to make date defaults predictable
    public DashboardService(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            BudgetService budgetService,
            TransactionService transactionService,
            Clock clock) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.budgetService = budgetService;
        this.transactionService = transactionService;
        this.clock = clock;
    }

    // Builds the dashboard response using the authenticated user's account data
    public DashboardResponse getDashboard(
            String authenticatedEmail,
            Integer month,
            Integer year,
            DashboardChartView view,
            LocalDate weekOf) {
        LocalDate today = LocalDate.now(clock);
        int selectedMonth = month == null ? today.getMonthValue() : month;
        int selectedYear = year == null ? today.getYear() : year;

        if (selectedMonth < 1 || selectedMonth > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12.");
        }
        if (selectedYear < 1 || selectedYear > 9999) {
            throw new IllegalArgumentException("Year must be between 1 and 9999.");
        }

        DashboardChartView chartView =
                view == null ? DashboardChartView.MONTHLY : view;

        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        // The summary always uses the selected month, regardless of chart view
        YearMonth selectedPeriod = YearMonth.of(selectedYear, selectedMonth);
        LocalDate monthStart = selectedPeriod.atDay(1);
        LocalDate monthEnd = selectedPeriod.atEndOfMonth();

        Totals summaryTotals = new Totals();
        for (Object[] row : transactionRepository.aggregatePeriodTotals(
                user.getId(), monthStart, monthEnd)) {
            summaryTotals.add((TransactionType) row[0], (BigDecimal) row[1]);
        }

        // Reuse monthly daily totals when the chart also displays that month
        Map<LocalDate, Totals> monthByDate =
                chartView == DashboardChartView.MONTHLY
                        ? dailyTotals(transactionRepository.aggregateDailyTotals(
                                user.getId(), monthStart, monthEnd))
                        : Map.of();

        List<BudgetResponse> budgets =
                budgetService.getDashboardBudgetsByPeriod(
                        user.getId(), selectedMonth, selectedYear);

        BigDecimal limits = budgets.stream()
                .map(BudgetResponse::getMonthlyLimit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = budgets.stream()
                .map(BudgetResponse::getRemainingAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DashboardResponse.FinancialSummary summary =
                new DashboardResponse.FinancialSummary(
                        summaryTotals.income,
                        summaryTotals.expense,
                        summaryTotals.income.subtract(summaryTotals.expense),
                        limits,
                        remaining);

        DashboardResponse.ChartData chart = buildChart(
                user.getId(),
                chartView,
                selectedPeriod,
                weekOf == null ? today : weekOf,
                monthByDate);

        List<TransactionResponse> recent = transactionService
                .getThreeMostRecentTransactions(user.getId());

        return new DashboardResponse(
                new DashboardResponse.CurrentUser(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail()),
                new DashboardResponse.SelectedMonth(selectedMonth, selectedYear),
                summary,
                chart,
                budgets,
                recent);
    }

    // Creates chart buckets for the requested view and fills periods without data with zeros
    private DashboardResponse.ChartData buildChart(
            Long userId,
            DashboardChartView view,
            YearMonth selectedMonth,
            LocalDate weekOf,
            Map<LocalDate, Totals> selectedMonthTotals) {
        LocalDate start;
        LocalDate end;
        String bucketUnit;
        List<DashboardResponse.ChartBucket> buckets = new ArrayList<>();

        if (view == DashboardChartView.YEARLY) {
            start = selectedMonth.atDay(1).withMonth(1);
            end = start.withMonth(12).withDayOfMonth(31);

            Map<String, Totals> totals = new HashMap<>();
            for (Object[] row : transactionRepository.aggregateMonthlyTotals(
                    userId, start, end)) {
                int rowYear = ((Number) row[0]).intValue();
                int rowMonth = ((Number) row[1]).intValue();
                String key = YearMonth.of(rowYear, rowMonth).toString();

                totals.computeIfAbsent(key, ignored -> new Totals())
                        .add((TransactionType) row[2], (BigDecimal) row[3]);
            }

            for (int month = 1; month <= 12; month++) {
                String key = YearMonth.of(selectedMonth.getYear(), month).toString();
                buckets.add(bucket(key, totals.getOrDefault(key, new Totals())));
            }

            bucketUnit = "MONTH";
        } else {
            if (view == DashboardChartView.WEEKLY) {
                start = weekOf.with(
                        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                end = start.plusDays(6);
                bucketUnit = "DAY";
            } else {
                start = selectedMonth.atDay(1);
                end = selectedMonth.atEndOfMonth();
                bucketUnit = "DAY";
            }

            boolean canReuseMonthlyTotals =
                    view == DashboardChartView.MONTHLY
                            && start.equals(selectedMonth.atDay(1))
                            && end.equals(selectedMonth.atEndOfMonth());

            Map<LocalDate, Totals> totals = canReuseMonthlyTotals
                    ? selectedMonthTotals
                    : dailyTotals(transactionRepository.aggregateDailyTotals(
                            userId, start, end));

            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                buckets.add(bucket(
                        date.toString(),
                        totals.getOrDefault(date, new Totals())));
            }
        }

        return new DashboardResponse.ChartData(
                view.name(), bucketUnit, start, end, buckets);
    }

    // Converts grouped daily query results into a date-to-totals lookup
    private Map<LocalDate, Totals> dailyTotals(List<Object[]> rows) {
        Map<LocalDate, Totals> totals = new HashMap<>();

        for (Object[] row : rows) {
            totals.computeIfAbsent((LocalDate) row[0], ignored -> new Totals())
                    .add((TransactionType) row[1], (BigDecimal) row[2]);
        }

        return totals;
    }

    // Maps one period's totals into the chart response format
    private DashboardResponse.ChartBucket bucket(String period, Totals totals) {
        return new DashboardResponse.ChartBucket(
                period, totals.income, totals.expense);
    }

    // Holds income and expense sums for one period
    private static final class Totals {
        private BigDecimal income = BigDecimal.ZERO;
        private BigDecimal expense = BigDecimal.ZERO;

        private Totals add(TransactionType type, BigDecimal amount) {
            if (type == TransactionType.INCOME) {
                income = income.add(amount);
            } else if (type == TransactionType.EXPENSE) {
                expense = expense.add(amount);
            }
            return this;
        }

        private Totals add(Totals other) {
            income = income.add(other.income);
            expense = expense.add(other.expense);
            return this;
        }
    }
}