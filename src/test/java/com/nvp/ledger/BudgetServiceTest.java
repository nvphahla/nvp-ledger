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
import com.nvp.ledger.service.NotificationService;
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

// Tests budget calculations, alert status, and dashboard spending
@ExtendWith(MockitoExtension.class) // Enables Mockito without starting Spring or a database
class BudgetServiceTest {

    @Mock
    private BudgetRepository budgetRepository; // mocks avoid running repository queries

    @Mock private CategoryRepository categoryRepository;

    @Mock
    private TransactionRepository transactionRepository; // supplies spending totals

    @Mock private UserRepository userRepository;

    @Mock private NotificationService notificationService;

    @Mock
    private Budget budget; // getters are stubbed in setUp

    @Mock private Category category;

    @InjectMocks
    private BudgetService budgetService; // service under test, built with the mocks above

    private final Long userId = 1L;
    private final Long budgetId = 2L;
    private final Long categoryId = 4L;

    private final BigDecimal monthlyLimit = new BigDecimal("3500.00");

    // Each test starts with the same November 2026 groceries budget
    @BeforeEach
    void setUp() {

        // Validation tests can stop before using these shared stubs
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

    // Spending below 80 percent has no alert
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

    // Spending at 80 percent triggers a warning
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

    // Spending at the full limit is exceeded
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

    // Overspending leaves a negative remainder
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

    // Threshold checks use the unrounded percentage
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

    // Dashboard budgets use one grouped spending query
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

    // Invalid periods are rejected before querying the repository
    @Test
    void rejectsInvalidBudgetPeriodBeforeQueryingRepository() {

        assertThrows(IllegalArgumentException.class,
                () -> budgetService.getDashboardBudgetsByPeriod(userId, 13, 2026));
        assertThrows(IllegalArgumentException.class,
                () -> budgetService.getDashboardBudgetsByPeriod(userId, 11, 0));

        verify(budgetRepository, never())
                .findByUser_IdAndBudgetMonthAndBudgetYear(anyLong(), any(), any());
    }

    // An out-of-range year is rejected before looking up the user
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

    // Read the shared budget response for the threshold cases
    private BudgetResponse getBudgetResponse() {
        return budgetService.getBudgetByIdAndUser(budgetId, userId).orElseThrow();
    }
}
