# 台股投資組合管理系統

| 資料夾 | 內容 |
| --- | --- |
| `crawler/` | Python：建立 stocks 總表、增量更新 daily_prices |
| `stock-web/` | Java Spring Boot：個股查詢 API 與網頁 |
| `sql/` | 其他資料表的建表語法 |

## 第一次使用

1. 設定環境變數 `DB_PASSWORD`（你自己的 PostgreSQL 密碼），所有程式都從這裡讀密碼。
   - Windows PowerShell：`setx DB_PASSWORD "你的密碼"`，設定後重開終端機
   - macOS / Linux：在 `~/.zshrc` 或 `~/.bashrc` 加上 `export DB_PASSWORD=你的密碼`
2. 安裝 Python 套件：`pip install -r crawler/requirements.txt`
3. 建 stocks 總表：`cd crawler && python Java股票對照表.py`
4. 更新股價：`python Java_期末報告.py`（只更新某幾檔：`python Java_期末報告.py 2603 3711`）
5. 啟動網頁：`cd stock-web && mvn spring-boot:run`，打開 http://localhost:8080

資料庫名稱預設為 `Java`、帳號 `postgres`；不同時另設 `DB_URL`、`DB_USER`。
