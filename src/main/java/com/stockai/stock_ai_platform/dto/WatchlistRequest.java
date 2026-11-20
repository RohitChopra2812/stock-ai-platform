package com.stockai.stock_ai_platform.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WatchlistRequest {

    @NotBlank(message = "Symbol is required")
    private String symbol;

    private String name;
    private String sector;
}