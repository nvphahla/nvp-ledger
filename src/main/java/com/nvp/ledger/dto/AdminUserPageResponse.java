/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */

import java.util.List;

// A page of safe account summaries plus the totals shown above the directory
public record AdminUserPageResponse(
        List<AdminUserSummaryResponse> accounts,
        int page,
        int size,
        long totalElements,
        int totalPages,
        long totalAccounts,
        long adminAccounts,
        long userAccounts) {
}
