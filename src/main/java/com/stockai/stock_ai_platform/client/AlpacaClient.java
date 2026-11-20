package com.stockai.stock_ai_platform.client;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlpacaClient {

    @Value("${app.alpaca.api-key}")
    private String apiKey;

    @Value("${app.alpaca.secret-key}")
    private String secretKey;

    @Value("${app.alpaca.base-url}")
    private String baseUrl;

    public BigDecimal getLatestPrice(String symbol) {
        try {
            AlpacaBarResponse response = WebClient.builder()
                    .baseUrl(baseUrl)
                    .build()
                    .get()
                    .uri("/v2/stocks/{symbol}/bars/latest", symbol)
                    .header("APCA-API-KEY-ID", apiKey)
                    .header("APCA-API-SECRET-KEY", secretKey)
                    .retrieve()
                    .bodyToMono(AlpacaBarResponse.class)
                    .block();

            if (response != null && response.getBar() != null) {
                return response.getBar().getClose();
            }
        } catch (Exception e) {
            log.error("Failed to fetch price for {}: {}", symbol, e.getMessage());
        }
        return BigDecimal.ZERO;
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