/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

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
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// Business logic for User accounts: registration, email lookup and entity-to-DTO mapping
@Service // Registers this class as a Spring bean so it can be injected into controllers
public class UserService {

   private final UserRepository userRepository; // Database access for the Users table
   private final PasswordEncoder passwordEncoder; // BCrypt encoder defined in PasswordConfig

    // Constructor injection: Spring supplies both dependencies, and they stay final
   public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Registers a new account and returns a DTO, so the entity and its hash are never exposed
   public UserResponse registerUser(UserRegistrationRequest request) {

        // Trim and lowercase so "Neo@x.com" and "neo@x.com" count as the same account
        String cleanEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);

        // Duplicate check; the dedicated exception lets GlobalExceptionHandler return 409
        if (userRepository.findByEmail(cleanEmail).isPresent()) {
            throw new DuplicateEmailException("An account with this email address already exists.");
        }

        User newUser = new User();
        newUser.setFullName(request.getFullName().trim());
        newUser.setEmail(cleanEmail);
        newUser.setPasswordHash(passwordEncoder.encode(request.getPassword())); // Only the BCrypt hash is stored
        newUser.setRole(Role.USER); // Registration never grants ADMIN.

        User savedUser = userRepository.save(newUser); // Saved copy now has its generated ID and createdAt

        return convertToUserResponse(savedUser);
   }

    // Finds a User by email; the Optional is empty when no account exists.
   public Optional<User> findByEmail(String email) {
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT); // Same normalisation as registration
        return userRepository.findByEmail(cleanEmail);
    }

    // Maps the entity to a response DTO, deliberately leaving out the password hash
   private UserResponse convertToUserResponse(User userAccount) {
       return new UserResponse(
               userAccount.getId(),
               userAccount.getFullName(),
               userAccount.getEmail(),
               userAccount.getRole(),
               userAccount.getCreatedAt());
    }
}