/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.CategoryRequest;
import com.nvp.ledger.dto.CategoryResponse;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import com.nvp.ledger.exception.DuplicateCategoryException;
import com.nvp.ledger.exception.ResourceNotFoundException;

// business logic for categories, every category is tied to the user who owns it
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository; // categories table
    private final UserRepository userRepository; // used to confirm the owner exists
    private final TransactionRepository transactionRepository; // checks if a category is used by transactions
    private final BudgetRepository budgetRepository; // checks if a category is used by budgets

    // constructor injection, spring supplies all four repositories
    public CategoryService(
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            BudgetRepository budgetRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.budgetRepository = budgetRepository;
    }

    // creates a category for an existing user and returns a DTO instead of the entity
    public CategoryResponse createCategory(Long userId, CategoryRequest request) {

        User categoryOwner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User account not found."));

        validateCategoryRequest(request);

        String categoryName = request.getCategoryName().trim();

        // one user cannot have two categories with the same name (the database enforces this too)
        if (categoryRepository.existsByUser_IdAndCategoryName(userId, categoryName)) {
            throw new DuplicateCategoryException("A category with this name already exists.");
        }

        Category category = new Category();
        category.setUser(categoryOwner);
        category.setCategoryName(categoryName);
        category.setCategoryType(request.getCategoryType());

        Category savedCategory = categoryRepository.save(category);

        return convertToCategoryResponse(savedCategory);
    }

    // all categories for one user
    public List<CategoryResponse> getCategoriesByUser(Long userId) {
        return categoryRepository.findByUser_Id(userId)
                .stream()
                .map(this::convertToCategoryResponse)
                .toList();
    }

    // returns the category only if it belongs to this user, empty otherwise
    public Optional<CategoryResponse> getCategoryByIdAndUser(Long categoryId, Long userId) {
        return categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .map(this::convertToCategoryResponse);
    }

    // updates a category only if it belongs to the requesting user
    public CategoryResponse updateCategory(Long categoryId, Long userId, CategoryRequest request) {

        Category category = categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        validateCategoryRequest(request);

        String categoryName = request.getCategoryName().trim();

        // duplicate check skips this category itself, so it can keep its current name
        if (categoryRepository.existsByUser_IdAndCategoryNameAndIdNot(userId, categoryName, categoryId)) {
           throw new DuplicateCategoryException("A category with this name already exists.");
        }

        boolean typeChanged = category.getCategoryType() != request.getCategoryType();

        // changing the type would leave old transactions pointing at the wrong kind of category
        if (typeChanged && transactionRepository.existsByCategory_IdAndUser_Id(categoryId, userId)) {
            throw new IllegalStateException(
                    "Category type cannot be changed while transactions use this category.");
        }

        // budgets only work on expense categories, so any type change is blocked while one exists
        if (typeChanged && budgetRepository.existsByUser_IdAndCategory_Id(userId, categoryId)) {
            throw new IllegalStateException(
                    "Category type cannot be changed while budgets use this category.");
        }

        category.setCategoryName(categoryName);
        category.setCategoryType(request.getCategoryType());

        Category updatedCategory = categoryRepository.save(category);

        return convertToCategoryResponse(updatedCategory);
    }

    // deletes a category only if it belongs to the requesting user
    public void deleteCategory(Long categoryId, Long userId) {

        Category category = categoryRepository.findByIdAndUser_Id(categoryId, userId)
              .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        // blocked while transactions still use it
        if (transactionRepository.existsByCategory_IdAndUser_Id(categoryId, userId)) {
            throw new IllegalStateException("Category cannot be deleted while transactions use it.");
        }

        // blocked while a budget still uses it
        if (budgetRepository.existsByUser_IdAndCategory_Id(userId, categoryId)) {
            throw new IllegalStateException("Category cannot be deleted while budgets use it.");
        }

        categoryRepository.delete(category);
    }

    // shared input checks for create and update
    private void validateCategoryRequest(CategoryRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Category details are required.");
        }

        if (request.getCategoryName() == null || request.getCategoryName().trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }

        if (request.getCategoryName().trim().length() > 100) {
            throw new IllegalArgumentException("Category name cannot exceed 100 characters.");
        }

        if (request.getCategoryType() == null) {
            throw new IllegalArgumentException("Category type must be selected.");
        }
    }

    // maps the entity to a response DTO, the owning user is left out
    private CategoryResponse convertToCategoryResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getCategoryName(),
                category.getCategoryType());
    }
}
