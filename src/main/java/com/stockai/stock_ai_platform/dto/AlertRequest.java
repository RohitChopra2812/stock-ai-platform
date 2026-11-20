package com.stockai.stock_ai_platform.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AlertRequest(
    @NotBlank String symbol,
    @NotNull @Positive BigDecimal targetPrice,
    @NotBlank String condition
) {}
