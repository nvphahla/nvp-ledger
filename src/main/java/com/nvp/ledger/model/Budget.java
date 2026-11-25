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
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

// A monthly spending limit linked to one user and one expense category
@Entity
@Table(name = "Budgets") // exact table name, the naming strategy no longer rewrites it
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // sql server generates the id
    @Column(name = "BudgetID")
    private Long id;

    @ManyToOne(optional = false) // many budgets, one owner
    @JoinColumn(name = "UserID", nullable = false)
    private User user;

    // the composite foreign key in sql server makes sure this category belongs to the same User
    @ManyToOne(optional = false)
    @JoinColumn(name = "CategoryID", nullable = false)
    private Category category;

    @Column(name = "MonthlyLimit", nullable = false, precision = 12, scale = 2) // 10 whole digits + 2 decimals
    private BigDecimal monthlyLimit;

    @Column(name = "BudgetMonth", nullable = false) // 1 to 12
    private Integer budgetMonth;

    @Column(name = "BudgetYear", nullable = false)
    private Integer budgetYear;

    @Column(name = "LastAlertStatus", nullable = false, length = 20)
    private String lastAlertStatus = "NORMAL";

    public Budget() { // jpa needs a no-args constructor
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

    public BigDecimal getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(BigDecimal monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public Integer getBudgetMonth() {
        return budgetMonth;
    }

    public void setBudgetMonth(Integer budgetMonth) {
        this.budgetMonth = budgetMonth;
    }

    public Integer getBudgetYear() {
        return budgetYear;
    }

    public void setBudgetYear(Integer budgetYear) {
        this.budgetYear = budgetYear;
    }

    public String getLastAlertStatus() {
        return lastAlertStatus;
    }

    public void setLastAlertStatus(String lastAlertStatus) {
        this.lastAlertStatus = lastAlertStatus;
    }
}
