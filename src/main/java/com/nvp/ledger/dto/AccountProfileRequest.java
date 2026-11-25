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
import jakarta.validation.constraints.Size;

// Only the user's display name is editable; identity and role remain server controlled
public record AccountProfileRequest( @NotBlank(message = "Full name is required.")
        @Size(max = 100, message = "Full name cannot exceed 100 characters.")
        String fullName) { }
