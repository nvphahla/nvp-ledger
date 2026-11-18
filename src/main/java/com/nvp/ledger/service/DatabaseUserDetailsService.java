/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

// tells spring security how to load a User from sql server when someone logs in
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository; // users table

    // constructor injection, spring supplies the repository
    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // spring security calls this during login, the "username" here is the email
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        String cleanEmail = email.trim().toLowerCase(Locale.ROOT); // same normalising as registration

        User account = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No account found with the supplied email address."));

        // full package name used because our own entity is also called User
        return org.springframework.security.core.userdetails.User
                .withUsername(account.getEmail())
                .password(account.getPasswordHash()) // spring compares this hash against the typed password
                .roles(account.getRole().name()) // adds the ROLE_ prefix, so USER becomes ROLE_USER
                .build();
    }
}