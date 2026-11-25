/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Consolidated dashboard response with an explicit JSON shape
public record DashboardResponse(
        CurrentUser currentUser,
        SelectedMonth selectedMonth,
        FinancialSummary summary,
        ChartData chart,
        List<BudgetResponse> budgets,
        List<TransactionResponse> recentTransactions) {

    public record CurrentUser(Long id, String fullName, String email) { }

    public record SelectedMonth(Integer month, Integer year) { }

    public record FinancialSummary(
            BigDecimal incomeTotal,
            BigDecimal expenseTotal,
            BigDecimal netCashFlow,
            BigDecimal totalBudgetLimits,
            BigDecimal budgetRemainingTotal) { }

    public record ChartData(
            String view,
            String bucketUnit,
            LocalDate startDate,
            LocalDate endDate,
            List<ChartBucket> buckets) { }

    // Period is an ISO date for daily buckets and yyyy-MM for monthly buckets
    public record ChartBucket(String period, BigDecimal incomeTotal, BigDecimal expenseTotal) { }
}
