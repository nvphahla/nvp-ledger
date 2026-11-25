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

// Configure access rules, session authentication, logout, and CSRF protection
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(authorize -> authorize
               .requestMatchers("/api/admin/**").hasRole("ADMIN") // admins only

               // public landing page and its static resources
               .requestMatchers(
                    "/", "/index.html",
                    "/login.html", "/register.html",
                    "/favicon.ico", "/css/**", "/js/**",
                    "/images/**", "/assets/**"
                ).permitAll()

                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll() // anyone can register
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll() // token must be available before login

                // spring forwards failures to /error
                .requestMatchers("/error").permitAll()

                .anyRequest().authenticated() // everything else requires authentication
            )

            // email and password login handled by spring security
            .formLogin(login -> login
                .loginPage("/login.html") // use the branded page for anonymous access to protected pages
                .loginProcessingUrl("/api/auth/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    response.setStatus(HttpServletResponse.SC_OK);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Login successful.\"}");
                })
                .failureHandler((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Invalid email or password.\"}");
                })
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) -> {
                    response.setStatus(HttpServletResponse.SC_OK);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Logout successful.\"}");
                })
            )

            .csrf(csrf -> csrf.spa()); // keep csrf protection enabled

        return http.build();
    }
}
