/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */
import java.math.BigDecimal;

// outgoing budget data, a safe copy for the client that leaves out the user entity
public class BudgetResponse {

    private Long id;
    private Long categoryId;
    private String categoryName; // included so the client does not need a second lookup
    private BigDecimal monthlyLimit;
    private Integer budgetMonth; // 1 to 12
    private Integer budgetYear;

    public BudgetResponse() { // keeps the class easy to create and serialise
    }

    // builds a response from the values BudgetService reads off the entity
    public BudgetResponse(
            Long id,
            Long categoryId,
            String categoryName,
            BigDecimal monthlyLimit,
            Integer budgetMonth,
            Integer budgetYear) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.monthlyLimit = monthlyLimit;
        this.budgetMonth = budgetMonth;
        this.budgetYear = budgetYear;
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
}