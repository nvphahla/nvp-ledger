/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */

import com.nvp.ledger.dto.TransactionRequest;
import com.nvp.ledger.dto.TransactionResponse;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.TransactionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;

// transaction endpoints, every request works on the logged in user's own transactions only
@RestController
@RequestMapping("/api/transactions") // not public in SecurityConfig, so a login is required
public class TransactionController {

    private final TransactionService transactionService; // transaction business logic
    private final UserRepository userRepository; // used to turn the logged in email into a user id

    // constructor injection, spring supplies both dependencies
    public TransactionController(TransactionService transactionService, UserRepository userRepository) {
        this.transactionService = transactionService;
        this.userRepository = userRepository;
    }

    // POST /api/transactions, creates a transaction for the logged in user
    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            @Valid @RequestBody TransactionRequest request, // @Valid runs the dto annotations, a failure gives 400
            Authentication authentication) { // spring fills this with the current session's login

       Long userId = getAuthenticatedUserId(authentication);

       TransactionResponse response = transactionService.createTransaction(userId, request);

       return ResponseEntity.status(HttpStatus.CREATED).body(response); // 201
    }

    // GET /api/transactions, all transactions for the logged in user
    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getTransactions(Authentication authentication) {

       Long userId = getAuthenticatedUserId(authentication);

       return ResponseEntity.ok(transactionService.getTransactionsByUser(userId));
    }

    // GET /api/transactions/recent, same list but newest first
    @GetMapping("/recent")
    public ResponseEntity<List<TransactionResponse>> getRecentTransactions(Authentication authentication) {
        
       Long userId = getAuthenticatedUserId(authentication);

       return ResponseEntity.ok(transactionService.getRecentTransactions(userId));
   }
    
    // GET /api/transactions/filter, retrieves transactions matching optional filters
    @GetMapping("/filter")
    public ResponseEntity<List<TransactionResponse>> getFilteredTransactions(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,

            @RequestParam(required = false) Long categoryId,

            @RequestParam(required = false) BigDecimal minAmount,

            @RequestParam(required = false) BigDecimal maxAmount,

            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(transactionService.getFilteredTransactions(
                userId, startDate, endDate, categoryId, minAmount, maxAmount));
    }


   // GET /api/transactions/{id}, 404 when it does not exist or belongs to someone else
   @GetMapping("/{transactionId}")
   public ResponseEntity<TransactionResponse> getTransaction(
          @PathVariable Long transactionId,
           Authentication authentication) {

       Long userId = getAuthenticatedUserId(authentication);

       return transactionService.getTransactionByIdAndUser(transactionId, userId)
               .map(ResponseEntity::ok)
               .orElseGet(() -> ResponseEntity.notFound().build());
     }
   
    // updates an existing transaction belonging to the logged-in user
    @PutMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> updateTransaction(
            @PathVariable Long transactionId,
            @Valid @RequestBody TransactionRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        TransactionResponse response = transactionService.updateTransaction(
                transactionId, userId, request);

        return ResponseEntity.ok(response);
    }

    // deletes a transaction belonging to the logged-in user
    @DeleteMapping("/{transactionId}")
    public ResponseEntity<Void> deleteTransaction(
            @PathVariable Long transactionId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        transactionService.deleteTransaction(transactionId, userId);

        return ResponseEntity.noContent().build();
    }


   // the user id always comes from the session, never from the request, so nobody can act as someone else
   private Long getAuthenticatedUserId(Authentication authentication) {

        User account = userRepository.findByEmail(authentication.getName()) // getName() is the email set at login
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user account could not be found."));

        return account.getId();
     }
}
