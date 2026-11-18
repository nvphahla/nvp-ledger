/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.TransactionRequest;
import com.nvp.ledger.dto.TransactionResponse;
import com.nvp.ledger.model.Category;
import com.nvp.ledger.model.CategoryType;
import com.nvp.ledger.model.Transaction;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.CategoryRepository;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

// business logic for transactions, makes sure each one belongs to a real User and one of their own categories
@Service
public class TransactionService {

    private final TransactionRepository transactionRepository; // transactions table
    private final CategoryRepository categoryRepository; // used to check category ownership
    private final UserRepository userRepository; // used to confirm the owner exists

    // constructor injection, spring supplies all three repositories
    public TransactionService(
            TransactionRepository transactionRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // validates the request, checks ownership and saves, returns a DTO instead of the entity
    public TransactionResponse createTransaction(Long userId, TransactionRequest request) {

        // simple input checks first so bad data fails before any database call
        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) { // must be a positive number
            throw new IllegalArgumentException("Transaction amount must be greater than zero.");
        }

        // has to fit the column size, max 10 whole digits and 2 decimal places
        if (amount.precision() - amount.scale() > 10 || amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Transaction amount cannot exceed 10 whole digits or 2 decimal places.");
        }

        LocalDate transactionDate = request.getTransactionDate();
        if (transactionDate == null) {
            throw new IllegalArgumentException("Transaction date is required.");
        }

        TransactionType type = request.getType();
        if (type == null) {
            throw new IllegalArgumentException("Transaction type must be selected.");
        }

        Long categoryId = request.getCategoryId();
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException("A valid category must be selected.");
        }

        // owner has to exist
        User transactionOwner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User account not found."));

        // category must belong to this User, so nobody can post into someone else's category
        Category category = categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Category not found or does not belong to this user."));

        // income needs an income category and expense needs an expense category
        CategoryType expectedCategoryType = CategoryType.valueOf(type.name()); // relies on matching enum names
        if (category.getCategoryType() != expectedCategoryType) {
            throw new IllegalArgumentException("Transaction type must match the category type.");
        }

        Transaction transaction = new Transaction();
        transaction.setUser(transactionOwner);
        transaction.setCategory(category);
        transaction.setAmount(amount);
        transaction.setTransactionDate(transactionDate);
        transaction.setType(type);

        // blank notes are stored as null instead of an empty string
        String note = request.getNote();
        transaction.setNote(note == null || note.isBlank() ? null : note.trim());

        Transaction savedTransaction = transactionRepository.save(transaction);

        return convertToTransactionResponse(savedTransaction);
    }

    // all transactions for one User
    public List<TransactionResponse> getTransactionsByUser(Long userId) {
        return transactionRepository.findByUser_Id(userId)
                .stream()
                .map(this::convertToTransactionResponse)
                .toList();
    }

    // same list but newest first
    public List<TransactionResponse> getRecentTransactions(Long userId) {
        return transactionRepository.findByUser_IdOrderByTransactionDateDesc(userId)
                .stream()
                .map(this::convertToTransactionResponse)
                .toList();
    }

    // returns the transaction only if it belongs to this User, empty otherwise
    public Optional<TransactionResponse> getTransactionByIdAndUser(Long transactionId, Long userId) {
        return transactionRepository.findByIdAndUser_Id(transactionId, userId)
                .map(this::convertToTransactionResponse);
    }

    // maps the entity to a response DTO, only the category id and name are exposed
    private TransactionResponse convertToTransactionResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getCategory().getId(),
                transaction.getCategory().getCategoryName(),
                transaction.getAmount(),
                transaction.getTransactionDate(),
                transaction.getType(),
                transaction.getNote());
    }
}