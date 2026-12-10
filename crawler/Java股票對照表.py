from FinMind.data import DataLoader
from sqlalchemy import create_engine
import pandas as pd
import re
import os

# 1. 設定資料庫連線（密碼從環境變數讀取，不寫在程式裡）
# 有設定 DB_URL（雲端資料庫）就用它，沒有就連自己電腦的資料庫
DB_URL = os.environ.get("DB_URL") or f"postgresql://postgres:{os.environ['DB_PASSWORD']}@localhost:5432/Java"
engine = create_engine(DB_URL)
dl = DataLoader()

print("🔄 正在向 FinMind 下載股票總表並篩選欄位...")
df_info = dl.taiwan_stock_info()

if not df_info.empty:
    df_info = df_info.drop_duplicates(subset=['stock_id'])
    
    # 2. 定義過濾與分類邏輯
    def classify_stock(row):
        stock_id = str(row['stock_id']).strip()
        stock_name = str(row['stock_name']).strip()
        
        # 排除債券型 (B)、REITs (T)、權證
        if stock_id.endswith('B') or stock_id.endswith('T'):
            return None
        if any(kw in stock_name for kw in ['購', '售', '展']):
            return None
        if stock_id.startswith('91'): # 排除 TDR
            return None
            
        # 判定 A: 主流股票型 ETF
        if stock_id.startswith('00') and len(stock_id) <= 6:
            return 'ETF'
            
        # 排除興櫃 (Emerging)
        if 'type' in row and pd.notna(row['type']):
            stock_type = str(row['type'])
            if 'emerging' in stock_type.lower() or '興櫃' in stock_type:
                return None
                
        # 判定 B: 一般上市櫃普通股
        if re.match(r'^\d{4}$', stock_id):
            return '股票'
            
        return None

    # 3. 新增類別欄位並過濾
    df_info['category'] = df_info.apply(classify_stock, axis=1)
    clean_stocks_df = df_info.dropna(subset=['category']).copy()
    
    # 🌟 關鍵步驟：只選取你要的 3 個欄位
    final_stocks_df = clean_stocks_df[['stock_id', 'stock_name', 'category']]
    
    # 4. 覆蓋寫入資料庫 (if_exists='replace')
    final_stocks_df.to_sql('stocks', engine, if_exists='replace', index=False)
    
    print(f"✅ 完成！資料庫 `stocks` 現在只包含 3 個欄位 (stock_id, stock_name, category)，總計 {len(final_stocks_df)} 筆。")
else:
    print("❌ 無法取得資料。")
