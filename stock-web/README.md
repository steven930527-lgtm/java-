# stock-web：個股查詢（第一步）

輸入股票代碼 → Spring Boot 查 PostgreSQL 的 daily_prices → 網頁畫出 K 線圖與 MA5。

## 執行方式

1. 用 VS Code 開啟這個資料夾（需安裝 JDK 17 以上、Maven、Extension Pack for Java）。
2. 設定環境變數 `DB_PASSWORD` 為你的資料庫密碼（資料庫名稱或帳號不同時，另設 `DB_URL`、`DB_USER`）。
3. 在終端機執行：
   ```
   mvn spring-boot:run
   ```
   或在 VS Code 打開 `StockWebApplication.java`，按 main 上方的 Run。
4. 瀏覽器打開 http://localhost:8080 ，輸入 2330 按查詢。

## 檔案分層

| 檔案 | 層級 | 做什麼 |
| --- | --- | --- |
| `controller/PriceController.java` | Controller | 接收 `/api/prices` 請求，回傳 JSON |
| `service/PriceService.java` | Service | 防呆檢查（代碼格式、日期、查無資料） |
| `dao/PriceDao.java` | DAO | JdbcTemplate 查詢，SQL 視窗函數算 MA5 |
| `model/DailyPrice.java` | Model | 一天的股價資料 |
| `static/index.html` | 前端 | 查詢表單、K 線圖、近 5 日行情 |

## API

`GET /api/prices?stock=2330&from=2026-09-01&to=2026-12-10`

```json
{"stockId":"2330","prices":[{"date":"2026-12-10","open":1040.0,"high":1050.0,"low":1035.0,"close":1045.0,"volume":27997826,"ma5":1038.2}]}
```

錯誤時回傳 HTTP 400 或 404，內容為 `{"message":"錯誤說明"}`。

## 下一步（已支援輸入股票名稱，需先執行 crawler/Java股票對照表.py 建 stocks 總表）

- 在 `PriceService` 的「資料庫沒有資料」處，用 ProcessBuilder 觸發 Python 爬蟲，寫入後再查一次。
