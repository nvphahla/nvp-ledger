/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.config;
/**
 *
 * @author Neo
 */

import jakarta.servlet.ServletException;
import java.io.IOException;
import org.springframework.security.web.session.SessionInformationExpiredStrategy;
import org.springframework.security.web.session.SessionInformationExpiredEvent;

 //Sends expired sessions to the existing branded login page instead of Spring's plain-text response.
public class BrandedSessionExpiredStrategy implements SessionInformationExpiredStrategy {

    @Override
    public void onExpiredSessionDetected(SessionInformationExpiredEvent event)
            throws IOException, ServletException {
        String contextPath = event.getRequest().getContextPath();
        boolean returningFromPasswordChange = event.getRequest().getRequestURI()
                .equals(contextPath + "/login.html")
                && "1".equals(event.getRequest().getParameter("passwordChanged"));
        String destination = returningFromPasswordChange
                ? "/login.html?passwordChanged=1"
                : "/login.html?sessionExpired=1";

        event.getResponse().sendRedirect(contextPath + destination);
    }
}
