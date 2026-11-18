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
import com.nvp.ledger.model.Budget;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.CategoryType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

// business logic for monthly budgets, each one belongs to a User and an expense category
@Service
public class BudgetService {

    private final BudgetRepository budgetRepository; // budgets table
    private final CategoryRepository categoryRepository; // used to check category ownership
    private final UserRepository userRepository; // used to confirm the owner exists

    // constructor injection, spring supplies all three repositories
    public BudgetService(
            BudgetRepository budgetRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // validates the request, checks ownership and saves, returns a DTO instead of the entity
    public BudgetResponse createBudget(Long userId, BudgetRequest request) {

        // simple input checks first so bad data fails before any database call
        BigDecimal monthlyLimit = request.getMonthlyLimit();
        if (monthlyLimit == null || monthlyLimit.compareTo(BigDecimal.ZERO) <= 0) { // must be a positive number
            throw new IllegalArgumentException("Monthly budget limit must be greater than zero.");
        }

        // has to fit the column size, max 10 whole digits and 2 decimal places
        if (monthlyLimit.precision() - monthlyLimit.scale() > 10 || monthlyLimit.scale() > 2) {
            throw new IllegalArgumentException(
                    "Budget limit cannot exceed 10 whole digits or 2 decimal places.");
        }

        Integer budgetMonth = request.getBudgetMonth();
        if (budgetMonth == null || budgetMonth < 1 || budgetMonth > 12) {
            throw new IllegalArgumentException("Budget month must be between 1 and 12.");
        }

        Integer budgetYear = request.getBudgetYear();
        if (budgetYear == null || budgetYear < 1) {
            throw new IllegalArgumentException("Budget year must be a valid positive year.");
        }

        Long categoryId = request.getCategoryId();
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException("A valid category must be selected.");
        }

        // owner has to exist
        User budgetOwner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User account not found."));

        // category must belong to this User, so nobody can budget against someone else's category
        Category category = categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Category not found or does not belong to this user."));

        // business rule from the ERD, budgets only apply to expense categories
        if (category.getCategoryType() != CategoryType.EXPENSE) {
            throw new IllegalArgumentException("Budgets can only be created for expense categories.");
        }

        // one budget per category per month
        boolean budgetExists = budgetRepository
                .existsByUser_IdAndCategory_IdAndBudgetMonthAndBudgetYear(
                        userId, categoryId, budgetMonth, budgetYear);
        if (budgetExists) {
            throw new IllegalArgumentException("A budget already exists for this category and period.");
        }

        Budget budget = new Budget();
        budget.setUser(budgetOwner);
        budget.setCategory(category);
        budget.setMonthlyLimit(monthlyLimit);
        budget.setBudgetMonth(budgetMonth);
        budget.setBudgetYear(budgetYear);

        Budget savedBudget = budgetRepository.save(budget);

        return convertToBudgetResponse(savedBudget);
    }

    // all budgets for one User
    public List<BudgetResponse> getBudgetsByUser(Long userId) {
        return budgetRepository.findByUser_Id(userId)
                .stream()
                .map(this::convertToBudgetResponse)
                .toList();
    }

    // budgets for one User in a given month and year
    public List<BudgetResponse> getBudgetsByUserAndPeriod(
            Long userId,
            Integer budgetMonth,
            Integer budgetYear) {
        return budgetRepository.findByUser_IdAndBudgetMonthAndBudgetYear(userId, budgetMonth, budgetYear)
                .stream()
                .map(this::convertToBudgetResponse)
                .toList();
    }

    // returns the budget only if it belongs to this User, empty otherwise
    public Optional<BudgetResponse> getBudgetByIdAndUser(Long budgetId, Long userId) {
        return budgetRepository.findByIdAndUser_Id(budgetId, userId)
                .map(this::convertToBudgetResponse);
    }

    // maps the entity to a response DTO, only the category id and name are exposed
    private BudgetResponse convertToBudgetResponse(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getCategoryName(),
                budget.getMonthlyLimit(),
                budget.getBudgetMonth(),
                budget.getBudgetYear());
    }
}