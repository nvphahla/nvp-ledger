/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.service;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.AdminUserSummaryResponse;
import com.nvp.ledger.dto.AdminUserPageResponse;
import com.nvp.ledger.model.Role;
import com.nvp.ledger.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Reads account summaries without returning sensitive User entity fields
@Service
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AdminUserPageResponse getUsers(int pageNumber, int pageSize, String search, Role role) {
        if (pageNumber < 0 || pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid account page.");
        }

        String searchTerm = search == null || search.isBlank() ? null : search.trim();
        if (searchTerm != null && searchTerm.length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text must be 150 characters or fewer.");
        }

        Page<AdminUserSummaryResponse> results = userRepository.findAdminUserSummaries(
                searchTerm,
                role,
                PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.ASC, "id")));

        long totalAccounts = userRepository.count();
        long adminAccounts = userRepository.countByRole(Role.ADMIN);
        long userAccounts = userRepository.countByRole(Role.USER);

        return new AdminUserPageResponse(
                results.getContent(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                totalAccounts,
                adminAccounts,
                userAccounts);
    }
}
