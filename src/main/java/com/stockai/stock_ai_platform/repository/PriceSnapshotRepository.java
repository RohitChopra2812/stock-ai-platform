package com.stockai.stock_ai_platform.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.stockai.stock_ai_platform.entity.PriceSnapshot;

@Repository
public interface PriceSnapshotRepository extends JpaRepository<PriceSnapshot, Long> {

    Optional<PriceSnapshot> findTopByStockIdOrderByFetchedAtDesc(Long stockId);

    List<PriceSnapshot> findByStockIdOrderByFetchedAtDesc(Long stockId);
}