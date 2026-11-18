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
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

// business logic for categories, every category is tied to the User who owns it
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository; // categories table
    private final UserRepository userRepository; // used to confirm that the owner exists

    // constructor injection, spring supplies both repositories
    public CategoryService(CategoryRepository categoryRepository, UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // creates a category for an existing User and returns a DTO instead of the entity
    public CategoryResponse createCategory(Long userId, CategoryRequest request) {

        User categoryOwner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User account not found."));

        // blank names are rejected
        if (request.getCategoryName() == null || request.getCategoryName().trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }

        if (request.getCategoryType() == null) { // income or expense has to be picked
            throw new IllegalArgumentException("Category type must be selected.");
        }

        Category category = new Category();
        category.setUser(categoryOwner);
        category.setCategoryName(request.getCategoryName().trim());
        category.setCategoryType(request.getCategoryType());

        Category savedCategory = categoryRepository.save(category);

        return convertToCategoryResponse(savedCategory);
    }

    // all categories for one User
    public List<CategoryResponse> getCategoriesByUser(Long userId) {
        return categoryRepository.findByUser_Id(userId)
                .stream()
                .map(this::convertToCategoryResponse)
                .toList();
    }

    // returns the category only if it belongs to this User, empty otherwise
    public Optional<CategoryResponse> getCategoryByIdAndUser(Long categoryId, Long userId) {
        return categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .map(this::convertToCategoryResponse);
    }

    // maps the entity to a response DTO, the owning User is left out
    private CategoryResponse convertToCategoryResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getCategoryName(),
                category.getCategoryType());
    }
}