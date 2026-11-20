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
public class NewsDto {
    private Long id;
    private String headline;
    private String description;
    private String url;
    private String source;
    private String sentiment;
    private BigDecimal sentimentScore;
    private LocalDateTime publishedAt;
}