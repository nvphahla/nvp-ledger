/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.controller.AccountController;
import com.nvp.ledger.dto.PasswordChangeRequest; // holds the old and new password
import com.nvp.ledger.service.AccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

// unlike the repository test this one doesn't start spring or touch the database, it's a quick unit test with fakes
@ExtendWith(MockitoExtension.class) // lets mockito set up the @Mock and @InjectMocks fields before each test
class AccountControllerTest {

    @Mock // a fake service, it does nothing and we can check what got called on it
    private AccountService accountService;

    @InjectMocks // builds the real controller and plugs the fake service into it
    private AccountController accountController;

    @Test
    void successfulPasswordChangeCompletesWithNoContent() {
        // stand in for a logged in user, the email is the principal name, the list is the (empty) roles
        var authentication = new UsernamePasswordAuthenticationToken(
                "user@example.com", "unused", List.of()); // "unused" is the credentials slot, the controller never reads it

        // calls the controller method directly like a normal java method, no http involved
        var response = accountController.changePassword(
                new PasswordChangeRequest("old-password", "new-password"), authentication);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode()); // 204 means it worked and there's nothing to send back
        // checks the controller passed the email and the request on to the service
        verify(accountService).changePassword("user@example.com",
                new PasswordChangeRequest("old-password", "new-password")); // this only matches if PasswordChangeRequest is a record or has equals(), otherwise it compares references and fails
    }
}
