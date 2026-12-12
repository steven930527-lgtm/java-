package com.stockapp.dao;

import com.stockapp.model.DailyPrice;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 資料存取層：只負責跟 PostgreSQL 溝通。
 * 欄位名稱照 pgAdmin 裡 daily_prices 的實際名稱（FinMind 原始命名）。
 */
@Repository
public class PriceDao {

    private final JdbcTemplate jdbc;

    public PriceDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 這檔股票在資料庫裡有沒有資料 */
    public boolean exists(String stockId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM daily_prices WHERE stock_id = ?", Integer.class, stockId);
        return n != null && n > 0;
    }

    /**
     * 查詢日期區間內的股價，並用視窗函數算 MA5。
     * 先在完整資料上算 MA5、再篩日期，區間開頭的 MA5 才不會少算前幾天。
     * date 欄位目前是 text，格式為 yyyy-MM-dd，所以可以直接比大小。
     */
    public List<DailyPrice> findPrices(String stockId, String from, String to) {
        String sql = """
            SELECT * FROM (
              SELECT date, open, max, min, close, "Trading_Volume" AS volume,
                     AVG(close) OVER w AS ma5,
                     COUNT(*)   OVER w AS n
              FROM daily_prices
              WHERE stock_id = ?
              WINDOW w AS (ORDER BY date ROWS BETWEEN 4 PRECEDING AND CURRENT ROW)
            ) t
            WHERE date BETWEEN ? AND ?
            ORDER BY date
            """;
        return jdbc.query(sql, (rs, i) -> new DailyPrice(
                rs.getString("date"),
                rs.getDouble("open"),
                rs.getDouble("max"),
                rs.getDouble("min"),
                rs.getDouble("close"),
                rs.getLong("volume"),
                rs.getInt("n") == 5 ? rs.getDouble("ma5") : null   // 不足 5 天不顯示 MA5
        ), stockId, from, to);
    }
}
