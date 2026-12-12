package com.stockapp.model;

/**
 * 一天的股價資料，對應 daily_prices 的一列。
 * high、low 對應資料表的 max、min 欄位；ma5 由 SQL 視窗函數算出。
 */
public record DailyPrice(
        String date,
        double open,
        double high,
        double low,
        double close,
        long volume,
        Double ma5) {
}
