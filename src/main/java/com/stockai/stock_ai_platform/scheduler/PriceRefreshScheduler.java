package com.stockai.stock_ai_platform.scheduler;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.stockai.stock_ai_platform.client.AlpacaClient;
import com.stockai.stock_ai_platform.dto.PriceDto;
import com.stockai.stock_ai_platform.entity.PriceSnapshot;
import com.stockai.stock_ai_platform.entity.Stock;
import com.stockai.stock_ai_platform.repository.PriceSnapshotRepository;
import com.stockai.stock_ai_platform.repository.StockRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class PriceRefreshScheduler {

    private final StockRepository stockRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final AlpacaClient alpacaClient;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String PRICE_CACHE_KEY = "price:";
    private static final int CACHE_TTL_MINUTES = 15;

    @Scheduled(fixedRateString = "${app.scheduler.price-refresh-ms:900000}")
public void refreshAllPrices() {
    List<Stock> stocks = stockRepository.findAll();

    if (stocks.isEmpty()) {
        log.debug("No stocks to refresh");
        return;
    }

    log.info("Refreshing prices for {} stocks", stocks.size());

    for (Stock stock : stocks) {
        try {
            AlpacaClient.AlpacaBarResponse bar = alpacaClient.getLatestBar(stock.getSymbol());
            if (bar == null || bar.getBar() == null) continue;

            BigDecimal price = bar.getBar().getClose();

            if (price.compareTo(BigDecimal.ZERO) > 0) {
                LocalDateTime now = LocalDateTime.now();

                PriceSnapshot snapshot = PriceSnapshot.builder()
                        .stock(stock)
                        .price(price)
                        .fetchedAt(now)
                        .build();
                priceSnapshotRepository.save(snapshot);

                PriceDto priceDto = PriceDto.builder()
                        .symbol(stock.getSymbol())
                        .name(stock.getName())
                        .price(price)
                        .fetchedAt(now)
                        .cached(false)
                        .build();

                redisTemplate.opsForValue().set(
                        PRICE_CACHE_KEY + stock.getSymbol(),
                        priceDto,
                        Duration.ofMinutes(CACHE_TTL_MINUTES)
                );

                log.debug("Refreshed price for {}: {}", stock.getSymbol(), price);
            }
        } catch (Exception e) {
            log.error("Failed to refresh price for {}: {}", stock.getSymbol(), e.getMessage());
        }
    }

    log.info("Price refresh completed for {} stocks", stocks.size());
}
}