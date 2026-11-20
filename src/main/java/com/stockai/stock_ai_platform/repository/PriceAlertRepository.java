package com.stockai.stock_ai_platform.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stockai.stock_ai_platform.entity.PriceAlert;

public interface PriceAlertRepository extends JpaRepository<PriceAlert, Long> {

    @Query("SELECT a FROM PriceAlert a JOIN FETCH a.stock JOIN FETCH a.user WHERE a.user.email = :email")
    List<PriceAlert> findByUserEmail(@Param("email") String email);

    @Query("SELECT a FROM PriceAlert a JOIN FETCH a.stock JOIN FETCH a.user WHERE a.triggered = false")
    List<PriceAlert> findAllActiveAlerts();
}