/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;
/**
 *
 * @author Neo
 */
// returns the user's saved notification and display preferences
public record UserPreferencesResponse(
        boolean budgetAlertsEnabled,
        boolean transactionAlertsEnabled,
        String dateFormat,
        String currencyCode) { }