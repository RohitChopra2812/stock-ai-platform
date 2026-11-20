package com.stockai.stock_ai_platform.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import com.stockai.stock_ai_platform.client.ClaudeClient;
import com.stockai.stock_ai_platform.entity.NewsArticle;
import com.stockai.stock_ai_platform.event.NewsSentimentEvent;
import com.stockai.stock_ai_platform.repository.NewsArticleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsKafkaConsumer {

    private final NewsArticleRepository newsArticleRepository;
    private final ClaudeClient claudeClient;

    @KafkaListener(
            topics = "news-sentiment",
            groupId = "stockai-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeSentimentEvent(
            NewsSentimentEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {

        log.debug("Received sentiment event for article: {}", event.getArticleId());

        try {
            ClaudeClient.SentimentResult result = claudeClient.analyzeSentiment(
                    event.getHeadline(),
                    event.getDescription()
            );

            newsArticleRepository.findById(event.getArticleId()).ifPresent(article -> {
                article.setSentiment(NewsArticle.Sentiment.valueOf(result.getSentiment()));
                article.setSentimentScore(result.getScore());
                newsArticleRepository.save(article);
                log.info("Scored {} as {} ({}) for {}",
                        event.getArticleId(),
                        result.getSentiment(),
                        result.getScore(),
                        event.getSymbol());
            });
        } catch (Exception e) {
            log.error("Failed to process sentiment for article {}: {}",
                    event.getArticleId(), e.getMessage());
        }
    }
}