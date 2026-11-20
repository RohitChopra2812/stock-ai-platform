package com.stockai.stock_ai_platform.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.stockai.stock_ai_platform.entity.Stock;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {

    Optional<Stock> findBySymbol(String symbol);

    List<Stock> findBySymbolContainingIgnoreCaseOrNameContainingIgnoreCase(String symbol, String name);

    boolean existsBySymbol(String symbol);
}
