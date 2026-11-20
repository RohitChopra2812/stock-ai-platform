package com.stockai.stock_ai_platform.event;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NewsSentimentEvent {
    private Long articleId;
    private Long stockId;
    private String symbol;
    private String headline;
    private String description;
    private LocalDateTime publishedAt;
}