/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.UserRegistrationRequest;
import com.nvp.ledger.dto.UserResponse;
import com.nvp.ledger.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// http endpoints for user accounts, registration for now
@RestController
@RequestMapping("/api/auth")
public class UserController {

    private final UserService userService; // all the real work happens in the service

    // constructor injection, spring supplies the service
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // POST /api/auth/register, public in SecurityConfig so no login is needed (csrf still applies)
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody UserRegistrationRequest request) { // @Valid runs the dto annotations, a failure gives 400

        UserResponse response = userService.registerUser(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response); // 201 with the new account's details
    }
}