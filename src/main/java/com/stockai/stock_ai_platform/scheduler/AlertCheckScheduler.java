package com.stockai.stock_ai_platform.scheduler;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.stockai.stock_ai_platform.dto.PriceDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.stockai.stock_ai_platform.entity.PriceAlert;
import com.stockai.stock_ai_platform.repository.PriceAlertRepository;

@Component
public class AlertCheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(AlertCheckScheduler.class);
    private static final String PRICE_CACHE_KEY = "price:";

    private final PriceAlertRepository alertRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public AlertCheckScheduler(PriceAlertRepository alertRepository,
                               RedisTemplate<String, Object> redisTemplate) {
        this.alertRepository = alertRepository;
        this.redisTemplate = redisTemplate;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void checkAlerts() {
        List<PriceAlert> activeAlerts = alertRepository.findAllActiveAlerts();
        if (activeAlerts.isEmpty()) return;

        log.debug("Checking {} active alerts", activeAlerts.size());

        for (PriceAlert alert : activeAlerts) {
            try {
                Object cached = redisTemplate.opsForValue().get(PRICE_CACHE_KEY + alert.getSymbol());
                log.debug("Cache value for {}: {} (type: {})", alert.getSymbol(), cached, cached != null ? cached.getClass().getName() : "null");
                if (cached == null) continue;

                BigDecimal currentPrice = extractPrice(cached);
                log.debug("Extracted price for {}: {}", alert.getSymbol(), currentPrice);
                if (currentPrice == null) continue;

                boolean triggered = switch (alert.getCondition()) {
                    case "ABOVE" -> currentPrice.compareTo(alert.getTargetPrice()) >= 0;
                    case "BELOW" -> currentPrice.compareTo(alert.getTargetPrice()) <= 0;
                    default -> false;
                };

                if (triggered) {
                    alert.setTriggered(true);
                    alert.setTriggeredAt(LocalDateTime.now());
                    alertRepository.save(alert);
                    log.info("Alert triggered! {} {} {} (current: {})",
                        alert.getSymbol(), alert.getCondition(),
                        alert.getTargetPrice(), currentPrice);
                }
            } catch (Exception e) {
                log.error("Error checking alert {}: {}", alert.getId(), e.getMessage());
            }
        }
    }

    private BigDecimal extractPrice(Object cached) {
        try {
            if (cached instanceof PriceDto dto) {
                return dto.getPrice();
            }
            if (cached instanceof java.util.LinkedHashMap<?, ?> map) {
                Object price = map.get("price");
                if (price != null) return new BigDecimal(price.toString());
            }
        } catch (Exception e) {
            log.error("Failed to extract price from cache: {}", e.getMessage());
        }
        return null;
    }
}