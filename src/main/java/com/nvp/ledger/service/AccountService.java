/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.AccountProfileRequest;
import com.nvp.ledger.dto.AccountProfileResponse;
import com.nvp.ledger.dto.PasswordChangeRequest;
import com.nvp.ledger.dto.UserPreferencesRequest;
import com.nvp.ledger.dto.UserPreferencesResponse;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Handles account settings for the authenticated user
@Service
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    public AccountService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            SessionRegistry sessionRegistry) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    // Returns the profile for the user identified by the authenticated email
    @Transactional(readOnly = true)
    public AccountProfileResponse getProfile(String authenticatedEmail) {
        return profile(findAuthenticatedUser(authenticatedEmail));
    }

    // Validates and saves the authenticated user's updated name
    @Transactional
    public AccountProfileResponse updateProfile(
            String authenticatedEmail,
            AccountProfileRequest request) {
        if (request == null || request.fullName() == null || request.fullName().isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        String fullName = request.fullName().trim();
        if (fullName.length() > 100) {
            throw new IllegalArgumentException("Full name cannot exceed 100 characters.");
        }

        User user = findAuthenticatedUser(authenticatedEmail);
        user.setFullName(fullName);

        return profile(userRepository.save(user));
    }

    // Verifies the current password before storing a new encoded password
    @Transactional
    public void changePassword(String authenticatedEmail, PasswordChangeRequest request) {
        if (request == null || request.currentPassword() == null || request.newPassword() == null) {
            throw new IllegalArgumentException("Current and new passwords are required.");
        }

        String newPassword = request.newPassword();
        if (newPassword.length() < 8 || newPassword.length() > 72
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "New password must contain 8 to 72 characters and no more than 72 UTF-8 bytes.");
        }

        User user = findAuthenticatedUser(authenticatedEmail);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }

        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException(
                    "Choose a new password different from your current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        expireSessionsAfterCommit(user.getEmail());
    }

    // Returns the saved preferences for the authenticated user
    @Transactional(readOnly = true)
    public UserPreferencesResponse getPreferences(String authenticatedEmail) {
        return preferences(findAuthenticatedUser(authenticatedEmail));
    }

    // Validates and saves the authenticated user's preferences
    @Transactional
    public UserPreferencesResponse updatePreferences(
            String authenticatedEmail,
            UserPreferencesRequest request) {
        if (request == null || request.budgetAlertsEnabled() == null
                || request.transactionAlertsEnabled() == null
                || request.dateFormat() == null) {
            throw new IllegalArgumentException("Complete preference values are required.");
        }

        if (!request.dateFormat().matches("DD MMM YYYY|DD/MM/YYYY|YYYY-MM-DD")) {
            throw new IllegalArgumentException("Choose a supported date format.");
        }

        User user = findAuthenticatedUser(authenticatedEmail);
        user.setBudgetAlertsEnabled(request.budgetAlertsEnabled());
        user.setTransactionAlertsEnabled(request.transactionAlertsEnabled());
        user.setDateFormat(request.dateFormat());

        return preferences(userRepository.save(user));
    }

    // Normalizes the authenticated email before looking up its account
    private User findAuthenticatedUser(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        return userRepository.findByEmail(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    // Expire this account's sessions only after the password update has committed
    private void expireSessionsAfterCommit(String email) {
        Runnable expireSessions = () -> expireSessionsForUser(email);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    expireSessions.run();
                }
            });
        } else {
            // Keeps direct service tests and non-proxied use safe outside a transaction
            expireSessions.run();
        }
    }

    private void expireSessionsForUser(String email) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails details
                    && details.getUsername().equalsIgnoreCase(email)) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    session.expireNow();
                }
            }
        }
    }

    // Maps account details to the profile response without exposing sensitive fields
    private AccountProfileResponse profile(User user) {
        return new AccountProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getCreatedAt());
    }

    // Maps stored preferences and the application's currency to the response
    private UserPreferencesResponse preferences(User user) {
        return new UserPreferencesResponse(
                user.isBudgetAlertsEnabled(),
                user.isTransactionAlertsEnabled(),
                user.getDateFormat(),
                "ZAR");
    }
}
