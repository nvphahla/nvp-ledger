/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.model;

/**
 *
 * @author Neo
 */
import java.math.BigDecimal;

// Shared unrounded budget threshold calculation for display and event notifications. */
public enum BudgetAlertStatus {
    NORMAL,
    WARNING,
    EXCEEDED;

    public static BudgetAlertStatus fromAmounts(BigDecimal amountSpent, BigDecimal limit) {
        if (amountSpent == null || limit == null || limit.signum() <= 0) {
            return NORMAL;
        }
        BigDecimal scaledSpending = amountSpent.multiply(BigDecimal.valueOf(100));
        if (scaledSpending.compareTo(limit.multiply(BigDecimal.valueOf(100))) >= 0) {
            return EXCEEDED;
        }
        if (scaledSpending.compareTo(limit.multiply(BigDecimal.valueOf(80))) >= 0) {
            return WARNING;
        }
        return NORMAL;
    }

    public static BudgetAlertStatus fromStoredValue(String value) {
        if (value == null) {
            return NORMAL;
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException exception) {
            return NORMAL;
        }
    }
}
