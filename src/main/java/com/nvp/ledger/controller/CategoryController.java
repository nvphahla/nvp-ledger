/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.CategoryRequest;
import com.nvp.ledger.dto.CategoryResponse;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.CategoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// category endpoints, every request works on the logged in user's own categories only
@RestController
@RequestMapping("/api/categories") // not public in SecurityConfig, so a login is required
public class CategoryController {

    private final CategoryService categoryService; // category business logic
    private final UserRepository userRepository; // used to turn the logged in email into a user id

    // constructor injection, spring supplies both dependencies
    public CategoryController(CategoryService categoryService, UserRepository userRepository) {
       this.categoryService = categoryService;
       this.userRepository = userRepository;
    }

    // POST /api/categories, creates a category for the logged in user
   @PostMapping
   public ResponseEntity<CategoryResponse> createCategory(
           @Valid @RequestBody CategoryRequest request,
           Authentication authentication) { // spring fills this with the current session's login

        Long userId = getAuthenticatedUserId(authentication);

        CategoryResponse response = categoryService.createCategory(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response); // 201
    }

    @GetMapping // GET /api/categories, all categories for the logged in user
    public ResponseEntity<List<CategoryResponse>> getCategories(Authentication authentication) {

       Long userId = getAuthenticatedUserId(authentication);

       return ResponseEntity.ok(categoryService.getCategoriesByUser(userId));
    }

   // GET /api/categories/{id}, 404 when it does not exist or belongs to someone else
   @GetMapping("/{categoryId}")
   public ResponseEntity<CategoryResponse> getCategory(
           @PathVariable Long categoryId,
           Authentication authentication) {

       Long userId = getAuthenticatedUserId(authentication);

       return categoryService.getCategoryByIdAndUser(categoryId, userId)
               .map(ResponseEntity::ok)
               .orElseGet(() -> ResponseEntity.notFound().build());
    }

   @PutMapping("/{categoryId}") // PUT /api/categories/{id}, updates a category the user owns
   public ResponseEntity<CategoryResponse> updateCategory(
           @PathVariable Long categoryId,
           @Valid @RequestBody CategoryRequest request,
           Authentication authentication) {

       Long userId = getAuthenticatedUserId(authentication);

       CategoryResponse response = categoryService.updateCategory(categoryId, userId, request);

       return ResponseEntity.ok(response);
   }

    // DELETE /api/categories/{id}, removes a category the user owns
   @DeleteMapping("/{categoryId}")
   public ResponseEntity<Void> deleteCategory(
            @PathVariable Long categoryId,
            Authentication authentication) {

       Long userId = getAuthenticatedUserId(authentication);

       categoryService.deleteCategory(categoryId, userId);

       return ResponseEntity.noContent().build(); // 204, nothing to send back
    }

    // the session only holds the email, so look the user up to get their database id
   private Long getAuthenticatedUserId(Authentication authentication) {

       User account = userRepository.findByEmail(authentication.getName()) // getName() is the email set at login
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user account could not be found."));

       return account.getId();
    }
}
