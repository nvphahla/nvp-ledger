/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */

import com.nvp.ledger.model.Role;
import java.time.LocalDateTime;

// Safe account fields for the admin user list
public record AdminUserSummaryResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        LocalDateTime createdAt) {
}
