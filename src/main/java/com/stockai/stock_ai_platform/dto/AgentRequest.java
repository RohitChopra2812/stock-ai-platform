package com.stockai.stock_ai_platform.dto;

import java.util.List;
import java.util.Map;

public record AgentRequest(
    String message,
    List<Map<String, String>> conversationHistory
) {}