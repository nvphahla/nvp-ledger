/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.AdminUserSummaryResponse;
import com.nvp.ledger.dto.AdminUserPageResponse;
import com.nvp.ledger.dto.DashboardResponse;
import com.nvp.ledger.dto.NotificationInboxResponse;
import com.nvp.ledger.dto.UserPreferencesResponse;
import com.nvp.ledger.model.Role;
import com.nvp.ledger.model.TransactionType;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.TransactionRepository;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.AccountService;
import com.nvp.ledger.service.AdminUserService;
import com.nvp.ledger.service.DashboardChartView;
import com.nvp.ledger.service.DashboardService;
import com.nvp.ledger.service.NotificationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

// full spring tests for the security rules on the dashboard, account and notification endpoints
@SpringBootTest // starts the whole app, so it needs sql server and the db password env variable
@AutoConfigureMockMvc // gives us MockMvc to call endpoints without a real server
class DashboardControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc; // fake http client

    @MockitoBean private DashboardService dashboardService; // these replace the real beans in the spring context
    @MockitoBean private AccountService accountService;
    @MockitoBean private AdminUserService adminUserService;
    @MockitoBean private NotificationService notificationService;
    @MockitoBean private UserRepository userRepository; // mocked, so the controllers' email to id lookup is ours to stub

    @Autowired
    private TransactionRepository transactionRepository; // the real one, hits the real sql server

    // runs every new aggregate query against sql server, an unknown owner id means each one should come back empty
    @Test
    void aggregateAndLimitedQueriesExecuteOnConfiguredSqlServer() {

        Long noSuchOwner = Long.MAX_VALUE;
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);

        assertTrue(transactionRepository.aggregatePeriodTotals(noSuchOwner, start, end).isEmpty());
        assertTrue(transactionRepository.aggregateDailyTotals(noSuchOwner, start, end).isEmpty());
        assertTrue(transactionRepository.aggregateMonthlyTotals(noSuchOwner, start, end).isEmpty());
        assertTrue(transactionRepository
                .aggregateCategorySpending(noSuchOwner, TransactionType.EXPENSE, start, end).isEmpty());
        assertTrue(transactionRepository
                .findTop3ByUser_IdOrderByTransactionDateDescIdDesc(noSuchOwner).isEmpty());
    }

    // no login means a redirect to the login page, and the service is never reached
    @Test
    void dashboardRequiresAuthentication() throws Exception {

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().is3xxRedirection());

        verifyNoInteractions(dashboardService);
    }

    @Test
    void publicPagesReceiveContentSecurityPolicy() throws Exception {
        mockMvc.perform(get("/login.html"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy",
                        containsString("script-src 'self'")))
                .andExpect(header().string("Content-Security-Policy",
                        containsString("https://fonts.googleapis.com")))
                .andExpect(header().string("Content-Security-Policy",
                        containsString("style-src-attr 'unsafe-inline'")));
    }

    @Test
    void adminCanReadSafeUserSummaries() throws Exception {

        when(adminUserService.getUsers(0, 25, null, null)).thenReturn(new AdminUserPageResponse(
                List.of(new AdminUserSummaryResponse(7L, "Taylor User", "taylor@example.com",
                        Role.USER, java.time.LocalDateTime.of(2026, 1, 2, 3, 4))),
                0, 25, 1, 1, 1, 0, 1));

        mockMvc.perform(get("/api/admin/users").session(authenticatedSession(
                        "admin@example.com", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accounts[0].id").value(7))
                .andExpect(jsonPath("$.accounts[0].fullName").value("Taylor User"))
                .andExpect(jsonPath("$.accounts[0].email").value("taylor@example.com"))
                .andExpect(jsonPath("$.accounts[0].role").value("USER"))
                .andExpect(jsonPath("$.accounts[0].createdAt").exists())
                .andExpect(jsonPath("$.accounts[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.totalAccounts").value(1))
                .andExpect(jsonPath("$.adminAccounts").value(0))
                .andExpect(jsonPath("$.userAccounts").value(1));

        verify(adminUserService).getUsers(0, 25, null, null);
    }

    @Test
    void adminUserListPassesSearchRoleAndPaginationToService() throws Exception {
        when(adminUserService.getUsers(2, 10, "Taylor", Role.ADMIN))
                .thenReturn(new AdminUserPageResponse(List.of(), 2, 10, 0, 0, 5, 1, 4));

        mockMvc.perform(get("/api/admin/users")
                        .param("page", "2")
                        .param("size", "10")
                        .param("search", "Taylor")
                        .param("role", "ADMIN")
                        .session(authenticatedSession("admin@example.com", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalAccounts").value(5));

        verify(adminUserService).getUsers(2, 10, "Taylor", Role.ADMIN);
    }

    @Test
    void regularUserCannotReadAdminUserList() throws Exception {

        mockMvc.perform(get("/api/admin/users").session(authenticatedSession("user@example.com")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void adminUserListRequiresAuthentication() throws Exception {

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().is3xxRedirection());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void adminNavigationCheckIsRoleProtected() throws Exception {

        mockMvc.perform(head("/api/admin/users")
                        .session(authenticatedSession("admin@example.com", "ROLE_ADMIN")))
                .andExpect(status().isNoContent());

        mockMvc.perform(head("/api/admin/users")
                        .session(authenticatedSession("user@example.com")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin.html").session(authenticatedSession("user@example.com")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin.html").session(authenticatedSession(
                        "admin@example.com", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Registered accounts")));
    }

    // the dashboard uses the email from the session, a userId sent by the client is ignored
    @Test
    void authenticatedEmailIsUsedAndClientUserIdIsIgnored() throws Exception {

        DashboardResponse response = new DashboardResponse(
                new DashboardResponse.CurrentUser(7L, "Taylor User", "taylor@example.com"),
                new DashboardResponse.SelectedMonth(11, 2026),
                new DashboardResponse.FinancialSummary(BigDecimal.ZERO, BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
                new DashboardResponse.ChartData("MONTHLY", "DAY",
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), List.of()),
                List.of(), List.of());

        when(dashboardService.getDashboard(anyString(), any(), any(), any(), any()))
                .thenReturn(response);

        // builds a logged in session by hand, same thing the authenticatedSession helper below does
        var authentication = new UsernamePasswordAuthenticationToken("taylor@example.com",
                "ignored", List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                context);

        mockMvc.perform(get("/api/dashboard")
                        .session(session)
                        .param("userId", "999999") // someone else's id, should have no effect
                        .param("month", "11")
                        .param("year", "2026"))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboard("taylor@example.com", 11, 2026,
                DashboardChartView.MONTHLY, null);
    }

    // account settings need a login too
    @Test
    void accountSettingsRequireAuthentication() throws Exception {

        mockMvc.perform(get("/api/users/me/preferences"))
                .andExpect(status().is3xxRedirection());

        verifyNoInteractions(accountService);
    }

    // preferences are looked up by the session's email, the userId parameter is ignored
    @Test
    void authenticatedAccountSettingsUseTheSessionPrincipal() throws Exception {

        when(accountService.getPreferences("taylor@example.com"))
                .thenReturn(new UserPreferencesResponse(true, true, "DD MMM YYYY", "ZAR"));

        MockHttpSession session = authenticatedSession("taylor@example.com");

        mockMvc.perform(get("/api/users/me/preferences").session(session).param("userId", "999999"))
                .andExpect(status().isOk());

        verify(accountService).getPreferences("taylor@example.com");
    }

    // the inbox belongs to the logged in user, the id comes from the email lookup and not from the request
    @Test
    void notificationInboxUsesAuthenticatedOwnerAndIgnoresClientId() throws Exception {

        User owner = new User();
        owner.setId(14L);

        when(userRepository.findByEmail("taylor@example.com")).thenReturn(Optional.of(owner));
        when(notificationService.getInbox(14L)).thenReturn(new NotificationInboxResponse(0, List.of()));

        mockMvc.perform(get("/api/notifications")
                        .session(authenticatedSession("taylor@example.com"))
                        .param("userId", "999999"))
                .andExpect(status().isOk());

        verify(notificationService).getInbox(14L);
    }

    // a logged in PATCH without the csrf token is refused with 403 before it reaches the service
    @Test
    void notificationMutationsRemainCsrfProtected() throws Exception {

        mockMvc.perform(patch("/api/notifications/read-all")
                        .session(authenticatedSession("taylor@example.com")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(notificationService, userRepository);
    }

    // builds a logged in session for the given email, no real login needed
    private MockHttpSession authenticatedSession(String email) {

        return authenticatedSession(email, "ROLE_USER");
    }

    private MockHttpSession authenticatedSession(String email, String role) {

        var authentication = new UsernamePasswordAuthenticationToken(email,
                "ignored", List.of(new SimpleGrantedAuthority(role)));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        return session;
    }
}
