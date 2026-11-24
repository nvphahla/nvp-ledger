/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

// incoming data for creating a budget, the annotations are checked when the controller uses @Valid
public class BudgetRequest {

    @NotNull(message = "A category must be selected.")
    @Positive(message = "Category ID must be positive.")
    private Long categoryId; // must be an expense category, checked later in BudgetService

    @NotNull(message = "Monthly budget limit is required.")
    @DecimalMin(value = "0.01", message = "Monthly budget limit must be greater than zero.")
    @Digits(integer = 10, fraction = 2, // matches DECIMAL(12,2) in sql server
            message = "Budget limit cannot exceed 10 whole digits or 2 decimal places.")
    private BigDecimal monthlyLimit;

    @NotNull(message = "Budget month is required.")
    @Min(value = 1, message = "Budget month cannot be less than 1.")
    @Max(value = 12, message = "Budget month cannot exceed 12.")
    private Integer budgetMonth;

    @NotNull(message = "Budget year is required.")
    @Positive(message = "Budget year must be positive.")
    @Max(value = 9999, message = "Budget year cannot exceed 9999.")
    private Integer budgetYear;

    // getters and setters

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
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
