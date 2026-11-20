package com.stockai.stock_ai_platform.service;

import com.stockai.stock_ai_platform.client.NewsApiClient;
import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.NewsDto;
import com.stockai.stock_ai_platform.dto.SentimentSummaryDto;
import com.stockai.stock_ai_platform.entity.NewsArticle;
import com.stockai.stock_ai_platform.entity.Stock;
import com.stockai.stock_ai_platform.event.NewsSentimentEvent;
import com.stockai.stock_ai_platform.repository.NewsArticleRepository;
import com.stockai.stock_ai_platform.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsService {

    private final NewsArticleRepository newsArticleRepository;
    private final StockRepository stockRepository;
    private final NewsApiClient newsApiClient;
    private final NewsKafkaProducer kafkaProducer;

    public ApiResponse<List<NewsDto>> fetchAndStoreNews(String symbol) {
        Stock stock = stockRepository.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Stock not found: " + symbol));

        List<NewsApiClient.NewsArticle> articles = newsApiClient.fetchNewsForSymbol(symbol);

        for (NewsApiClient.NewsArticle article : articles) {
            if (article.getUrl() != null && newsArticleRepository.existsByUrl(article.getUrl())) {
                continue;
            }

            NewsArticle saved = newsArticleRepository.save(NewsArticle.builder()
                    .stock(stock)
                    .headline(article.getTitle() != null ? article.getTitle() : "No title")
                    .description(article.getDescription())
                    .url(article.getUrl())
                    .source(article.getSource() != null ? article.getSource().getName() : null)
                    .publishedAt(article.getPublishedAtDateTime())
                    .build());

            kafkaProducer.sendForSentimentAnalysis(NewsSentimentEvent.builder()
                    .articleId(saved.getId())
                    .stockId(stock.getId())
                    .symbol(symbol.toUpperCase())
                    .headline(saved.getHeadline())
                    .description(saved.getDescription())
                    .publishedAt(saved.getPublishedAt())
                    .build());
        }

        List<NewsDto> result = newsArticleRepository
                .findTop10ByStockIdOrderByPublishedAtDesc(stock.getId())
                .stream().map(this::toNewsDto).toList();

        return ApiResponse.success(result);
    }

    public ApiResponse<SentimentSummaryDto> getSentimentSummary(String symbol) {
        Stock stock = stockRepository.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Stock not found: " + symbol));

        Long bullish = newsArticleRepository.countBullishByStockId(stock.getId());
        Long bearish = newsArticleRepository.countBearishByStockId(stock.getId());
        Long neutral = newsArticleRepository.countNeutralByStockId(stock.getId());
        Long total = bullish + bearish + neutral;

        String overall = "NEUTRAL";
        if (total > 0) {
            if (bullish > bearish && bullish > neutral) overall = "BULLISH";
            else if (bearish > bullish && bearish > neutral) overall = "BEARISH";
        }

        return ApiResponse.success(SentimentSummaryDto.builder()
                .symbol(symbol.toUpperCase())
                .bullish(bullish)
                .bearish(bearish)
                .neutral(neutral)
                .total(total)
                .overall(overall)
                .build());
    }

    private NewsDto toNewsDto(NewsArticle article) {
        return NewsDto.builder()
                .id(article.getId())
                .headline(article.getHeadline())
                .description(article.getDescription())
                .url(article.getUrl())
                .source(article.getSource())
                .sentiment(article.getSentiment() != null ? article.getSentiment().name() : null)
                .sentimentScore(article.getSentimentScore())
                .publishedAt(article.getPublishedAt())
                .build();
    }
}