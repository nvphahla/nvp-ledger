/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// lets a client fetch a csrf token before sending protected requests like register or login
@RestController
@RequestMapping("/api/auth")
public class CsrfController {

    // spring injects the current token, and returning it makes spring set the XSRF-TOKEN cookie
    @GetMapping("/csrf")
    public CsrfToken getCsrfToken(CsrfToken csrfToken) {
        return csrfToken; // touching the deferred token is what forces it to load and the cookie to be written
    }
}
