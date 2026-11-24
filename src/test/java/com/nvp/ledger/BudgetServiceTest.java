/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.BudgetRequest;
import com.nvp.ledger.dto.BudgetResponse;
import com.nvp.ledger.model.Budget;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.BudgetService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// tests the budget maths, alert status and dashboard spending calculations
@ExtendWith(MockitoExtension.class) // switches on @Mock and @InjectMocks, no spring or database needed
class BudgetServiceTest {

    @Mock private BudgetRepository budgetRepository; // fake repositories, no real queries run
    @Mock private CategoryRepository categoryRepository;
    @Mock private TransactionRepository transactionRepository; // supplies the spending figures
    @Mock private UserRepository userRepository;
    @Mock private Budget budget; // mocked entities, only the getters stubbed in setUp return anything
    @Mock private Category category;

    @InjectMocks
    private BudgetService budgetService; // the real service, built with the mocks above

    private final Long userId = 1L;
    private final Long budgetId = 2L;
    private final Long categoryId = 4L;

    private final BigDecimal monthlyLimit = new BigDecimal("3500.00");

    // every test starts with the same budget, groceries for november 2026 with a 3500 limit
    @BeforeEach
    void setUp() {

        // lenient because some validation tests stop before using these shared stubs
        lenient().when(budgetRepository.findByIdAndUser_Id(budgetId, userId))
                .thenReturn(Optional.of(budget));

        lenient().when(budget.getId()).thenReturn(budgetId);
        lenient().when(budget.getCategory()).thenReturn(category);
        lenient().when(budget.getMonthlyLimit()).thenReturn(monthlyLimit);
        lenient().when(budget.getBudgetMonth()).thenReturn(11);
        lenient().when(budget.getBudgetYear()).thenReturn(2026);

        lenient().when(category.getId()).thenReturn(categoryId);
        lenient().when(category.getCategoryName()).thenReturn("Groceries");
    }

