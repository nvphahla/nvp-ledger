/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.BudgetRequest;
import com.nvp.ledger.dto.BudgetResponse;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.BudgetService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// budget endpoints, everything here only touches the logged in user's budgets
@RestController
@RequestMapping("/api/budgets") // not public in SecurityConfig so you need to be logged in
public class BudgetController {

    private final BudgetService budgetService; // the budget rules live here
    private final UserRepository userRepository; // turns the logged in email into a user id

    // spring hands in both dependencies
    public BudgetController(BudgetService budgetService, UserRepository userRepository) {
        this.budgetService = budgetService;
        this.userRepository = userRepository;
    }

    // POST /api/budgets, creates a budget for the logged in user
    @PostMapping
    public ResponseEntity<BudgetResponse> createBudget(
            @Valid @RequestBody BudgetRequest request, // @Valid runs the dto checks, bad input gives 400
            Authentication authentication) { // spring fills this from the session

        Long userId = getAuthenticatedUserId(authentication);
        BudgetResponse response = budgetService.createBudget(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response); // 201
    }

    // GET /api/budgets, every budget the user has
    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getAllBudgets(Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(budgetService.getBudgetsByUser(userId));
    }

    // GET /api/budgets/period?month=11&year=2026, budgets for one month
    @GetMapping("/period")
    public ResponseEntity<List<BudgetResponse>> getBudgetsByPeriod(
            @RequestParam Integer month,
            @RequestParam Integer year,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(budgetService.getBudgetsByUserAndPeriod(userId, month, year));
    }

    // GET /api/budgets/{id}, one budget the user owns, 404 if it doesn't exist or isn't theirs
    @GetMapping("/{budgetId}")
    public ResponseEntity<BudgetResponse> getBudgetById(
            @PathVariable Long budgetId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return budgetService.getBudgetByIdAndUser(budgetId, userId) // service gives back an Optional
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // PUT /api/budgets/{id}, updates a budget the user owns
    @PutMapping("/{budgetId}")
    public ResponseEntity<BudgetResponse> updateBudget(
            @PathVariable Long budgetId,
            @Valid @RequestBody BudgetRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(budgetService.updateBudget(budgetId, userId, request));
    }

    // DELETE /api/budgets/{id}, removes a budget the user owns
    @DeleteMapping("/{budgetId}")
    public ResponseEntity<Void> deleteBudget(
            @PathVariable Long budgetId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);
        budgetService.deleteBudget(budgetId, userId);

        return ResponseEntity.noContent().build(); // 204, nothing to send back
    }

    // the session only has the email, so look the user up to get the id
    private Long getAuthenticatedUserId(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName()) // getName() is the email from login
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        return user.getId();
    }
}