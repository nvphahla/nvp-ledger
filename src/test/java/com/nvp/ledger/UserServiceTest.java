/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.UserRegistrationRequest;
import com.nvp.ledger.dto.UserResponse;
import com.nvp.ledger.exception.DuplicateEmailException;
import com.nvp.ledger.model.Role;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.UserService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// tests registration, duplicate protection and password security
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    // verifies registration normalises the email and stores a hashed password
    @Test
    void shouldRegisterUserWithHashedPassword() {

        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName(" Test User ");
        request.setEmail(" Test@Example.com ");
        request.setPassword("TestPassword123!");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("TestPassword123!"))
                .thenReturn("$2a$10$exampleHashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(1L);
                    user.setCreatedAt(LocalDateTime.now());
                    return user;
                });

        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(1L, response.getId());
        assertEquals("Test User", response.getFullName());
        assertEquals("test@example.com", response.getEmail());
        assertEquals(Role.USER, response.getRole());
        assertEquals("$2a$10$exampleHashedPassword", savedUser.getPasswordHash());
        assertNotEquals("TestPassword123!", savedUser.getPasswordHash());
    }

    // prevents registration when an account already uses the email
    @Test
    void shouldRejectDuplicateEmail() {

        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Test User");
        request.setEmail("test@example.com");
        request.setPassword("TestPassword123!");

        User existingUser = new User();
        existingUser.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(existingUser));

        assertThrows(DuplicateEmailException.class,
                () -> userService.registerUser(request));
    }

    // verifies email lookup uses a trimmed lowercase email
    @Test
    void shouldNormaliseEmailWhenFindingUser() {

        User user = new User();
        user.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        Optional<User> result = userService.findByEmail(" TEST@EXAMPLE.COM ");

        assertEquals(true, result.isPresent());
        assertEquals("test@example.com", result.get().getEmail());
    }

    // verifies registration never assigns administrator privileges
    @Test
    void shouldAssignUserRoleDuringRegistration() {

        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Test User");
        request.setEmail("user@example.com");
        request.setPassword("TestPassword123!");

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("TestPassword123!"))
                .thenReturn("$2a$10$exampleHashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(2L);
                    user.setCreatedAt(LocalDateTime.now());
                    return user;
                });

        UserResponse response = userService.registerUser(request);

        assertEquals(Role.USER, response.getRole());
    }
}
