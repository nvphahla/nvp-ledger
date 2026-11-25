/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.TransactionRequest;
import com.nvp.ledger.dto.TransactionResponse;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.CategoryType;
import com.nvp.ledger.model.Transaction;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.NotificationService;
import com.nvp.ledger.service.TransactionService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests transaction validation and the dashboard's recent transaction list
@ExtendWith(MockitoExtension.class) // Enables Mockito without starting Spring or a database
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository; // mocks avoid running repository queries

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private TransactionService transactionService; // service under test, built with the mocks above

    // The dashboard uses one limited query with deterministic ordering
    @Test
    void dashboardRecentTransactionsUsesDatabaseLimitedDeterministicQuery() {

        User owner = new User();
        owner.setId(1L);

        Category category = new Category();
        category.setId(5L);
        category.setCategoryName("Daily");

        List<Transaction> newest = new ArrayList<>();
        for (long id : new long[]{9L, 8L, 7L}) { // newest first, same day so the id decides
            Transaction transaction = new Transaction();
            transaction.setId(id);
            transaction.setUser(owner);
            transaction.setCategory(category);
            transaction.setAmount(new BigDecimal("5.00"));
            transaction.setTransactionDate(LocalDate.of(2026, 11, 20));
            transaction.setType(TransactionType.EXPENSE);
            newest.add(transaction);
        }

        when(transactionRepository.findTop3ByUser_IdOrderByTransactionDateDescIdDesc(1L))
                .thenReturn(newest);

        List<TransactionResponse> result = transactionService.getThreeMostRecentTransactions(1L);

        assertEquals(3, result.size());
        assertEquals(List.of(9L, 8L, 7L), result.stream().map(TransactionResponse::getId).toList());
        verify(transactionRepository).findTop3ByUser_IdOrderByTransactionDateDescIdDesc(1L); // limit done by the query itself
    }

    // a normal salary entry goes through and comes back correctly
    @Test
    void shouldCreateValidIncomeTransaction() {

        Long userId = 1L;
        Long categoryId = 3L;

        User user = new User();
        user.setId(userId);

        Category category = new Category();
        category.setId(categoryId);
        category.setCategoryType(CategoryType.INCOME);
        category.setCategoryName("Salary");

        TransactionRequest request = new TransactionRequest();
        request.setCategoryId(categoryId);
        request.setAmount(new BigDecimal("16000.00"));
        request.setTransactionDate(LocalDate.of(2026, 11, 19));
        request.setType(TransactionType.INCOME);
        request.setNote("November salary");

        Transaction savedTransaction = new Transaction(); // what the "database" hands back after saving
        savedTransaction.setId(1L);
        savedTransaction.setUser(user);
        savedTransaction.setCategory(category);
        savedTransaction.setAmount(request.getAmount());
        savedTransaction.setTransactionDate(request.getTransactionDate());
        savedTransaction.setType(request.getType());
        savedTransaction.setNote(request.getNote());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .thenReturn(Optional.of(category));
        when(transactionRepository.save(any(Transaction.class)))
                .thenReturn(savedTransaction);

        TransactionResponse response = transactionService.createTransaction(userId, request);

        assertEquals(1L, response.getId());
        assertEquals(categoryId, response.getCategoryId());
        assertEquals("Salary", response.getCategoryName());
        assertEquals(new BigDecimal("16000.00"), response.getAmount());
        assertEquals(TransactionType.INCOME, response.getType());
    }

    // an amount of zero is rejected before any database call
    @Test
    void shouldRejectTransactionWithZeroAmount() {

        TransactionRequest request = new TransactionRequest();
        request.setCategoryId(3L);
        request.setAmount(BigDecimal.ZERO);
        request.setTransactionDate(LocalDate.of(2026, 11, 19));
        request.setType(TransactionType.INCOME);

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.createTransaction(1L, request));
    }

    // a category that isn't theirs comes back as not found
    @Test
    void shouldRejectCategoryNotOwnedByUser() {

        Long userId = 1L;
        Long categoryId = 3L;

        User user = new User();
        user.setId(userId);

        TransactionRequest request = new TransactionRequest();
        request.setCategoryId(categoryId);
        request.setAmount(new BigDecimal("100.00"));
        request.setTransactionDate(LocalDate.of(2026, 11, 19));
        request.setType(TransactionType.INCOME);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .thenReturn(Optional.empty()); // the ownership query finds nothing for this user

        assertThrows(ResourceNotFoundException.class,
                () -> transactionService.createTransaction(userId, request));
    }

    // an expense can't be posted to an income category
    @Test
    void shouldRejectMismatchedCategoryAndTransactionTypes() {

        Long userId = 1L;
        Long categoryId = 3L;

        User user = new User();
        user.setId(userId);

        Category category = new Category();
        category.setId(categoryId);
        category.setCategoryType(CategoryType.INCOME);

        TransactionRequest request = new TransactionRequest();
        request.setCategoryId(categoryId);
        request.setAmount(new BigDecimal("500.00"));
        request.setTransactionDate(LocalDate.of(2026, 11, 19));
        request.setType(TransactionType.EXPENSE); // doesn't match the income category

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .thenReturn(Optional.of(category));

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.createTransaction(userId, request));
    }
}
