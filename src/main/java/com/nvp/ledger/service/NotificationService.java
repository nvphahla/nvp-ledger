/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.NotificationInboxResponse;
import com.nvp.ledger.dto.NotificationResponse;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.Budget;
import com.nvp.ledger.model.BudgetAlertStatus;
import com.nvp.ledger.model.Notification;
import com.nvp.ledger.model.NotificationType;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.NotificationRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Creates user-scoped alerts and manages the persisted notification inbox
@Service
public class NotificationService {

 private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            BudgetRepository budgetRepository,
            TransactionRepository transactionRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
    }

    // Loads the newest 50 notifications and the current unread count
    @Transactional(readOnly = true)
    public NotificationInboxResponse getInbox(Long userId) {
        List<NotificationResponse> items = notificationRepository
                .findTop50ByUser_IdOrderByCreatedAtDescIdDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();

        return new NotificationInboxResponse(
                notificationRepository.countByUser_IdAndReadAtIsNull(userId),
                items);
    }

    // Finds the notification within the user's own inbox before marking it read
    @Transactional
    public NotificationResponse markRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository
                .findByIdAndUser_Id(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));

        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
        }

        return toResponse(notificationRepository.save(notification));
    }

    // Marks every unread notification in the user's inbox as read
    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllUnreadAsRead(userId, LocalDateTime.now());
    }

    // Records transaction activity only when the owner has transaction alerts enabled
    @Transactional
    public void recordTransactionEvent(User owner, NotificationType type, Long transactionId) {
        if (owner == null || !owner.isTransactionAlertsEnabled() || !isTransactionEvent(type)) {
            return;
        }

        String action = switch (type) {
            case TRANSACTION_CREATED -> "created";
            case TRANSACTION_UPDATED -> "updated";
            case TRANSACTION_DELETED -> "deleted";
            default -> throw new IllegalArgumentException(
                    "Unsupported transaction notification type.");
        };

        persist(
                owner,
                type,
                "Transaction " + action,
                "A transaction was " + action + " in your ledger.",
                "TRANSACTION",
                transactionId);
    }

    // Recalculates a user's budget state, then records any threshold crossing
    @Transactional
    public void evaluateBudgetAlerts(
            Long userId,
            Long categoryId,
            LocalDate transactionDate) {
        if (userId == null || categoryId == null || transactionDate == null) {
            return;
        }

        // Find the budget for this category and the transaction's calendar month
        Budget budget = budgetRepository.findForAlertProcessing(
                userId,
                categoryId,
                transactionDate.getMonthValue(),
                transactionDate.getYear())
                .orElse(null);

        if (budget == null) {
            return;
        }

        // Recalculate spending from persisted expenses for the budget month
        BigDecimal spent = transactionRepository.calculateCategorySpending(
                userId,
                categoryId,
                TransactionType.EXPENSE,
                transactionDate.withDayOfMonth(1),
                transactionDate.withDayOfMonth(transactionDate.lengthOfMonth()));

        BudgetAlertStatus current =
                BudgetAlertStatus.fromAmounts(spent, budget.getMonthlyLimit());
        BudgetAlertStatus previous =
                BudgetAlertStatus.fromStoredValue(budget.getLastAlertStatus());

        budget.setLastAlertStatus(current.name());

        User owner = budget.getUser();
        if (owner != null && owner.isBudgetAlertsEnabled() && current != previous) {
            if (current == BudgetAlertStatus.WARNING
                    && previous == BudgetAlertStatus.NORMAL) {
                persist(
                        owner,
                        NotificationType.BUDGET_WARNING,
                        "Budget approaching its limit",
                        budget.getCategory().getCategoryName()
                                + " has reached at least 80% of its monthly limit.",
                        "BUDGET",
                        budget.getId());
            } else if (current == BudgetAlertStatus.EXCEEDED
                    && previous != BudgetAlertStatus.EXCEEDED) {
                persist(
                        owner,
                        NotificationType.BUDGET_EXCEEDED,
                        "Budget limit exceeded",
                        budget.getCategory().getCategoryName()
                                + " has reached or exceeded its monthly limit.",
                        "BUDGET",
                        budget.getId());
            }
        }

        budgetRepository.save(budget);
    }

    // Identifies notification types associated with transaction changes
    private boolean isTransactionEvent(NotificationType type) {
        return type == NotificationType.TRANSACTION_CREATED
                || type == NotificationType.TRANSACTION_UPDATED
                || type == NotificationType.TRANSACTION_DELETED;
    }

    // Creates and saves a notification linked to its related record
    private void persist(
            User owner,
            NotificationType type,
            String title,
            String message,
            String relatedType,
            Long relatedId) {
        Notification notification = new Notification();
        notification.setUser(owner);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRelatedEntityType(relatedType);
        notification.setRelatedEntityId(relatedId);

        notificationRepository.save(notification);
    }

    // Maps the stored notification to the API response shape
    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getCreatedAt(),
                notification.getReadAt(),
                notification.getReadAt() != null);
    }
}