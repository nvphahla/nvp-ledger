/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.model;

/**
 *
 * @author Neo
 */

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

// a single income or expense entry, each one belongs to one User and one category
@Entity
@Table(name = "Transactions") // exact table name, the naming strategy no longer rewrites it
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // sql server generates the id
    @Column(name = "TransactionID")
    private Long id;

    @ManyToOne(optional = false) // many transactions, one owner
    @JoinColumn(name = "UserID", nullable = false)
    private User user;

    // the composite foreign key in sql server makes sure this category belongs to the same User
    @ManyToOne(optional = false)
    @JoinColumn(name = "CategoryID", nullable = false)
    private Category category;

    @Column(name = "Amount", nullable = false, precision = 12, scale = 2) // 10 whole digits + 2 decimals
    private BigDecimal amount;

    @Column(name = "TransactionDate", nullable = false) // the day it happened, not when it was saved
    private LocalDate transactionDate;

    @Enumerated(EnumType.STRING) // saved as text (INCOME or EXPENSE) instead of a number
    @Column(name = "Type", nullable = false, length = 20)
    private TransactionType type;

    @Column(name = "Note", length = 255) // optional, null when blank
    private String note;

    public Transaction() { // jpa needs a no-args constructor
    }

    // getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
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