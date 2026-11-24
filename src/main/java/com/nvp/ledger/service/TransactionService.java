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

// transaction rules, checks the input and makes sure a user only touches their own data
@Service
public class TransactionService {

   private final TransactionRepository transactionRepository; // transactions table
     private final CategoryRepository categoryRepository; // used to check the category is theirs
   private final UserRepository userRepository; // used to confirm the owner exists

    // spring hands in all three repositories
    public TransactionService(
            TransactionRepository transactionRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // saves a new transaction for the user and returns a DTO, not the entity
    public TransactionResponse createTransaction(Long userId, TransactionRequest request) {

        validateTransactionRequest(request);

        User transactionOwner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        Category category = findOwnedCategory(request.getCategoryId(), userId); // has to be theirs

        validateCategoryType(category, request.getType()); // income goes with income, expense with expense

        Transaction transaction = new Transaction();
        transaction.setUser(transactionOwner);
        transaction.setCategory(category);
        applyRequestValues(transaction, request);

        Transaction savedTransaction = transactionRepository.save(transaction);

        return convertToTransactionResponse(savedTransaction);
    }

    // every transaction the user has
    public List<TransactionResponse> getTransactionsByUser(Long userId) {
        return transactionRepository.findByUser_Id(userId)
                .stream()
                .map(this::convertToTransactionResponse)
                .toList();
    }

    // same list, newest first
    public List<TransactionResponse> getRecentTransactions(Long userId) {
        return transactionRepository.findByUser_IdOrderByTransactionDateDesc(userId)
                .stream()
                .map(this::convertToTransactionResponse)
                .toList();
    }

    // Dashboard-specific recent rows; the repository applies deterministic ordering and limit.
    public List<TransactionResponse> getThreeMostRecentTransactions(Long userId) {
        return transactionRepository.findTop3ByUser_IdOrderByTransactionDateDescIdDesc(userId)
                .stream()
                .map(this::convertToTransactionResponse)
                .toList();
    }

    // search by date, category and amount, any filter can be left null
    public List<TransactionResponse> getFilteredTransactions(
            Long userId,
            LocalDate startDate,
            LocalDate endDate,
            Long categoryId,
            BigDecimal minAmount,
            BigDecimal maxAmount) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }

        if (categoryId != null && categoryId <= 0) {
            throw new IllegalArgumentException("Category ID must be greater than zero.");
        }

        if (minAmount != null && minAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Minimum amount cannot be negative.");
        }

        if (maxAmount != null && maxAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Maximum amount cannot be negative.");
        }

        if (minAmount != null && maxAmount != null && minAmount.compareTo(maxAmount) > 0) {
            throw new IllegalArgumentException("Minimum amount cannot exceed maximum amount.");
        }

        return transactionRepository.findFilteredTransactions(
                        userId, startDate, endDate, categoryId, minAmount, maxAmount)
                .stream()
                .map(this::convertToTransactionResponse)
                .toList();
    }

    // returns the transaction only if the user owns it, empty otherwise
    public Optional<TransactionResponse> getTransactionByIdAndUser(Long transactionId, Long userId) {
        return transactionRepository.findByIdAndUser_Id(transactionId, userId)
                .map(this::convertToTransactionResponse);
    }

    // updates a transaction the user owns, someone else's just comes back as not found
    public TransactionResponse updateTransaction(
            Long transactionId,
            Long userId,
            TransactionRequest request) {

        validateTransactionRequest(request);

        Transaction transaction = transactionRepository.findByIdAndUser_Id(transactionId, userId) // id and owner together
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));

        Category category = findOwnedCategory(request.getCategoryId(), userId); // the new category has to be theirs too

        validateCategoryType(category, request.getType()); // and still match the type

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

    // input checks shared by create and update
    private void validateTransactionRequest(TransactionRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Transaction details are required.");
        }

        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) { // has to be positive
            throw new IllegalArgumentException("Transaction amount must be greater than zero.");
        }

        // has to fit DECIMAL(12,2), so 10 whole digits and 2 decimals at most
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

        if (request.getNote() != null && request.getNote().length() > 255) { // same as the column length
            throw new IllegalArgumentException("Note cannot exceed 255 characters.");
        }
    }

    // only finds the category if it belongs to the user, so nobody can post into someone else's
    private Category findOwnedCategory(Long categoryId, Long userId) {
        return categoryRepository.findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found or does not belong to this user."));
    }

    // category type and transaction type have to agree
    private void validateCategoryType(Category category, TransactionType type) {
        CategoryType expectedCategoryType = CategoryType.valueOf(type.name()); // only works while the enum names match

        if (category.getCategoryType() != expectedCategoryType) {
            throw new IllegalArgumentException("Transaction type must match the category type.");
        }
    }

    // copies the request onto the entity, create and update both use it
    private void applyRequestValues(Transaction transaction, TransactionRequest request) {
        transaction.setAmount(request.getAmount());
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setType(request.getType());

        // a blank note is saved as null instead of an empty string
        String note = request.getNote();
        transaction.setNote(note == null || note.isBlank() ? null : note.trim());
    }

    // entity to response DTO, only the category id and name go out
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
