CREATE TABLE stocks (
    id BIGSERIAL PRIMARY KEY,
    symbol VARCHAR(10) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    sector VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE watchlist (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    stock_id BIGINT NOT NULL REFERENCES stocks(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(user_id, stock_id)
);

CREATE TABLE price_snapshots (
    id BIGSERIAL PRIMARY KEY,
    stock_id BIGINT NOT NULL REFERENCES stocks(id) ON DELETE CASCADE,
    price DECIMAL(10,2) NOT NULL,
    volume BIGINT,
    fetched_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_price_snapshots_stock_id ON price_snapshots(stock_id);
CREATE INDEX idx_price_snapshots_fetched_at ON price_snapshots(fetched_at);
CREATE INDEX idx_watchlist_user_id ON watchlist(user_id);