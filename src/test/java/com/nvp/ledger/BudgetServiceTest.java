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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

// tests the budget spending maths and the alert status (normal, warning, exceeded)
@ExtendWith(MockitoExtension.class) // turns on @Mock and @InjectMocks, no spring or database involved
class BudgetServiceTest {

    @Mock private BudgetRepository budgetRepository; // fake repositories, so no real queries run
    @Mock private CategoryRepository categoryRepository;
    @Mock private TransactionRepository transactionRepository; // this one supplies the spending figure
    @Mock private UserRepository userRepository;
    @Mock private Budget budget; // mocked entities, only the getters we stub in setUp return anything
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

        when(budgetRepository.findByIdAndUser_Id(budgetId, userId))
                .thenReturn(Optional.of(budget));

        when(budget.getId()).thenReturn(budgetId);
        when(budget.getCategory()).thenReturn(category);
        when(budget.getMonthlyLimit()).thenReturn(monthlyLimit);
        when(budget.getBudgetMonth()).thenReturn(11);
        when(budget.getBudgetYear()).thenReturn(2026);

        when(category.getId()).thenReturn(categoryId);
        when(category.getCategoryName()).thenReturn("Groceries");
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
}