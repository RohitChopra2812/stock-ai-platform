package com.stockai.stock_ai_platform.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.AlertDto;
import com.stockai.stock_ai_platform.dto.AlertRequest;
import com.stockai.stock_ai_platform.service.AlertService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping
    public ApiResponse<AlertDto> createAlert(
            @Valid @RequestBody AlertRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return alertService.createAlert(userDetails.getUsername(), request);
    }

    @GetMapping
    public ApiResponse<List<AlertDto>> getAlerts(
            @AuthenticationPrincipal UserDetails userDetails) {
        return alertService.getAlerts(userDetails.getUsername());
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteAlert(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return alertService.deleteAlert(userDetails.getUsername(), id);
    }
}