/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

// incoming data for creating a transaction, the annotations are checked when the controller uses @Valid
public class TransactionRequest {

    @NotNull(message = "A category must be selected.")
    @Positive(message = "Category ID must be positive.")
    private Long categoryId; // ownership and type match are checked later in TransactionService

    @NotNull(message = "Transaction amount is required.")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero.")
    @Digits(integer = 10, fraction = 2, // matches DECIMAL(12,2) in sql server
            message = "Amount cannot exceed 10 whole digits or 2 decimal places.")
    private BigDecimal amount;

    @NotNull(message = "Transaction date is required.")
    private LocalDate transactionDate; // expects yyyy-MM-dd in the json

    @NotNull(message = "Transaction type must be selected.") // INCOME or EXPENSE
    private TransactionType type;

    @Size(max = 255, message = "Note cannot exceed 255 characters.") // optional, matches the column length
    private String note;

    // getters and setters

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}