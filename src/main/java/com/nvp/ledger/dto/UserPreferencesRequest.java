/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// stores the user's notification and date display preferences
public record UserPreferencesRequest(
        @NotNull(message = "Budget alert preference is required.") Boolean budgetAlertsEnabled,
        @NotNull(message = "Transaction alert preference is required.") Boolean transactionAlertsEnabled,
        @NotBlank(message = "Date format is required.")
        @Pattern(regexp = "DD MMM YYYY|DD/MM/YYYY|YYYY-MM-DD", message = "Choose a supported date format.")
        String dateFormat) { }
