package com.stockai.stock_ai_platform.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.stockai.stock_ai_platform.dto.AgentRequest;
import com.stockai.stock_ai_platform.dto.AgentResponse;
import com.stockai.stock_ai_platform.dto.DocumentQueryRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;

@Service
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    private final WebClient webClient = WebClient.create();
    private final StockService stockService;
    private final NewsService newsService;
    private final DocumentService documentService;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public AgentService(StockService stockService,
                        NewsService newsService,
                        DocumentService documentService,
                        ObjectMapper objectMapper,
                        @Value("${app.claude.api-key}") String apiKey,
                        @Value("${app.claude.model}") String model,
                        @Value("${app.claude.base-url}") String baseUrl) {
        this.stockService = stockService;
        this.newsService = newsService;
        this.documentService = documentService;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl;
    }

    private List<Map<String, Object>> buildTools() {
        return List.of(
            Map.of(
                "name", "get_stock_price",
                "description", "Get the current stock price for a given ticker symbol",
                "input_schema", Map.of(
                    "type", "object",
                    "properties", Map.of(
                        "symbol", Map.of("type", "string", "description", "Stock ticker symbol e.g. AAPL, NVDA")
                    ),
                    "required", List.of("symbol")
                )
            ),
            Map.of(
                "name", "get_stock_news",
                "description", "Fetch recent news and sentiment analysis for a stock symbol",
                "input_schema", Map.of(
                    "type", "object",
                    "properties", Map.of(
                        "symbol", Map.of("type", "string", "description", "Stock ticker symbol")
                    ),
                    "required", List.of("symbol")
                )
            ),
            Map.of(
                "name", "query_documents",
                "description", "Search uploaded financial documents (PDFs) for specific information",
                "input_schema", Map.of(
                    "type", "object",
                    "properties", Map.of(
                        "documentId", Map.of("type", "integer", "description", "ID of the document to search"),
                        "question", Map.of("type", "string", "description", "Question to ask about the document")
                    ),
                    "required", List.of("documentId", "question")
                )
            )
        );
    }

    public AgentResponse chat(AgentRequest request, String userEmail) {
        List<Map<String, Object>> messages = new ArrayList<>();

        if (request.conversationHistory() != null) {
            for (Map<String, String> h : request.conversationHistory()) {
                messages.add(Map.of("role", h.get("role"), "content", h.get("content")));
            }
        }
        messages.add(Map.of("role", "user", "content", request.message()));

        List<String> toolsUsed = new ArrayList<>();
        String finalAnswer = runAgentLoop(messages, toolsUsed, userEmail);

        List<Map<String, String>> updatedHistory = new ArrayList<>();
        if (request.conversationHistory() != null) {
            updatedHistory.addAll(request.conversationHistory());
        }
        updatedHistory.add(Map.of("role", "user", "content", request.message()));
        updatedHistory.add(Map.of("role", "assistant", "content", finalAnswer));

        return new AgentResponse(finalAnswer, toolsUsed, updatedHistory);
    }

    private String runAgentLoop(List<Map<String, Object>> messages, List<String> toolsUsed, String userEmail) {
        log.info("Agent loop starting. model={}, baseUrl={}, apiKey={}", model, baseUrl, apiKey != null ? "set" : "null");
        for (int i = 0; i < 5; i++) {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", model);
            body.put("max_tokens", 1024);
            body.put("system", "You are a financial analyst assistant. Use the available tools to answer questions about stocks, news, and financial documents. Be concise and data-driven.");
            body.set("tools", objectMapper.valueToTree(buildTools()));
            body.set("messages", objectMapper.valueToTree(messages));

            log.info("Sending to Claude: {}", body.toString());

            String requestJson;
            try {
                requestJson = objectMapper.writeValueAsString(body);
            } catch (Exception e) {
                return "Error serializing request.";
            }

            String responseBody = webClient.post()
                .uri(baseUrl + "/v1/messages")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestJson)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                    resp -> resp.bodyToMono(String.class).map(err -> {
                        log.error("Claude API error {}: {}", resp.statusCode(), err);
                        return new RuntimeException("Claude error: " + err);
                    }))
                .bodyToMono(String.class)
                .block();

            JsonNode response;
            try {
                response = objectMapper.readTree(responseBody);
            } catch (Exception e) {
                log.error("Failed to parse Claude response", e);
                return "Error parsing AI response.";
            }

            String stopReason = response.path("stop_reason").asText();
            JsonNode contentArray = response.path("content");

            if ("end_turn".equals(stopReason)) {
                for (JsonNode block : contentArray) {
                    if ("text".equals(block.path("type").asText())) {
                        return block.path("text").asText();
                    }
                }
                return "No response generated.";
            }

            if ("tool_use".equals(stopReason)) {
                // Add assistant message with tool use blocks
                List<Map<String, Object>> assistantContent = new ArrayList<>();
                List<Map<String, Object>> toolResults = new ArrayList<>();

                for (JsonNode block : contentArray) {
                    String type = block.path("type").asText();
                    if ("text".equals(type)) {
                        assistantContent.add(Map.of("type", "text", "text", block.path("text").asText()));
                    } else if ("tool_use".equals(type)) {
                        String toolName = block.path("name").asText();
                        String toolId = block.path("id").asText();
                        JsonNode input = block.path("input");

                        assistantContent.add(Map.of(
                            "type", "tool_use",
                            "id", toolId,
                            "name", toolName,
                            "input", objectMapper.convertValue(input, Map.class)
                        ));

                        toolsUsed.add(toolName);
                        String result = executeTool(toolName, input, userEmail);

                        toolResults.add(Map.of(
                            "type", "tool_result",
                            "tool_use_id", toolId,
                            "content", result
                        ));
                    }
                }

                messages.add(Map.of("role", "assistant", "content", assistantContent));
                messages.add(Map.of("role", "user", "content", toolResults));
            }
        }

        return "Agent loop limit reached.";
    }

    private String executeTool(String toolName, JsonNode input, String userEmail) {
        try {
            return switch (toolName) {
                case "get_stock_price" -> {
                    String symbol = input.path("symbol").asText().toUpperCase();
                    var response = stockService.getPrice(symbol);
                    var dto = response.getData();
                    yield "Symbol: %s, Price: $%s, Cached: %s".formatted(
                        dto.getSymbol(), dto.getPrice(), dto.isCached());
                }
                case "get_stock_news" -> {
                    String symbol = input.path("symbol").asText().toUpperCase();
                    var summary = newsService.fetchAndStoreNews(symbol);
                    yield objectMapper.writeValueAsString(summary);
                }
                case "query_documents" -> {
                    long docId = input.path("documentId").asLong();
                    String question = input.path("question").asText();
                    DocumentQueryRequest queryRequest = new DocumentQueryRequest();
                    queryRequest.setQuestion(question);
                    var result = documentService.queryDocument(docId, queryRequest);
                    yield result.getData().getAnswer();
                }
                default -> "Unknown tool: " + toolName;
            };
        } catch (Exception e) {
            log.error("Tool execution failed: {}", toolName, e);
            return "Tool error: " + e.getMessage();
        }
    }
}