from FinMind.data import DataLoader
from sqlalchemy import create_engine, inspect, text
import pandas as pd
from datetime import datetime, timedelta
import os
import sys

# 用法：
#   python "Java 期末報告.py"            更新下面清單的 30 檔股票
#   python "Java 期末報告.py" 2603 3711  只更新指定股票（給 Java 的 ProcessBuilder 按需呼叫）
# 結束碼：0 = 全部成功，1 = 有股票更新失敗

# 1. 設定資料庫連線（密碼從環境變數讀取，不寫在程式裡）
# 有設定 DB_URL（雲端資料庫）就用它，沒有就連自己電腦的資料庫
DB_URL = os.environ.get("DB_URL") or f"postgresql://postgres:{os.environ['DB_PASSWORD']}@localhost:5432/Java"
engine = create_engine(DB_URL)
dl = DataLoader()

# 2. 建立熱門股票代碼清單
top_stocks = [
    "2330", "2308", "2454", "2317", "3711", "2383", "3037",
    "2345", "2881", "2382", "2882", "3017", "2412", "2891",
    "2303", "2360", "7769", "6669", "3653", "1303", "2368",
    "2885", "2408", "2327", "8046", "2887", "2886", "3443",
    "3665", "6505"
]
# 有帶參數就只更新指定的股票
targets = sys.argv[1:] or top_stocks

today = datetime.now().strftime('%Y-%m-%d')
failed = False

def scalar(sql, **params):
    """執行只回傳一個值的查詢（參數化，避免 SQL injection）"""
    with engine.connect() as conn:
        return conn.execute(text(sql), params).scalar()

# 3. 用迴圈檢查並增量抓取資料
for stock_id in targets:
    try:
        # 步驟 A：去資料庫查詢該股票目前已有的「最新日期 (MAX date)」
        # 第一次執行時資料表還不存在，直接從頭抓（to_sql 會自動建表）
        last_date = None
        if inspect(engine).has_table("daily_prices"):
            last_date = scalar("SELECT MAX(date) FROM daily_prices WHERE stock_id = :s", s=stock_id)

        if last_date is not None:
            db_last_date = pd.to_datetime(last_date)
            # 從資料庫最新日期的「隔天」開始抓，避免重複
            start_date = (db_last_date + timedelta(days=1)).strftime('%Y-%m-%d')
        else:
            # 如果資料庫完全沒這檔股票的資料，才從 2024-01-01 開始
            start_date = "2024-01-01"
            
        # 步驟 B：檢查計算出來的起始日是否已經達到今天
        if start_date >= today:
            stock_count = scalar("SELECT COUNT(*) FROM daily_prices WHERE stock_id = :s", s=stock_id)
            global_total = scalar("SELECT COUNT(*) FROM daily_prices")
            print(f"ℹ️ 股票 {stock_id} 已是最新 ({start_date})。該股筆數: {stock_count} 筆 | 📊 資料庫總筆數: {global_total} 筆")
            continue

        # 步驟 C：下載新資料並寫入
        print(f"🔄 正在更新股票 {stock_id}，抓取區間: {start_date} ~ {today}")
        df = dl.taiwan_stock_daily(stock_id=stock_id, start_date=start_date, end_date=today)
        
        if not df.empty:
            fetched_count = len(df)  # 計算這次抓到的筆數
            df.to_sql('daily_prices', engine, if_exists='append', index=False)
            
            stock_count = scalar("SELECT COUNT(*) FROM daily_prices WHERE stock_id = :s", s=stock_id)
            global_total = scalar("SELECT COUNT(*) FROM daily_prices")
            print(f"✅ 股票 {stock_id} 成功！本次新增 {fetched_count} 筆 | 該股累計: {stock_count} 筆 | 📊 資料庫總筆數: {global_total} 筆")
        else:
            print(f"⚠️ 股票 {stock_id} 在此區間無新資料（可能是假日或尚未收盤）。")
            
    except Exception as e:
        failed = True
        print(f"❌ 股票 {stock_id} 更新失敗，原因: {e}")

sys.exit(1 if failed else 0)
