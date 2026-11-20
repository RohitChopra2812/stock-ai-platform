package com.stockai.stock_ai_platform.dto;

import java.util.List;
import java.util.Map;

public record AgentResponse(
    String answer,
    List<String> toolsUsed,
    List<Map<String, String>> updatedHistory
) {}