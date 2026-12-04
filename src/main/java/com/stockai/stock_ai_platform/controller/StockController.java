package com.stockai.stock_ai_platform.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.PriceDto;
import com.stockai.stock_ai_platform.dto.StockDto;
import com.stockai.stock_ai_platform.dto.WatchlistDto;
import com.stockai.stock_ai_platform.dto.WatchlistRequest;
import com.stockai.stock_ai_platform.service.StockService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/stocks")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<StockDto>>> search(
            @RequestParam String q) {
        return ResponseEntity.ok(stockService.searchStocks(q));
    }

    @GetMapping("/{symbol}/price")
    public ResponseEntity<ApiResponse<PriceDto>> getPrice(
            @PathVariable String symbol) {
        return ResponseEntity.ok(stockService.getPrice(symbol));
    }

    @GetMapping("/{symbol}/history")
    public ResponseEntity<ApiResponse<List<PriceDto>>> getPriceHistory(
            @PathVariable String symbol) {
        return ResponseEntity.ok(stockService.getPriceHistory(symbol));
    }

    @PostMapping("/watchlist")
    public ResponseEntity<ApiResponse<WatchlistDto>> addToWatchlist(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody WatchlistRequest request) {
        return ResponseEntity.ok(stockService.addToWatchlist(userDetails.getUsername(), request));
    }

    @DeleteMapping("/watchlist/{symbol}")
    public ResponseEntity<ApiResponse<Void>> removeFromWatchlist(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String symbol) {
        return ResponseEntity.ok(stockService.removeFromWatchlist(userDetails.getUsername(), symbol));
    }

    @GetMapping("/watchlist")
    public ResponseEntity<ApiResponse<List<WatchlistDto>>> getWatchlist(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(stockService.getWatchlist(userDetails.getUsername()));
    }
}