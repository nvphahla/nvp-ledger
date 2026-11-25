/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.AccountProfileRequest;
import com.nvp.ledger.dto.PasswordChangeRequest;
import com.nvp.ledger.dto.UserPreferencesRequest;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.AccountService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AccountService accountService;
    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(6L);
        user.setFullName("Alex Ledger");
        user.setEmail("alex@example.com");
        user.setPasswordHash("encoded-current");
        lenient().when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void profileUpdatesOnlyTheDisplayName() {
        when(userRepository.save(user)).thenReturn(user);
        var response = accountService.updateProfile(
                " Alex@Example.com ", new AccountProfileRequest("  Alex M.  "));
        assertEquals("Alex M.", response.fullName());
        assertEquals("alex@example.com", response.email());
        verify(userRepository).save(user);
    }

    @Test
    void passwordRequiresTheCurrentPasswordAndStoresOnlyEncodedValue() {
        when(passwordEncoder.matches("old-password", "encoded-current")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "encoded-current")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new");
        accountService.changePassword(
                "alex@example.com", new PasswordChangeRequest("old-password", "new-password"));
        assertEquals("encoded-new", user.getPasswordHash());
        verify(userRepository).save(user);
    }

    @Test
    void incorrectCurrentPasswordIsRejected() {
        when(passwordEncoder.matches("wrong-password", "encoded-current")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> accountService.changePassword("alex@example.com",
                new PasswordChangeRequest("wrong-password", "new-password")));
    }

    @Test
    void preferenceValuesPersistAndCurrencyRemainsZar() {
        when(userRepository.save(user)).thenReturn(user);
        var response = accountService.updatePreferences("alex@example.com",
                new UserPreferencesRequest(false, true, "YYYY-MM-DD"));
        assertEquals(false, response.budgetAlertsEnabled());
        assertEquals(true, response.transactionAlertsEnabled());
        assertEquals("YYYY-MM-DD", response.dateFormat());
        assertEquals("ZAR", response.currencyCode());
    }

    @Test
    void unknownAuthenticatedPrincipalDoesNotExposeAnotherProfile() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> accountService.getProfile("missing@example.com"));
    }
}
