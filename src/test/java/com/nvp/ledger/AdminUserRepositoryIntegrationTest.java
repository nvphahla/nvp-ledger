/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.AdminUserSummaryResponse; // the slimmed down account object the admin page gets back
import com.nvp.ledger.model.Role; // enum with USER and ADMIN
import com.nvp.ledger.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page; // one page of results plus the total counts
import org.springframework.data.domain.PageRequest; // says which page and how many rows we want
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertTrue; // static import so we can write assertTrue without the class name

// Exercises the account projection and its filters against the configured SQL Server
// @SpringBootTest starts the whole app context, so this talks to the real database not a fake one
@SpringBootTest
class AdminUserRepositoryIntegrationTest {

    @Autowired // spring hands us the real repository, no need to create it ourselves
    private UserRepository userRepository;

    @Test // junit runs this method as a test
    void accountSummaryQueryFiltersAndAppliesTheRequestedPageSize() {
        // page 0 is the first page, 2 rows per page, sorted by id from lowest to highest
        PageRequest firstPage = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));

        // null for the search term means no search, so this only filters by role
        Page<AdminUserSummaryResponse> users = userRepository.findAdminUserSummaries(null, Role.USER, firstPage);

        assertTrue(users.getContent().size() <= 2); // never more rows than the page size we asked for
        assertTrue(users.getTotalElements() >= users.getContent().size()); // the total across all pages can't be smaller than this page
        assertTrue(users.getContent().stream().allMatch(user -> user.role() == Role.USER)); // every row must actually be a USER, none leaking through

        // same idea again but for admins
        Page<AdminUserSummaryResponse> admins = userRepository.findAdminUserSummaries(
                null, Role.ADMIN, firstPage);
        assertTrue(admins.getContent().size() <= 2);
        assertTrue(admins.getContent().stream().allMatch(user -> user.role() == Role.ADMIN));

        // only test the search if there's at least one user, otherwise there's no email to look up
        if (!users.isEmpty()) {
            String email = users.getContent().get(0).email(); // grab the first user's email to search for
            Page<AdminUserSummaryResponse> searched = userRepository.findAdminUserSummaries(
                    email, Role.USER, PageRequest.of(0, 1)); // 1 row is enough, we just want to see them come back
            assertTrue(searched.getContent().stream().anyMatch(user -> user.email().equals(email))); 
        }
    }
}
