package com.stockai.stock_ai_platform.client;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClaudeClient {

    @Value("${app.claude.api-key}")
    private String apiKey;

    @Value("${app.claude.base-url}")
    private String baseUrl;

    @Value("${app.claude.model}")
    private String model;

    private static final int MAX_TOKENS = 100;

    public SentimentResult analyzeSentiment(String headline, String description) {
        String prompt = """
                Analyze the sentiment of this financial news headline and return JSON only.

                Headline: %s
                Description: %s

                Respond with exactly this JSON format, nothing else:
                {"sentiment": "BULLISH" or "BEARISH" or "NEUTRAL", "score": 0.0 to 1.0}
                """.formatted(headline, description != null ? description : "");

        try {
            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "max_tokens", MAX_TOKENS,
                    "messages", List.of(
                            Map.of("role", "user", "content", prompt)
                    )
            );

            ClaudeResponse response = WebClient.builder()
                    .baseUrl(baseUrl)
                    .build()
                    .post()
                    .uri("/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(ClaudeResponse.class)
                    .block();

            if (response != null && response.getContent() != null
                    && !response.getContent().isEmpty()) {
                String text = response.getContent().get(0).getText().trim();
                return parseSentiment(text);
            }
        } catch (Exception e) {
            log.error("Claude sentiment analysis failed: {}", e.getMessage());
        }
        return SentimentResult.neutral();
    }

    private SentimentResult parseSentiment(String json) {
        try {
            json = json.replaceAll("```json", "").replaceAll("```", "").trim();
            String sentiment = json.split("\"sentiment\"")[1]
                    .split("\"")[1].toUpperCase();
            String scoreStr = json.split("\"score\"")[1]
                    .replaceAll("[^0-9.]", "").trim();
            if (scoreStr.isEmpty()) scoreStr = "0.5";
            BigDecimal score = new BigDecimal(scoreStr.substring(0,
                    Math.min(scoreStr.length(), 6)));
            return new SentimentResult(sentiment, score);
        } catch (Exception e) {
            log.error("Failed to parse sentiment response: {}", json);
            return SentimentResult.neutral();
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ClaudeResponse {
        private List<Content> content;

        @Data
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Content {
            private String text;
            private String type;
        }
    }

    @Getter
    @Setter
    public static class SentimentResult {
        private String sentiment;
        private BigDecimal score;

        public SentimentResult(String sentiment, BigDecimal score) {
            this.sentiment = sentiment;
            this.score = score;
        }

        public static SentimentResult neutral() {
            return new SentimentResult("NEUTRAL", new BigDecimal("0.5"));
        }
    }

    public String queryWithContext(String question, String context) {
    String prompt = """
            You are a financial analyst assistant. Answer the question based on the provided context.

            Context:
            %s

            Question: %s

            Answer concisely and accurately based on the context above.
            """.formatted(context, question);

    try {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", 500,
                "messages", List.of(
                        Map.of("role", "user", "content", prompt)
                )
        );

        ClaudeResponse response = WebClient.builder()
                .baseUrl(baseUrl)
                .build()
                .post()
                .uri("/v1/messages")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(ClaudeResponse.class)
                .block();

        if (response != null && response.getContent() != null
                && !response.getContent().isEmpty()) {
            return response.getContent().get(0).getText();
        }
    } catch (Exception e) {
        log.error("Claude RAG query failed: {}", e.getMessage());
    }
    return "Unable to answer the question based on the provided context.";
}
}