package com.stockai.stock_ai_platform.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.AlertDto;
import com.stockai.stock_ai_platform.dto.AlertRequest;
import com.stockai.stock_ai_platform.entity.PriceAlert;
import com.stockai.stock_ai_platform.entity.Stock;
import com.stockai.stock_ai_platform.entity.User;
import com.stockai.stock_ai_platform.repository.PriceAlertRepository;
import com.stockai.stock_ai_platform.repository.StockRepository;
import com.stockai.stock_ai_platform.repository.UserRepository;

@Service
public class AlertService {

    private final PriceAlertRepository alertRepository;
    private final StockRepository stockRepository;
    private final UserRepository userRepository;

    public AlertService(PriceAlertRepository alertRepository,
                        StockRepository stockRepository,
                        UserRepository userRepository) {
        this.alertRepository = alertRepository;
        this.stockRepository = stockRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ApiResponse<AlertDto> createAlert(String email, AlertRequest request) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("User not found"));

        Stock stock = stockRepository.findBySymbol(request.symbol().toUpperCase())
            .orElseThrow(() -> new RuntimeException("Stock not found: " + request.symbol()));

        String condition = request.condition().toUpperCase();
        if (!condition.equals("ABOVE") && !condition.equals("BELOW")) {
            throw new RuntimeException("Condition must be ABOVE or BELOW");
        }

        PriceAlert alert = new PriceAlert();
        alert.setUser(user);
        alert.setStock(stock);
        alert.setSymbol(stock.getSymbol());
        alert.setTargetPrice(request.targetPrice());
        alert.setCondition(condition);

        alertRepository.save(alert);
        return ApiResponse.success("Alert created", toDto(alert));
    }

    public ApiResponse<List<AlertDto>> getAlerts(String email) {
        List<AlertDto> alerts = alertRepository.findByUserEmail(email)
            .stream().map(this::toDto).toList();
        return ApiResponse.success("Alerts fetched", alerts);
    }

    @Transactional
    public ApiResponse<Void> deleteAlert(String email, Long alertId) {
        PriceAlert alert = alertRepository.findById(alertId)
            .orElseThrow(() -> new RuntimeException("Alert not found"));

        if (!alert.getUser().getEmail().equals(email)) {
            throw new RuntimeException("Access denied");
        }

        alertRepository.delete(alert);
        return ApiResponse.success("Alert deleted", null);
    }

    private AlertDto toDto(PriceAlert alert) {
        return new AlertDto(
            alert.getId(),
            alert.getSymbol(),
            alert.getTargetPrice(),
            alert.getCondition(),
            alert.isTriggered(),
            alert.getTriggeredAt(),
            alert.getCreatedAt()
        );
    }
}