/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.config;

/**
 *
 * @author Neo
 */
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest; // fake request so we don't need a real server
import org.springframework.mock.web.MockHttpServletResponse; // fake response, we can read the redirect off it afterwards
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.web.session.SessionInformationExpiredEvent;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

// plain unit test, no spring context and no database, it only checks where the strategy sends the user
class BrandedSessionExpiredStrategyTest {

    // no mocks needed, the strategy is created directly
    private final BrandedSessionExpiredStrategy strategy = new BrandedSessionExpiredStrategy();

    @Test
    void expiredSessionRedirectsToLoginWithAnExpiryMessage() throws Exception { // throws Exception because the strategy method can throw IOException
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("/ledger"); // pretends the app is deployed under /ledger
        MockHttpServletResponse response = new MockHttpServletResponse();

        strategy.onExpiredSessionDetected(expiredEvent(request, response)); // runs the code we're testing

        // sessionExpired=1 is what the login js looks for to show the "session has expired" message
        assertEquals("/ledger/login.html?sessionExpired=1", response.getRedirectedUrl()); // context path has to be at the front
    }

    @Test
    void passwordChangeRedirectKeepsItsSuccessMessage() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("/ledger");
        request.setRequestURI("/ledger/login.html"); // the request is already heading to the login page
        request.setParameter("passwordChanged", "1"); // after a password change the user gets logged out and sent here
        MockHttpServletResponse response = new MockHttpServletResponse();

        strategy.onExpiredSessionDetected(expiredEvent(request, response));

        // the session is expired because of the password change, so the good news message should survive
        assertEquals("/ledger/login.html?passwordChanged=1", response.getRedirectedUrl());
    }

    @Test
    void arbitraryRequestsCannotShowThePasswordChangeSuccessMessage() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("/ledger");
        request.setRequestURI("/ledger/api/dashboard"); // a normal page, not the login page
        request.setParameter("passwordChanged", "1"); // someone tacks the parameter on by hand
        MockHttpServletResponse response = new MockHttpServletResponse();

        strategy.onExpiredSessionDetected(expiredEvent(request, response));

        // the parameter gets ignored here so nobody can make the login page show a fake success message
        assertEquals("/ledger/login.html?sessionExpired=1", response.getRedirectedUrl());
    }

    // builds the event spring would normally create when it spots an expired session
    private SessionInformationExpiredEvent expiredEvent(
            MockHttpServletRequest request,
            MockHttpServletResponse response) {
        SessionInformation session = new SessionInformation("user@example.com", "session-id", new Date()); // principal, session id, last request time, all dummy values
        return new SessionInformationExpiredEvent(session, request, response);
    }
}