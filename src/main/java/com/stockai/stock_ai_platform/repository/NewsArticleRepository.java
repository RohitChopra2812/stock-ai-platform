package com.stockai.stock_ai_platform.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.stockai.stock_ai_platform.entity.NewsArticle;

@Repository
public interface NewsArticleRepository extends JpaRepository<NewsArticle, Long> {

    List<NewsArticle> findTop10ByStockIdOrderByPublishedAtDesc(Long stockId);

    @Query("SELECT n FROM NewsArticle n WHERE n.stock.id = :stockId AND n.sentiment IS NOT NULL ORDER BY n.publishedAt DESC")
    List<NewsArticle> findSentimentByStockId(Long stockId);

    @Query("SELECT COUNT(n) FROM NewsArticle n WHERE n.stock.id = :stockId AND n.sentiment = 'BULLISH'")
    Long countBullishByStockId(Long stockId);

    @Query("SELECT COUNT(n) FROM NewsArticle n WHERE n.stock.id = :stockId AND n.sentiment = 'BEARISH'")
    Long countBearishByStockId(Long stockId);

    @Query("SELECT COUNT(n) FROM NewsArticle n WHERE n.stock.id = :stockId AND n.sentiment = 'NEUTRAL'")
    Long countNeutralByStockId(Long stockId);

    boolean existsByUrl(String url);
}