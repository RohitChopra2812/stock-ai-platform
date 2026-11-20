
CREATE TABLE news_articles (
    id BIGSERIAL PRIMARY KEY,
    stock_id BIGINT REFERENCES stocks(id) ON DELETE SET NULL,
    headline VARCHAR(500) NOT NULL,
    description TEXT,
    url VARCHAR(1000),
    source VARCHAR(255),
    sentiment VARCHAR(20),
    sentiment_score DECIMAL(5,4),
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_news_stock_id ON news_articles(stock_id);
CREATE INDEX idx_news_published_at ON news_articles(published_at);
CREATE INDEX idx_news_sentiment ON news_articles(sentiment);