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
import com.nvp.ledger.exception.ResourceNotFoundException; // thrown when the email isn't in the database
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.AccountService;
import java.util.Optional;
import java.util.List;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry; // spring's record of who is logged in right now
import org.springframework.security.core.userdetails.UserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// unit test with fakes, no spring context and no database
@ExtendWith(MockitoExtension.class) // sets up the mocks before each test
class AccountServiceTest {
    @Mock
    private UserRepository userRepository; // fake database access

    @Mock
    private PasswordEncoder passwordEncoder; // fake encoder so we control what matches() returns

    @Mock
    private SessionRegistry sessionRegistry;

    @InjectMocks // builds the real service and plugs the three mocks in
    private AccountService accountService;
    private User user; // the test user, rebuilt before every test

    @BeforeEach // runs before each test so they never share leftover changes
    void setUp() {
        user = new User();
        user.setId(6L);
        user.setFullName("Alex Ledger");
        user.setEmail("alex@example.com");
        user.setPasswordHash("encoded-current"); // pretend this is the stored hash
        // lenient because some tests never look the user up, and mockito would complain about an unused stub otherwise
        lenient().when(userRepository.findByEmail("alex@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void profileUpdatesOnlyTheDisplayName() {
        when(userRepository.save(user)).thenReturn(user);
        // spaces and capitals on purpose, the service should clean both before using them
        var response = accountService.updateProfile(
                " Alex@Example.com ", new AccountProfileRequest("  Alex M.  "));
        assertEquals("Alex M.", response.fullName()); // name got trimmed
        assertEquals("alex@example.com", response.email()); // email got trimmed and lowercased, and didn't change
        verify(userRepository).save(user); // and it was actually saved
    }

    @Test
    void passwordRequiresTheCurrentPasswordAndStoresOnlyEncodedValue() {
        when(passwordEncoder.matches("old-password", "encoded-current")).thenReturn(true); // current password is correct
        when(passwordEncoder.matches("new-password", "encoded-current")).thenReturn(false); // new one is different from the current one
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new");
        accountService.changePassword(
                "alex@example.com", new PasswordChangeRequest("old-password", "new-password"));
        assertEquals("encoded-new", user.getPasswordHash()); // the stored value is the encoded one, never the plain text
        verify(userRepository).save(user);
    }

    @Test
    void successfulPasswordChangeExpiresOnlyTheAccountOwnersSessions() {
        // two logged in users, only alex should get kicked out
        UserDetails ownerPrincipal = org.springframework.security.core.userdetails.User
                .withUsername("alex@example.com").password("unused").roles("USER").build(); // full path used because our own User class is imported above
        UserDetails otherPrincipal = org.springframework.security.core.userdetails.User
                .withUsername("other@example.com").password("unused").roles("USER").build();
        SessionInformation ownerSession = mock(SessionInformation.class);
        SessionInformation otherSession = mock(SessionInformation.class);

        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(ownerPrincipal, otherPrincipal));
        when(sessionRegistry.getAllSessions(ownerPrincipal, false)).thenReturn(List.of(ownerSession)); // false means skip sessions that are already expired
        when(passwordEncoder.matches("old-password", "encoded-current")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "encoded-current")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new");

        // turns on transaction callbacks by hand, normally spring does this when a @Transactional method starts
        TransactionSynchronizationManager.initSynchronization();
        try {
            accountService.changePassword(
                    "alex@example.com", new PasswordChangeRequest("old-password", "new-password"));

            // nothing expires yet because the transaction hasn't committed
            verify(ownerSession, never()).expireNow();
            // pretend the commit happened by running the afterCommit callbacks ourselves
            for (TransactionSynchronization synchronization
                    : TransactionSynchronizationManager.getSynchronizations()) {
                synchronization.afterCommit();
            }

            verify(ownerSession).expireNow(); // now alex's session is expired
            verify(otherSession, never()).expireNow(); // and the other user is left alone
        } finally {
            TransactionSynchronizationManager.clearSynchronization(); // always clean up so other tests aren't affected
        }
    }

    @Test
    void changedPasswordHashAcceptsNewPasswordAndRejectsOldPassword() {
        // this one uses the real BCrypt instead of a mock to prove the hashing really works
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        user.setPasswordHash(encoder.encode("old-password"));
        AccountService service = new AccountService(userRepository, encoder, sessionRegistry); // built by hand since @InjectMocks has the mock encoder

        service.changePassword(
                "alex@example.com", new PasswordChangeRequest("old-password", "new-password"));

        assertEquals(true, encoder.matches("new-password", user.getPasswordHash())); // new password works now
        assertEquals(false, encoder.matches("old-password", user.getPasswordHash())); // old one doesn't
    }

    @Test
    void incorrectCurrentPasswordIsRejected() {
        when(passwordEncoder.matches("wrong-password", "encoded-current")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> accountService.changePassword("alex@example.com",
                new PasswordChangeRequest("wrong-password", "new-password")));
        assertEquals("encoded-current", user.getPasswordHash()); // hash didn't change
        verifyNoInteractions(sessionRegistry); // and nobody got logged out because of a failed attempt
    }

    @Test
    void preferenceValuesPersistAndCurrencyRemainsZar() {
        when(userRepository.save(user)).thenReturn(user);
        var response = accountService.updatePreferences("alex@example.com",
                new UserPreferencesRequest(false, true, "YYYY-MM-DD")); // budget alerts off, transaction alerts on, new date format
        assertEquals(false, response.budgetAlertsEnabled());
        assertEquals(true, response.transactionAlertsEnabled());
        assertEquals("YYYY-MM-DD", response.dateFormat());
        assertEquals("ZAR", response.currencyCode()); // currency isn't something users can change
    }

    @Test
    void unknownAuthenticatedPrincipalDoesNotExposeAnotherProfile() {
        // this stub is for a different email than the one in setUp, so it doesn't clash with it
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> accountService.getProfile("missing@example.com"));
    }
}