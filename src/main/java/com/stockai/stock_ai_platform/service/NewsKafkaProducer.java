package com.stockai.stock_ai_platform.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.stockai.stock_ai_platform.event.NewsSentimentEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsKafkaProducer {

    private static final String TOPIC = "news-sentiment";

    private final KafkaTemplate<String, NewsSentimentEvent> kafkaTemplate;

    public void sendForSentimentAnalysis(NewsSentimentEvent event) {
        kafkaTemplate.send(TOPIC, event.getSymbol(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send event for {}: {}", event.getSymbol(), ex.getMessage());
                    } else {
                        log.debug("Sent sentiment event for article: {}", event.getArticleId());
                    }
                });
    }
}
