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
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.CategoryType;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

// business logic for monthly budgets, spending calculations and alerts
@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    // constructor injection for all required repositories
    public BudgetService(
            BudgetRepository budgetRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // creates a budget for the given user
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

        return budgetRepository.findByUser_IdAndBudgetMonthAndBudgetYear(
                userId, budgetMonth, budgetYear)
                .stream()
                .map(budget -> convertToBudgetResponse(budget, userId))
                .toList();
    }

    // returns a budget only if it belongs to this user
    public Optional<BudgetResponse> getBudgetByIdAndUser(Long budgetId, Long userId) {
        return budgetRepository.findByIdAndUser_Id(budgetId, userId)
                .map(budget -> convertToBudgetResponse(budget, userId));
    }

    // updates a budget the user owns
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

        budget.setCategory(category);
        applyRequestValues(budget, request);

        Budget updatedBudget = budgetRepository.save(budget);

        return convertToBudgetResponse(updatedBudget, userId);
    }

    // deletes a budget the user owns
    public void deleteBudget(Long budgetId, Long userId) {

        Budget budget = budgetRepository.findByIdAndUser_Id(budgetId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found."));

        budgetRepository.delete(budget);
    }

    // calculates spending details and assigns the appropriate alert status
    private BudgetResponse convertToBudgetResponse(Budget budget, Long userId) {

        BudgetResponse response = new BudgetResponse(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getCategoryName(),
                budget.getMonthlyLimit(),
                budget.getBudgetMonth(),
                budget.getBudgetYear());

        // determines the first and last day of the budget month
        LocalDate startDate = LocalDate.of(
                budget.getBudgetYear(), budget.getBudgetMonth(), 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        // calculates expenses for this user, category and budget period
        BigDecimal amountSpent = transactionRepository.calculateCategorySpending(
                userId,
                budget.getCategory().getId(),
                TransactionType.EXPENSE,
                startDate,
                endDate);

        // calculates the remaining amount and spending percentage
        BigDecimal remainingAmount = budget.getMonthlyLimit().subtract(amountSpent);

        BigDecimal percentageUsed = amountSpent
                .multiply(BigDecimal.valueOf(100))
                .divide(budget.getMonthlyLimit(), 2, RoundingMode.HALF_UP);

        // assigns an alert based on the percentage of the budget used
        String alertStatus;

        if (percentageUsed.compareTo(BigDecimal.valueOf(100)) >= 0) {
            alertStatus = "EXCEEDED";
        } else if (percentageUsed.compareTo(BigDecimal.valueOf(80)) >= 0) {
            alertStatus = "WARNING";
        } else {
            alertStatus = "NORMAL";
        }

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

        if (budgetYear == null || budgetYear < 1) {
            throw new IllegalArgumentException(
                    "Budget year must be a valid positive year.");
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