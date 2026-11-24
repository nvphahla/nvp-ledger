/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.CategoryRequest;
import com.nvp.ledger.dto.CategoryResponse;
import com.nvp.ledger.exception.DuplicateCategoryException;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.CategoryType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.BudgetRepository;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.CategoryService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

// tests category creation, duplicate protection, name length and the ownership rules
@ExtendWith(MockitoExtension.class) // turns on @Mock and @InjectMocks, no spring or database involved
class CategoryServiceTest {

    @Mock private CategoryRepository categoryRepository; // fake repositories, so no real queries run
    @Mock private UserRepository userRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private BudgetRepository budgetRepository;

    @InjectMocks
    private CategoryService categoryService; // the real service, built with the mocks above

    // a valid category gets saved, and the name comes back trimmed
    @Test
    void shouldCreateCategorySuccessfully() {

        Long userId = 1L;

        User user = new User();
        user.setId(userId);

        CategoryRequest request = new CategoryRequest();
        request.setCategoryName("  Groceries  "); // spaces on purpose, the service should trim them
        request.setCategoryType(CategoryType.EXPENSE);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(categoryRepository.existsByUser_IdAndCategoryName(userId, "Groceries"))
                .thenReturn(false); // name is free

        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> {
                    Category category = invocation.getArgument(0);
                    category.setId(4L); // pretends to be the id sql server would generate
                    return category;
                });

        CategoryResponse response = categoryService.createCategory(userId, request);

        assertEquals(4L, response.getId());
        assertEquals("Groceries", response.getCategoryName());
        assertEquals(CategoryType.EXPENSE, response.getCategoryType());
    }

    // a second category with the same name for the same user is rejected
    @Test
    void shouldRejectDuplicateCategory() {

        Long userId = 1L;

        User user = new User();
        user.setId(userId);

        CategoryRequest request = new CategoryRequest();
        request.setCategoryName("Groceries");
        request.setCategoryType(CategoryType.EXPENSE);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(categoryRepository.existsByUser_IdAndCategoryName(userId, "Groceries"))
                .thenReturn(true); // name is already taken

        assertThrows(DuplicateCategoryException.class,
                () -> categoryService.createCategory(userId, request));
    }

    // 101 characters is one over the column limit
    @Test
    void shouldRejectCategoryNameLongerThanColumnLimit() {

        CategoryRequest request = new CategoryRequest();
        request.setCategoryName("x".repeat(101));
        request.setCategoryType(CategoryType.EXPENSE);

        when(userRepository.findById(1L)).thenReturn(Optional.of(new User())); // the user lookup runs first, so it needs a stub

        assertThrows(IllegalArgumentException.class,
                () -> categoryService.createCategory(1L, request));
    }

    // a category that transactions still use can't be deleted
    @Test
    void shouldPreventDeletingCategoryUsedByTransactions() {

        Long categoryId = 4L;
        Long userId = 1L;

        Category category = new Category();
        category.setId(categoryId);
        category.setCategoryName("Groceries");
        category.setCategoryType(CategoryType.EXPENSE);

        when(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .thenReturn(Optional.of(category));

        when(transactionRepository.existsByCategory_IdAndUser_Id(categoryId, userId))
                .thenReturn(true); // at least one transaction uses it

        assertThrows(IllegalStateException.class,
                () -> categoryService.deleteCategory(categoryId, userId));
    }

    // user 2 asking for user 1's category gets not found, so they can't tell it exists
    @Test
    void shouldRejectDeletingAnotherUsersCategory() {

        Long categoryId = 4L;
        Long userId = 2L;

        when(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .thenReturn(Optional.empty()); // the ownership query finds nothing for this user

        assertThrows(ResourceNotFoundException.class,
                () -> categoryService.deleteCategory(categoryId, userId));
    }
}