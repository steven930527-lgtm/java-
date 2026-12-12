package com.stockapp.dao;

import com.stockapp.model.Stock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** 查詢 stocks 總表：把使用者輸入的名稱或代碼轉成股票 */
@Repository
public class StockDao {

    private final JdbcTemplate jdbc;

    public StockDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 輸入可以是代碼（2330）或名稱（台積電） */
    public Optional<Stock> find(String input) {
        List<Stock> list = jdbc.query(
                "SELECT stock_id, stock_name, category FROM stocks WHERE stock_id = ? OR stock_name = ? LIMIT 1",
                (rs, i) -> new Stock(rs.getString("stock_id"), rs.getString("stock_name"), rs.getString("category")),
                input, input);
        return list.stream().findFirst();
    }
}
