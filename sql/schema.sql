-- 由 Python 建立的資料表（參考用，欄位為 FinMind 原始命名）
--   stocks        ：crawler/Java股票對照表.py 建立（stock_id, stock_name, category）
--   daily_prices  ：crawler/Java_期末報告.py 建立

-- 建議：設定主鍵，避免爬蟲重跑時寫入重複資料
-- （若執行失敗，代表表內已有重複列，需先清除）
-- ALTER TABLE daily_prices ADD PRIMARY KEY (stock_id, date);

-- 自選股
CREATE TABLE IF NOT EXISTS watchlist (
    stock_id  TEXT PRIMARY KEY,
    added_at  TIMESTAMP NOT NULL DEFAULT now()
);

-- AI 預測結果（Python 寫入、Java 讀取）
CREATE TABLE IF NOT EXISTS ai_predictions (
    stock_id      TEXT        NOT NULL,
    predict_date  DATE        NOT NULL,
    model_name    VARCHAR(30) NOT NULL DEFAULT 'rf_v1',
    ai_signal     VARCHAR(12) NOT NULL,
    confidence    NUMERIC(5,4) NOT NULL CHECK (confidence BETWEEN 0 AND 1),
    cluster_label VARCHAR(20),
    created_at    TIMESTAMP   NOT NULL DEFAULT now(),
    PRIMARY KEY (stock_id, predict_date, model_name)
);
