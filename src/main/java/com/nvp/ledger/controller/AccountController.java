/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.AccountProfileRequest;
import com.nvp.ledger.dto.AccountProfileResponse;
import com.nvp.ledger.dto.PasswordChangeRequest;
import com.nvp.ledger.dto.UserPreferencesRequest;
import com.nvp.ledger.dto.UserPreferencesResponse;
import com.nvp.ledger.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Current-account routes never accept a client-supplied user ID
@RestController
@RequestMapping("/api/users/me")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public ResponseEntity<AccountProfileResponse> getProfile(Authentication authentication) {
        return ResponseEntity.ok(accountService.getProfile(authentication.getName()));
    }

    @PutMapping
    public ResponseEntity<AccountProfileResponse> updateProfile(
            @Valid @RequestBody AccountProfileRequest request, Authentication authentication) {
        return ResponseEntity.ok(accountService.updateProfile(authentication.getName(), request));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody PasswordChangeRequest request, Authentication authentication) {
        accountService.changePassword(authentication.getName(), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preferences")
    public ResponseEntity<UserPreferencesResponse> getPreferences(Authentication authentication) {
        return ResponseEntity.ok(accountService.getPreferences(authentication.getName()));
    }

    @PutMapping("/preferences")
    public ResponseEntity<UserPreferencesResponse> updatePreferences(
            @Valid @RequestBody UserPreferencesRequest request, Authentication authentication) {
        return ResponseEntity.ok(accountService.updatePreferences(authentication.getName(), request));
    }
}
