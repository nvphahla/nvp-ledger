/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.config;

/**
 *
 * @author Neo
 */
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

// security rules for the whole app: who can reach what, how login and logout behave, and csrf
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            // rules are checked top to bottom and the first match wins, so anyRequest() must stay last
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/api/admin/**").hasRole("ADMIN") // admins only, ROLE_ prefix is added for us
                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll() // anyone can sign up
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll() // token has to be fetchable before login
                // spring forwards every failure to /error, if it is blocked the client gets a redirect instead of the real status
                .requestMatchers("/error").permitAll()
                .anyRequest().authenticated() // everything else needs a logged in user
            )

            // email and password login handled by spring security, no controller method needed
            .formLogin(login -> login
                .loginProcessingUrl("/api/auth/login") // POST here to log in
                .usernameParameter("email") // form field that carries the username
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> { // json instead of a redirect
                    response.setStatus(HttpServletResponse.SC_OK);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Login successful.\"}");
                })
                .failureHandler((request, response, exception) -> { // same message for wrong email or wrong password
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Invalid email or password.\"}");
                })
                .permitAll() // login endpoint itself must be reachable without a login
            )

            .logout(logout -> logout
                .logoutUrl("/api/auth/logout") // POST here to log out
                .invalidateHttpSession(true) // destroys the server side session
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID") // asks the browser to drop the session cookie
                .logoutSuccessHandler((request, response, authentication) -> {
                    response.setStatus(HttpServletResponse.SC_OK);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Logout successful.\"}");
                })
            )

            .csrf(csrf -> csrf.spa()); // csrf stays on, token goes in the XSRF-TOKEN cookie and comes back in X-XSRF-TOKEN

        return http.build();
    }
}