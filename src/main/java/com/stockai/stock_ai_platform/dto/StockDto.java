package com.stockai.stock_ai_platform.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockDto {
    private Long id;
    private String symbol;
    private String name;
    private String sector;
    private LocalDateTime createdAt;
}
