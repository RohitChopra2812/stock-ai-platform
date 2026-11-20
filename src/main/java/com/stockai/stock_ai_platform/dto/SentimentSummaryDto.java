package com.stockai.stock_ai_platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SentimentSummaryDto {
    private String symbol;
    private Long bullish;
    private Long bearish;
    private Long neutral;
    private Long total;
    private String overall;
}