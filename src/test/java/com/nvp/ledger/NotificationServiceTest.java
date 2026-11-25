/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.Budget;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.Notification;
import com.nvp.ledger.model.NotificationType;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.NotificationRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.NotificationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private NotificationService notificationService;

    private User owner;
    private Budget budget;

    @BeforeEach
    void setUp() {
        // Give each test a user and a budget to work with
        owner = new User();
        owner.setId(3L);

        Category category = new Category();
        category.setId(8L);
        category.setCategoryName("Food");

        budget = new Budget();
        budget.setId(9L);
        budget.setUser(owner);
        budget.setCategory(category);
        budget.setMonthlyLimit(new BigDecimal("1000.00"));
        budget.setBudgetMonth(11);
        budget.setBudgetYear(2026);

        // Most tests use this budget; tests can override it when needed
        lenient()
                .when(budgetRepository.findForAlertProcessing(3L, 8L, 11, 2026))
                .thenReturn(Optional.of(budget));
    }

    @Test
    void crossingEightyPercentCreatesOneWarningAndRefreshDoesNotDuplicateIt() {
        when(transactionRepository.calculateCategorySpending(
                3L,
                8L,
                TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("800.00"));

        notificationService.evaluateBudgetAlerts(
                3L, 8L, LocalDate.of(2026, 11, 18));

        // Reaching 80% changes the stored status and creates a warning
        assertEquals("WARNING", budget.getLastAlertStatus());

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(
                NotificationType.BUDGET_WARNING,
                captor.getValue().getType());

        // Checking the same budget again should not create another warning
        notificationService.evaluateBudgetAlerts(
                3L, 8L, LocalDate.of(2026, 11, 18));

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void crossingBudgetLimitCreatesExceededNotification() {
        when(transactionRepository.calculateCategorySpending(
                3L,
                8L,
                TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("1000.01"));

        notificationService.evaluateBudgetAlerts(
                3L, 8L, LocalDate.of(2026, 11, 18));

        // Spending above the limit marks the budget as exceeded
        assertEquals("EXCEEDED", budget.getLastAlertStatus());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void disabledBudgetPreferenceSuppressesNotificationButUpdatesThresholdState() {
        owner.setBudgetAlertsEnabled(false);

        when(transactionRepository.calculateCategorySpending(
                3L,
                8L,
                TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)))
                .thenReturn(new BigDecimal("800.00"));

        notificationService.evaluateBudgetAlerts(
                3L, 8L, LocalDate.of(2026, 11, 18));

        // The budget status still updates, but the user's preference prevents an alert
        assertEquals("WARNING", budget.getLastAlertStatus());
        verify(notificationRepository, never()).save(any(Notification.class));
        verify(budgetRepository).save(budget);
    }

    @Test
    void markingAnotherUsersNotificationAsReadReturnsNotFound() {
        when(notificationRepository.findByIdAndUser_Id(44L, 3L))
                .thenReturn(Optional.empty());

        // A notification outside this user's inbox is treated as not found
        assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.markRead(44L, 3L));

        verifyNoInteractions(userRepository);
    }
}