package com.stockai.stock_ai_platform.client;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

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
public class NewsApiClient {

    @Value("${app.newsapi.api-key}")
    private String apiKey;

    @Value("${app.newsapi.base-url}")
    private String baseUrl;

    public List<NewsArticle> fetchNewsForSymbol(String symbol) {
        try {
            NewsApiResponse response = WebClient.builder()
                    .baseUrl(baseUrl)
                    .build()
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v2/everything")
                            .queryParam("q", symbol)
                            .queryParam("language", "en")
                            .queryParam("sortBy", "publishedAt")
                            .queryParam("pageSize", "10")
                            .queryParam("apiKey", apiKey)
                            .build())
                    .retrieve()
                    .bodyToMono(NewsApiResponse.class)
                    .block();

            if (response != null && response.getArticles() != null) {
                return response.getArticles();
            }
        } catch (Exception e) {
            log.error("Failed to fetch news for {}: {}", symbol, e.getMessage());
        }
        return Collections.emptyList();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsApiResponse {
        private String status;
        private List<NewsArticle> articles;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsArticle {
        private String title;
        private String description;
        private String url;

        @JsonProperty("publishedAt")
        private String publishedAt;

        private Source source;

        public LocalDateTime getPublishedAtDateTime() {
            if (publishedAt == null) return LocalDateTime.now();
            try {
                return LocalDateTime.parse(publishedAt,
                        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'"));
            } catch (Exception e) {
                return LocalDateTime.now();
            }
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Source {
        private String name;
    }
}