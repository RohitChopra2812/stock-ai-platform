package com.stockai.stock_ai_platform.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceDto {
    private String symbol;
    private String name;
    private BigDecimal price;
    private Long volume;
    private LocalDateTime fetchedAt;
    private boolean cached;
}