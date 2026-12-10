from FinMind.data import DataLoader
from sqlalchemy import create_engine
import pandas as pd
from datetime import datetime, timedelta

# 1. 設定資料庫連線
DB_URL = "postgresql://postgres:j04090409@localhost:5432/Java"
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

today = datetime.now().strftime('%Y-%m-%d')

# 3. 用迴圈檢查並增量抓取資料
for stock_id in top_stocks:
    try:
        # 步驟 A：去資料庫查詢該股票目前已有的「最新日期 (MAX date)」
        query = f"SELECT MAX(date) FROM daily_prices WHERE stock_id = '{stock_id}'"
        last_date_df = pd.read_sql(query, engine)
        
        if not last_date_df.empty and last_date_df.iloc[0, 0] is not None:
            db_last_date = pd.to_datetime(last_date_df.iloc[0, 0])
            # 從資料庫最新日期的「隔天」開始抓，避免重複
            start_date = (db_last_date + timedelta(days=1)).strftime('%Y-%m-%d')
        else:
            # 如果資料庫完全沒這檔股票的資料，才從 2024-01-01 開始
            start_date = "2024-01-01"
            
        # 步驟 B：檢查計算出來的起始日是否已經達到今天
        if start_date >= today:
            # 查詢該股票筆數
            count_query = f"SELECT COUNT(*) FROM daily_prices WHERE stock_id = '{stock_id}'"
            stock_count = pd.read_sql(count_query, engine).iloc[0, 0]
            
            # 查詢整個資料庫 daily_prices 表格的總筆數
            total_query = "SELECT COUNT(*) FROM daily_prices"
            global_total = pd.read_sql(total_query, engine).iloc[0, 0]
            
            print(f"ℹ️ 股票 {stock_id} 已是最新 ({start_date})。該股筆數: {stock_count} 筆 | 📊 資料庫總筆數: {global_total} 筆")
            continue

        # 步驟 C：下載新資料並寫入
        print(f"🔄 正在更新股票 {stock_id}，抓取區間: {start_date} ~ {today}")
        df = dl.taiwan_stock_daily(stock_id=stock_id, start_date=start_date, end_date=today)
        
        if not df.empty:
            fetched_count = len(df)  # 計算這次抓到的筆數
            df.to_sql('daily_prices', engine, if_exists='append', index=False)
            
            # 寫入後，查詢該股票筆數
            count_query = f"SELECT COUNT(*) FROM daily_prices WHERE stock_id = '{stock_id}'"
            stock_count = pd.read_sql(count_query, engine).iloc[0, 0]
            
            # 查詢整個資料庫 daily_prices 表格的總筆數
            total_query = "SELECT COUNT(*) FROM daily_prices"
            global_total = pd.read_sql(total_query, engine).iloc[0, 0]
            
            print(f"✅ 股票 {stock_id} 成功！本次新增 {fetched_count} 筆 | 該股累計: {stock_count} 筆 | 📊 資料庫總筆數: {global_total} 筆")
        else:
            print(f"⚠️ 股票 {stock_id} 在此區間無新資料（可能是假日或尚未收盤）。")
            
    except Exception as e:
        print(f"❌ 股票 {stock_id} 更新失敗，原因: {e}")