    // 2000 of 3500 is about 57 percent, so no alert yet
    @Test
    void shouldReturnNormalWhenSpendingIsBelow80Percent() {

        when(transactionRepository.calculateCategorySpending(
                userId, categoryId, TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("2000.00"));

        BudgetResponse response =
                budgetService.getBudgetByIdAndUser(budgetId, userId).orElseThrow();

        assertEquals(new BigDecimal("2000.00"), response.getAmountSpent());
        assertEquals(new BigDecimal("1500.00"), response.getRemainingAmount());
        assertEquals(new BigDecimal("57.14"), response.getPercentageUsed());
        assertEquals("NORMAL", response.getAlertStatus());
    }

    // exactly 80 percent should already trigger the warning
    @Test
    void shouldReturnWarningWhenSpendingReaches80Percent() {

        when(transactionRepository.calculateCategorySpending(
                userId, categoryId, TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("2800.00"));

        BudgetResponse response =
                budgetService.getBudgetByIdAndUser(budgetId, userId).orElseThrow();

        assertEquals(new BigDecimal("2800.00"), response.getAmountSpent());
        assertEquals(new BigDecimal("700.00"), response.getRemainingAmount());
        assertEquals(new BigDecimal("80.00"), response.getPercentageUsed());
        assertEquals("WARNING", response.getAlertStatus());
    }

    // spending the full 3500 counts as exceeded, with nothing left over
    @Test
    void shouldReturnExceededWhenSpendingReaches100Percent() {

        when(transactionRepository.calculateCategorySpending(
                userId, categoryId, TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("3500.00"));

        BudgetResponse response =
                budgetService.getBudgetByIdAndUser(budgetId, userId).orElseThrow();

        assertEquals(new BigDecimal("3500.00"), response.getAmountSpent());
        assertEquals(new BigDecimal("0.00"), response.getRemainingAmount());
        assertEquals(new BigDecimal("100.00"), response.getPercentageUsed());
        assertEquals("EXCEEDED", response.getAlertStatus());
    }

    // going over the limit gives a negative remaining amount and a percentage above 100
    @Test
    void shouldReturnExceededWhenSpendingGoesOverBudget() {

        when(transactionRepository.calculateCategorySpending(
                userId, categoryId, TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("4000.00"));

        BudgetResponse response =
                budgetService.getBudgetByIdAndUser(budgetId, userId).orElseThrow();

        assertEquals(new BigDecimal("4000.00"), response.getAmountSpent());
        assertEquals(new BigDecimal("-500.00"), response.getRemainingAmount());
        assertEquals(new BigDecimal("114.29"), response.getPercentageUsed());
        assertEquals("EXCEEDED", response.getAlertStatus());
    }

    // the alert uses the unrounded percentage at and around the thresholds
    @Test
    void alertStatusUsesUnroundedPercentageAtAndAroundThresholds() {

        when(budget.getMonthlyLimit()).thenReturn(new BigDecimal("1000.00"));

        when(transactionRepository.calculateCategorySpending(
                userId, categoryId, TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("799.96"))
                .thenReturn(new BigDecimal("800.00"))
                .thenReturn(new BigDecimal("999.96"))
                .thenReturn(new BigDecimal("1000.00"))
                .thenReturn(new BigDecimal("1000.01"));

        BudgetResponse belowWarning = getBudgetResponse(); // 799.96
        assertEquals("NORMAL", belowWarning.getAlertStatus());
        assertEquals(new BigDecimal("80.00"), belowWarning.getPercentageUsed());

        assertEquals("WARNING", getBudgetResponse().getAlertStatus()); // 800.00

        BudgetResponse justBelowLimit = getBudgetResponse(); // 999.96
        assertEquals("WARNING", justBelowLimit.getAlertStatus());
        assertEquals(new BigDecimal("100.00"), justBelowLimit.getPercentageUsed());

        assertEquals("EXCEEDED", getBudgetResponse().getAlertStatus()); // 1000.00
        assertEquals("EXCEEDED", getBudgetResponse().getAlertStatus()); // 1000.01
    }

    // the dashboard uses one grouped query instead of one query per budget
    @Test
    void dashboardBudgetMappingUsesGroupedSpendingAndPreservesNegativeRemaining() {

        when(budgetRepository.findByUser_IdAndBudgetMonthAndBudgetYear(userId, 11, 2026))
                .thenReturn(List.of(budget));

        when(transactionRepository.aggregateCategorySpending(
                userId, TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(List.<Object[]>of(
                        new Object[]{categoryId, new BigDecimal("4000.00")}));

        BudgetResponse response =
                budgetService.getDashboardBudgetsByPeriod(userId, 11, 2026).get(0);

        assertEquals(new BigDecimal("-500.00"), response.getRemainingAmount());
        assertEquals(new BigDecimal("114.29"), response.getPercentageUsed());
        assertEquals("EXCEEDED", response.getAlertStatus());

        verify(transactionRepository, never()).calculateCategorySpending(
                anyLong(), anyLong(), any(), any(), any());
    }

    // a bad month or year is rejected before the repository is touched
    @Test
    void rejectsInvalidBudgetPeriodBeforeQueryingRepository() {

        assertThrows(IllegalArgumentException.class,
                () -> budgetService.getDashboardBudgetsByPeriod(userId, 13, 2026));
        assertThrows(IllegalArgumentException.class,
                () -> budgetService.getDashboardBudgetsByPeriod(userId, 11, 0));

        verify(budgetRepository, never())
                .findByUser_IdAndBudgetMonthAndBudgetYear(anyLong(), any(), any());
    }

    // year 10000 is over the supported range, and the user lookup never happens
    @Test
    void rejectsBudgetYearsOutsideSupportedCalendarRange() {

        BudgetRequest request = new BudgetRequest();
        request.setCategoryId(categoryId);
        request.setMonthlyLimit(new BigDecimal("100.00"));
        request.setBudgetMonth(1);
        request.setBudgetYear(10000);

        assertThrows(IllegalArgumentException.class,
                () -> budgetService.createBudget(userId, request));

        verify(userRepository, never()).findById(anyLong());
    }

    // reads the same budget again, used by the threshold test that checks several amounts in a row
    private BudgetResponse getBudgetResponse() {
        return budgetService.getBudgetByIdAndUser(budgetId, userId).orElseThrow();
    }
}