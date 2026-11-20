package com.stockai.stock_ai_platform.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.NewsDto;
import com.stockai.stock_ai_platform.dto.SentimentSummaryDto;
import com.stockai.stock_ai_platform.service.NewsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/stocks")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;

    @GetMapping("/{symbol}/news")
    public ResponseEntity<ApiResponse<List<NewsDto>>> getNews(
            @PathVariable String symbol) {
        return ResponseEntity.ok(newsService.fetchAndStoreNews(symbol));
    }

    @GetMapping("/{symbol}/sentiment")
    public ResponseEntity<ApiResponse<SentimentSummaryDto>> getSentiment(
            @PathVariable String symbol) {
        return ResponseEntity.ok(newsService.getSentimentSummary(symbol));
    }
}