package com.stockai.stock_ai_platform.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stockai.stock_ai_platform.client.AlpacaClient;
import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.PriceDto;
import com.stockai.stock_ai_platform.dto.StockDto;
import com.stockai.stock_ai_platform.dto.WatchlistDto;
import com.stockai.stock_ai_platform.dto.WatchlistRequest;
import com.stockai.stock_ai_platform.entity.PriceSnapshot;
import com.stockai.stock_ai_platform.entity.Stock;
import com.stockai.stock_ai_platform.entity.User;
import com.stockai.stock_ai_platform.entity.Watchlist;
import com.stockai.stock_ai_platform.repository.PriceSnapshotRepository;
import com.stockai.stock_ai_platform.repository.StockRepository;
import com.stockai.stock_ai_platform.repository.UserRepository;
import com.stockai.stock_ai_platform.repository.WatchlistRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {

    private final StockRepository stockRepository;
    private final WatchlistRepository watchlistRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final UserRepository userRepository;
    private final AlpacaClient alpacaClient;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String PRICE_CACHE_KEY = "price:";
    private static final int CACHE_TTL_MINUTES = 15;

    public ApiResponse<List<StockDto>> searchStocks(String query) {
        List<Stock> stocks = stockRepository
                .findBySymbolContainingIgnoreCaseOrNameContainingIgnoreCase(query, query);
        List<StockDto> result = stocks.stream().map(this::toStockDto).toList();
        return ApiResponse.success(result);
    }

    public ApiResponse<PriceDto> getPrice(String symbol) {
        String cacheKey = PRICE_CACHE_KEY + symbol.toUpperCase();

        PriceDto cached = (PriceDto) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            cached.setCached(true);
            log.debug("Cache hit for {}", symbol);
            return ApiResponse.success(cached);
        }

        Stock stock = stockRepository.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Stock not found: " + symbol));

        AlpacaClient.AlpacaBarResponse bar = alpacaClient.getLatestBar(symbol.toUpperCase());
        if(bar==null || bar.getBar() == null) throw new RuntimeException("Failed to fetch latest bar for: " + symbol);
        BigDecimal price = bar.getBar().getClose();


        PriceSnapshot snapshot = PriceSnapshot.builder()
                .stock(stock)
                .price(price)
                .fetchedAt(LocalDateTime.now())
                .build();
        priceSnapshotRepository.save(snapshot);

        PriceDto priceDto = PriceDto.builder()
                .symbol(stock.getSymbol())
                .name(stock.getName())
                .price(price)
                .fetchedAt(snapshot.getFetchedAt())
                .cached(false)
                .build();

        redisTemplate.opsForValue().set(cacheKey, priceDto, Duration.ofMinutes(CACHE_TTL_MINUTES));

        return ApiResponse.success(priceDto);
    }

    @Transactional
    public ApiResponse<WatchlistDto> addToWatchlist(String email, WatchlistRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Stock stock = stockRepository.findBySymbol(request.getSymbol().toUpperCase())
                .orElseGet(() -> stockRepository.save(Stock.builder()
                        .symbol(request.getSymbol().toUpperCase())
                        .name(request.getName() != null ? request.getName() : request.getSymbol())
                        .sector(request.getSector())
                        .build()));

        if (watchlistRepository.existsByUserIdAndStockId(user.getId(), stock.getId())) {
            return ApiResponse.error("Stock already in watchlist");
        }

        Watchlist watchlist = Watchlist.builder()
                .user(user)
                .stock(stock)
                .build();
        watchlistRepository.save(watchlist);

        return ApiResponse.success("Stock added to watchlist", toWatchlistDto(watchlist));
    }

    @Transactional
    public ApiResponse<Void> removeFromWatchlist(String email, String symbol) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Stock stock = stockRepository.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Stock not found: " + symbol));

        watchlistRepository.deleteByUserIdAndStockId(user.getId(), stock.getId());
        return ApiResponse.success("Stock removed from watchlist", null);
    }

    public ApiResponse<List<PriceDto>> getPriceHistory(String symbol) {
        Stock stock = stockRepository.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new RuntimeException("Stock not found: " + symbol));

        List<PriceDto> history = priceSnapshotRepository
                .findByStockIdOrderByFetchedAtDesc(stock.getId())
                .stream()
                .map(s -> PriceDto.builder()
                        .symbol(stock.getSymbol())
                        .name(stock.getName())
                        .price(s.getPrice())
                        .fetchedAt(s.getFetchedAt())
                        .cached(false)
                        .build())
                .toList();

        return ApiResponse.success(history);
    }

    public ApiResponse<List<WatchlistDto>> getWatchlist(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<WatchlistDto> result = watchlistRepository.findByUserId(user.getId())
                .stream().map(this::toWatchlistDto).toList();

        return ApiResponse.success(result);
    }

    private StockDto toStockDto(Stock stock) {
        return StockDto.builder()
                .id(stock.getId())
                .symbol(stock.getSymbol())
                .name(stock.getName())
                .sector(stock.getSector())
                .createdAt(stock.getCreatedAt())
                .build();
    }

    private WatchlistDto toWatchlistDto(Watchlist watchlist) {
        return WatchlistDto.builder()
                .id(watchlist.getId())
                .stock(toStockDto(watchlist.getStock()))
                .addedAt(watchlist.getCreatedAt())
                .build();
    }
}