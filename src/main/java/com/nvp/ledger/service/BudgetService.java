/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.BudgetRequest;
import com.nvp.ledger.dto.BudgetResponse;
import com.nvp.ledger.exception.DuplicateBudgetException;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.Budget;
import com.nvp.ledger.model.BudgetAlertStatus;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.CategoryType;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Handles monthly budgets, spending calculations, and alerts
@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    // constructor injection for all required repositories
    public BudgetService(
            BudgetRepository budgetRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // creates a budget for the given user
    @Transactional
    public BudgetResponse createBudget(Long userId, BudgetRequest request) {

        validateBudgetRequest(request);

        User budgetOwner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        Category category = findOwnedExpenseCategory(request.getCategoryId(), userId);

        // prevents duplicate budgets for the same category and period
        if (budgetRepository.existsByUser_IdAndCategory_IdAndBudgetMonthAndBudgetYear(
                userId, request.getCategoryId(), request.getBudgetMonth(), request.getBudgetYear())) {
            throw new DuplicateBudgetException(
                    "A budget already exists for this category and period.");
        }

        Budget budget = new Budget();
        budget.setUser(budgetOwner);
        budget.setCategory(category);
        applyRequestValues(budget, request);

        Budget savedBudget = budgetRepository.save(budget);

        notificationService.evaluateBudgetAlerts(userId, category.getId(),
                LocalDate.of(request.getBudgetYear(), request.getBudgetMonth(), 1));

        return convertToBudgetResponse(savedBudget, userId);
    }

    // retrieves all budgets belonging to one user
    public List<BudgetResponse> getBudgetsByUser(Long userId) {
        return budgetRepository.findByUser_Id(userId)
                .stream()
                .map(budget -> convertToBudgetResponse(budget, userId))
                .toList();
    }

    // retrieves budgets for one user in a given month and year
    public List<BudgetResponse> getBudgetsByUserAndPeriod(
            Long userId, Integer budgetMonth, Integer budgetYear) {
        return getDashboardBudgetsByPeriod(userId, budgetMonth, budgetYear);
    }

    // Fetch period spending once, then map totals to the user's budgets
    public List<BudgetResponse> getDashboardBudgetsByPeriod(
            Long userId, Integer budgetMonth, Integer budgetYear) {
        validateBudgetPeriod(budgetMonth, budgetYear);
        List<Budget> budgets = budgetRepository.findByUser_IdAndBudgetMonthAndBudgetYear(
                userId, budgetMonth, budgetYear);
        if (budgets.isEmpty()) {
            return List.of();
        }
        LocalDate startDate = LocalDate.of(budgetYear, budgetMonth, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        Map<Long, BigDecimal> spendingByCategory = new HashMap<>();
        for (Object[] row : transactionRepository.aggregateCategorySpending(
                userId, TransactionType.EXPENSE, startDate, endDate)) {
            spendingByCategory.put((Long) row[0], (BigDecimal) row[1]);
        }
        return budgets.stream()
                .map(budget -> convertToBudgetResponse(
                        budget, spendingByCategory.getOrDefault(
                                budget.getCategory().getId(), BigDecimal.ZERO)))
                .toList();
    }

    private void validateBudgetPeriod(Integer budgetMonth, Integer budgetYear) {
        if (budgetMonth == null || budgetMonth < 1 || budgetMonth > 12) {
            throw new IllegalArgumentException("Budget month must be between 1 and 12.");
        }
        if (budgetYear == null || budgetYear < 1 || budgetYear > 9999) {
            throw new IllegalArgumentException("Budget year must be between 1 and 9999.");
        }
    }

    // returns a budget only if it belongs to this user
    public Optional<BudgetResponse> getBudgetByIdAndUser(Long budgetId, Long userId) {
        return budgetRepository.findByIdAndUser_Id(budgetId, userId)
                .map(budget -> convertToBudgetResponse(budget, userId));
    }

    // updates a budget the user owns
    @Transactional
    public BudgetResponse updateBudget(Long budgetId, Long userId, BudgetRequest request) {

        validateBudgetRequest(request);

        Budget budget = budgetRepository.findByIdAndUser_Id(budgetId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found."));

        Category category = findOwnedExpenseCategory(request.getCategoryId(), userId);

        // ignores the current budget when checking for duplicates
        boolean duplicateExists =
                budgetRepository.existsByUser_IdAndCategory_IdAndBudgetMonthAndBudgetYear(
                        userId, request.getCategoryId(),
                        request.getBudgetMonth(), request.getBudgetYear())
                && !(budget.getCategory().getId().equals(request.getCategoryId())
                        && budget.getBudgetMonth().equals(request.getBudgetMonth())
                        && budget.getBudgetYear().equals(request.getBudgetYear()));

        if (duplicateExists) {
            throw new DuplicateBudgetException(
                    "A budget already exists for this category and period.");
        }

        boolean alertContextChanged = !budget.getCategory().getId().equals(request.getCategoryId())
                || !budget.getBudgetMonth().equals(request.getBudgetMonth())
                || !budget.getBudgetYear().equals(request.getBudgetYear());
        boolean alertRelevantChanged = alertContextChanged
                || budget.getMonthlyLimit().compareTo(request.getMonthlyLimit()) != 0;
        budget.setCategory(category);
        applyRequestValues(budget, request);
        if (alertContextChanged) budget.setLastAlertStatus(BudgetAlertStatus.NORMAL.name());

        Budget updatedBudget = budgetRepository.save(budget);
        if (alertRelevantChanged) {
            notificationService.evaluateBudgetAlerts(userId, category.getId(),
                    LocalDate.of(request.getBudgetYear(), request.getBudgetMonth(), 1));
        }

        return convertToBudgetResponse(updatedBudget, userId);
    }

    // deletes a budget the user owns
    @Transactional
    public void deleteBudget(Long budgetId, Long userId) {

        Budget budget = budgetRepository.findByIdAndUser_Id(budgetId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found."));

        budgetRepository.delete(budget);
    }

    // calculates spending details and assigns the appropriate alert status
    private BudgetResponse convertToBudgetResponse(Budget budget, Long userId) {

        LocalDate startDate = LocalDate.of(
                budget.getBudgetYear(), budget.getBudgetMonth(), 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        BigDecimal amountSpent = transactionRepository.calculateCategorySpending(
                userId, budget.getCategory().getId(), TransactionType.EXPENSE,
                startDate, endDate);
        return convertToBudgetResponse(budget, amountSpent);
    }

    // Shared calculations keep CRUD and dashboard alert thresholds identical
    private BudgetResponse convertToBudgetResponse(Budget budget, BigDecimal amountSpent) {

        BudgetResponse response = new BudgetResponse(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getCategoryName(),
                budget.getMonthlyLimit(),
                budget.getBudgetMonth(),
                budget.getBudgetYear());

        if (amountSpent == null) {
            amountSpent = BigDecimal.ZERO;
        }

        // calculates the remaining amount and spending percentage
        BigDecimal remainingAmount = budget.getMonthlyLimit().subtract(amountSpent);

        BigDecimal unroundedPercentageUsed = amountSpent
                .multiply(BigDecimal.valueOf(100))
                .divide(budget.getMonthlyLimit(), MathContext.DECIMAL128);
        BigDecimal percentageUsed = unroundedPercentageUsed.setScale(2, RoundingMode.HALF_UP);

        String alertStatus = BudgetAlertStatus.fromAmounts(amountSpent, budget.getMonthlyLimit()).name();

        response.setAmountSpent(amountSpent);
        response.setRemainingAmount(remainingAmount);
        response.setPercentageUsed(percentageUsed);
        response.setAlertStatus(alertStatus);

        return response;
    }

    // shared input checks for create and update
    private void validateBudgetRequest(BudgetRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Budget details are required.");
        }

        BigDecimal monthlyLimit = request.getMonthlyLimit();

        if (monthlyLimit == null || monthlyLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Monthly budget limit must be greater than zero.");
        }

        // matches DECIMAL(12,2) database precision
        if (monthlyLimit.precision() - monthlyLimit.scale() > 10
                || monthlyLimit.scale() > 2) {
            throw new IllegalArgumentException(
                    "Budget limit cannot exceed 10 whole digits or 2 decimal places.");
        }

        Integer budgetMonth = request.getBudgetMonth();

        if (budgetMonth == null || budgetMonth < 1 || budgetMonth > 12) {
            throw new IllegalArgumentException(
                    "Budget month must be between 1 and 12.");
        }

        Integer budgetYear = request.getBudgetYear();

        if (budgetYear == null || budgetYear < 1 || budgetYear > 9999) {
            throw new IllegalArgumentException(
                    "Budget year must be between 1 and 9999.");
        }

        Long categoryId = request.getCategoryId();

        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException("A valid category must be selected.");
        }
    }

    // finds a category only if it belongs to the user and is an expense category
    private Category findOwnedExpenseCategory(Long categoryId, Long userId) {

        Category category = categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found or does not belong to this user."));

        if (category.getCategoryType() != CategoryType.EXPENSE) {
            throw new IllegalArgumentException(
                    "Budgets can only be created for expense categories.");
        }

        return category;
    }

    // copies request values onto the budget entity
    private void applyRequestValues(Budget budget, BudgetRequest request) {
        budget.setMonthlyLimit(request.getMonthlyLimit());
        budget.setBudgetMonth(request.getBudgetMonth());
        budget.setBudgetYear(request.getBudgetYear());
    }
}
