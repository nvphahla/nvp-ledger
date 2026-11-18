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
import java.math.BigDecimal;
import java.time.LocalDate;

// outgoing transaction data, a safe copy for the client that leaves out the owning user
public class TransactionResponse {

    private Long id;
    private Long categoryId;
    private String categoryName; // included so the client does not need a second lookup
    private BigDecimal amount;
    private LocalDate transactionDate;
    private TransactionType type; // INCOME or EXPENSE, sent to the client as text
    private String note; // null when the user left it blank

    public TransactionResponse() { // keeps the class easy to create and serialise
    }

    // builds a response from the values TransactionService reads off the entity
    public TransactionResponse(
            Long id,
            Long categoryId,
            String categoryName,
            BigDecimal amount,
            LocalDate transactionDate,
            TransactionType type,
            String note) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.amount = amount;
        this.transactionDate = transactionDate;
        this.type = type;
        this.note = note;
    }

    // getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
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