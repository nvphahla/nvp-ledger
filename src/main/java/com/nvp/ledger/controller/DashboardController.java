/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.DashboardResponse;
import com.nvp.ledger.service.DashboardChartView;
import com.nvp.ledger.service.DashboardService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Authenticated dashboard endpoint; ownership comes from the security principal
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // month/year default to the current server calendar month and year and select the summary and budget period. 
    // chartView defaults to MONTHLY and controls only chart grouping. 
    //weekOf is an ISO-8601 date (yyyy-MM-dd), defaults to today's server date, and selects the Monday through Sunday range when chartView=WEEKLY
    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "MONTHLY") DashboardChartView chartView,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekOf,
            Authentication authentication) {
        return ResponseEntity.ok(dashboardService.getDashboard(
                authentication.getName(), month, year, chartView, weekOf));
    }
}
