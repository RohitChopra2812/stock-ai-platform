package com.stockai.stock_ai_platform.client;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class AlpacaClient {

    private final WebClient webClient;

    public AlpacaClient(
            @Value("${app.alpaca.api-key}") String apiKey,
            @Value("${app.alpaca.secret-key}") String secretKey,
            @Value("${app.alpaca.base-url}") String baseUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("APCA-API-KEY-ID", apiKey)
                .defaultHeader("APCA-API-SECRET-KEY", secretKey)
                .build();
    }

    public AlpacaBarResponse getLatestBar(String symbol) {
        try {
            return webClient
                    .get()
                    .uri("/v2/stocks/{symbol}/bars/latest", symbol)
                    .retrieve()
                    .bodyToMono(AlpacaBarResponse.class)
                    .block();
        } catch (Exception e) {
            log.error("Failed to fetch bar for {}: {}", symbol, e.getMessage());
        }
        return null;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AlpacaBarResponse {
        @JsonProperty("bar")
        private Bar bar;

        @JsonProperty("symbol")
        private String symbol;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Bar {
        @JsonProperty("c")
        private BigDecimal close;

        @JsonProperty("h")
        private BigDecimal high;

        @JsonProperty("l")
        private BigDecimal low;

        @JsonProperty("o")
        private BigDecimal open;

        @JsonProperty("v")
        private Long volume;
    }
}