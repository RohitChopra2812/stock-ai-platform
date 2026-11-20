package com.stockai.stock_ai_platform.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.stockai.stock_ai_platform.entity.Watchlist;

@Repository
public interface WatchlistRepository extends JpaRepository<Watchlist, Long> {

    @Query("SELECT w FROM Watchlist w JOIN FETCH w.stock WHERE w.user.id = :userId")
    List<Watchlist> findByUserId(Long userId);

    @Query("SELECT w FROM Watchlist w JOIN FETCH w.stock WHERE w.user.id = :userId AND w.stock.id = :stockId")
    Optional<Watchlist> findByUserIdAndStockId(Long userId, Long stockId);

    boolean existsByUserIdAndStockId(Long userId, Long stockId);

    void deleteByUserIdAndStockId(Long userId, Long stockId);
}