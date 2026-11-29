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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.DynamicUpdate;

// A registered account mapped to the Users table
@Entity
@DynamicUpdate
@Table(name = "Users") // exact table name, the naming strategy no longer rewrites it
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // sql server generates the id
    @Column(name = "UserID")
    private Long id;

    @Column(name = "FullName", nullable = false, length = 100)
    private String fullName;

    @Column(name = "Email", nullable = false, unique = true, length = 150) // stored lowercase, see UserService
    private String email;

    @Column(name = "PasswordHash", nullable = false, length = 255) // bcrypt hash, never the plain password
    private String passwordHash;

    @Enumerated(EnumType.STRING) // saved as text (USER or ADMIN) instead of a number
    @Column(name = "Role", nullable = false, length = 20)
    private Role role;

    @Column(name = "CreatedAt", nullable = false, updatable = false) // set once and never changed
    private LocalDateTime createdAt;

    @Column(name = "BudgetAlertsEnabled", nullable = false)
    private boolean budgetAlertsEnabled = true;

    @Column(name = "TransactionAlertsEnabled", nullable = false)
    private boolean transactionAlertsEnabled = true;

    @Column(name = "DateFormat", nullable = false, length = 20)
    private String dateFormat = "DD MMM YYYY";

    public User() { 
    }

    // runs just before the first insert, fills createdAt if it was not set
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    // getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isBudgetAlertsEnabled() {
        return budgetAlertsEnabled;
    }

    public void setBudgetAlertsEnabled(boolean budgetAlertsEnabled) {
        this.budgetAlertsEnabled = budgetAlertsEnabled;
    }

    public boolean isTransactionAlertsEnabled() {
        return transactionAlertsEnabled;
    }

    public void setTransactionAlertsEnabled(boolean transactionAlertsEnabled) {
        this.transactionAlertsEnabled = transactionAlertsEnabled;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }
}
