package com.stockai.stock_ai_platform.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertDto(
    Long id,
    String symbol,
    BigDecimal targetPrice,
    String condition,
    boolean triggered,
    LocalDateTime triggeredAt,
    LocalDateTime createdAt
) {}