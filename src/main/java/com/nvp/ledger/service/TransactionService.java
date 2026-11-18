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
import com.nvp.ledger.exception.ResourceNotFoundException;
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

// business logic for transactions, validates input and makes sure a user only touches their own data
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

    // creates a transaction for the given user and returns a DTO instead of the entity
    public TransactionResponse createTransaction(Long userId, TransactionRequest request) {

        validateTransactionRequest(request);

        User transactionOwner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        Category category = findOwnedCategory(request.getCategoryId(), userId); // must belong to this user

        validateCategoryType(category, request.getType()); // income needs an income category, expense needs expense

        Transaction transaction = new Transaction();
        transaction.setUser(transactionOwner);
        transaction.setCategory(category);
        applyRequestValues(transaction, request);

        Transaction savedTransaction = transactionRepository.save(transaction);

        return convertToTransactionResponse(savedTransaction);
    }

    // all transactions for one user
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

    // returns the transaction only if it belongs to this user, empty otherwise
    public Optional<TransactionResponse> getTransactionByIdAndUser(Long transactionId, Long userId) {
        return transactionRepository.findByIdAndUser_Id(transactionId, userId)
                .map(this::convertToTransactionResponse);
    }

    // updates a transaction the user owns, anyone else's gives not found
    public TransactionResponse updateTransaction(
            Long transactionId,
            Long userId,
            TransactionRequest request) {

        validateTransactionRequest(request);

        Transaction transaction = transactionRepository.findByIdAndUser_Id(transactionId, userId) // id and owner together
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));

        Category category = findOwnedCategory(request.getCategoryId(), userId); // new category must be theirs too

        validateCategoryType(category, request.getType()); // and match the updated type

        transaction.setCategory(category);
        applyRequestValues(transaction, request);

        Transaction updatedTransaction = transactionRepository.save(transaction);

        return convertToTransactionResponse(updatedTransaction);
    }

    // deletes a transaction the user owns
    public void deleteTransaction(Long transactionId, Long userId) {

        Transaction transaction = transactionRepository.findByIdAndUser_Id(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));

        transactionRepository.delete(transaction);
    }

    // shared input checks for create and update
    private void validateTransactionRequest(TransactionRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Transaction details are required.");
        }

        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) { // must be a positive number
            throw new IllegalArgumentException("Transaction amount must be greater than zero.");
        }

        // has to fit DECIMAL(12,2), max 10 whole digits and 2 decimal places
        if (amount.precision() - amount.scale() > 10 || amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Transaction amount cannot exceed 10 whole digits or 2 decimal places.");
        }

        LocalDate transactionDate = request.getTransactionDate();
        if (transactionDate == null) {
            throw new IllegalArgumentException("Transaction date is required.");
        }

        if (request.getType() == null) {
            throw new IllegalArgumentException("Transaction type must be selected.");
        }

        Long categoryId = request.getCategoryId();
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException("A valid category must be selected.");
        }

        if (request.getNote() != null && request.getNote().length() > 255) { // matches the column length
            throw new IllegalArgumentException("Note cannot exceed 255 characters.");
        }
    }

    // finds a category only if it belongs to the user, so nobody can post into someone else's category
    private Category findOwnedCategory(Long categoryId, Long userId) {
        return categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found or does not belong to this user."));
    }

    // category and transaction must be the same type
    private void validateCategoryType(Category category, TransactionType type) {
        CategoryType expectedCategoryType = CategoryType.valueOf(type.name()); // relies on matching enum names

        if (category.getCategoryType() != expectedCategoryType) {
            throw new IllegalArgumentException("Transaction type must match the category type.");
        }
    }

    // copies the request values onto the entity, used by both create and update
    private void applyRequestValues(Transaction transaction, TransactionRequest request) {
        transaction.setAmount(request.getAmount());
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setType(request.getType());

        // blank notes are stored as null instead of an empty string
        String note = request.getNote();
        transaction.setNote(note == null || note.isBlank() ? null : note.trim());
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