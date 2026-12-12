package com.example.demo.repository;

import com.example.demo.model.RiskAlertResponse;
import com.example.demo.model.StockAnalysisResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;


@Repository
public class AnalysisRepository {

    private final JdbcTemplate jdbcTemplate;

    public AnalysisRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<StockAnalysisResponse> findRecentAnalysis(String stockId, int limit) {
        String sql = """
            WITH ordered_prices AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    LAG(close, 1) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                    ) AS prev_close,
                    AVG(close) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                        ROWS BETWEEN 4 PRECEDING AND CURRENT ROW
                    ) AS ma5
                FROM daily_prices
                WHERE stock_id = ?
            ),
            calc_returns AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ma5,
                    CASE
                        WHEN prev_close IS NULL OR prev_close = 0 THEN NULL
                        ELSE (close - prev_close) / prev_close
                    END AS daily_return
                FROM ordered_prices
            ),
            calc_vol AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ma5,
                    daily_return,
                    CASE
                        WHEN COUNT(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        ) >= 20
                        THEN STDDEV_SAMP(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        )
                        ELSE NULL
                    END AS vol_20d
                FROM calc_returns
            )
            SELECT
                stock_id,
                date,
                close,
                ROUND(ma5::numeric, 4) AS ma5,
                ROUND((daily_return * 100)::numeric, 4) AS daily_return_pct,
                ROUND((2.0 * vol_20d * 100)::numeric, 4) AS two_sigma_pct,
                CASE
                    WHEN daily_return IS NOT NULL
                     AND vol_20d IS NOT NULL
                     AND daily_return < (-2.0 * vol_20d)
                    THEN TRUE
                    ELSE FALSE
                END AS risk_alert
            FROM calc_vol
            ORDER BY date DESC
            LIMIT ?
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapRow(rs), stockId, limit);
    }

    public List<StockAnalysisResponse> findAllInRangeForMetrics(String stockId, String startDate, String endDate) {
        String sql = """
            WITH ordered_prices AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    LAG(close, 1) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                    ) AS prev_close,
                    AVG(close) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                        ROWS BETWEEN 4 PRECEDING AND CURRENT ROW
                    ) AS ma5
                FROM daily_prices
                WHERE stock_id = ?
                  AND date <= ?
            ),
            calc_returns AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ma5,
                    CASE
                        WHEN prev_close IS NULL OR prev_close = 0 THEN NULL
                        ELSE (close - prev_close) / prev_close
                    END AS daily_return
                FROM ordered_prices
            ),
            calc_vol AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ma5,
                    daily_return,
                    CASE
                        WHEN COUNT(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        ) >= 20
                        THEN STDDEV_SAMP(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        )
                        ELSE NULL
                    END AS vol_20d
                FROM calc_returns
            )
            SELECT
                stock_id,
                date,
                close,
                ROUND(ma5::numeric, 4) AS ma5,
                ROUND((daily_return * 100)::numeric, 4) AS daily_return_pct,
                ROUND((2.0 * vol_20d * 100)::numeric, 4) AS two_sigma_pct,
                CASE
                    WHEN daily_return IS NOT NULL
                     AND vol_20d IS NOT NULL
                     AND daily_return < (-2.0 * vol_20d)
                    THEN TRUE
                    ELSE FALSE
                END AS risk_alert
            FROM calc_vol
            WHERE date >= ?
            ORDER BY date ASC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapRow(rs), stockId, endDate, startDate);
    }

    public StockAnalysisResponse findLatestAnalysis(String stockId) {
        String sql = """
            WITH ordered_prices AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    LAG(close, 1) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                    ) AS prev_close,
                    AVG(close) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                        ROWS BETWEEN 4 PRECEDING AND CURRENT ROW
                    ) AS ma5
                FROM daily_prices
                WHERE stock_id = ?
            ),
            calc_returns AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ma5,
                    CASE
                        WHEN prev_close IS NULL OR prev_close = 0 THEN NULL
                        ELSE (close - prev_close) / prev_close
                    END AS daily_return
                FROM ordered_prices
            ),
            calc_vol AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ma5,
                    daily_return,
                    CASE
                        WHEN COUNT(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        ) >= 20
                        THEN STDDEV_SAMP(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        )
                        ELSE NULL
                    END AS vol_20d
                FROM calc_returns
            )
            SELECT
                stock_id,
                date,
                close,
                ROUND(ma5::numeric, 4) AS ma5,
                ROUND((daily_return * 100)::numeric, 4) AS daily_return_pct,
                ROUND((2.0 * vol_20d * 100)::numeric, 4) AS two_sigma_pct,
                CASE
                    WHEN daily_return IS NOT NULL
                     AND vol_20d IS NOT NULL
                     AND daily_return < (-2.0 * vol_20d)
                    THEN TRUE
                    ELSE FALSE
                END AS risk_alert
            FROM calc_vol
            ORDER BY date DESC
            LIMIT 1
            """;

        List<StockAnalysisResponse> list = jdbcTemplate.query(
            sql,
            (rs, rowNum) -> mapRow(rs),
            stockId
        );
        return list.isEmpty() ? null : list.get(0);
    }

    public List<RiskAlertResponse> findLatestRiskAlerts() {
        String sql = """
            WITH ordered_prices AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    LAG(close, 1) OVER (
                        PARTITION BY stock_id
                        ORDER BY date
                    ) AS prev_close
                FROM daily_prices
            ),
            calc_returns AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    CASE
                        WHEN prev_close IS NULL OR prev_close = 0 THEN NULL
                        ELSE (close - prev_close) / prev_close
                    END AS daily_return
                FROM ordered_prices
            ),
            calc_vol AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    daily_return,
                    CASE
                        WHEN COUNT(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        ) >= 20
                        THEN STDDEV_SAMP(daily_return) OVER (
                            PARTITION BY stock_id
                            ORDER BY date
                            ROWS BETWEEN 20 PRECEDING AND 1 PRECEDING
                        )
                        ELSE NULL
                    END AS vol_20d
                FROM calc_returns
            ),
            ranked_latest AS (
                SELECT
                    stock_id,
                    date,
                    close,
                    ROUND((daily_return * 100)::numeric, 4) AS daily_return_pct,
                    ROUND((2.0 * vol_20d * 100)::numeric, 4) AS two_sigma_pct,
                    CASE
                        WHEN daily_return IS NOT NULL
                         AND vol_20d IS NOT NULL
                         AND daily_return < (-2.0 * vol_20d)
                        THEN TRUE
                        ELSE FALSE
                    END AS risk_alert,
                    ROW_NUMBER() OVER (
                        PARTITION BY stock_id
                        ORDER BY date DESC
                    ) AS rn
                FROM calc_vol
            )
            SELECT
                stock_id,
                date,
                close,
                daily_return_pct,
                two_sigma_pct,
                risk_alert
            FROM ranked_latest
            WHERE rn = 1
              AND risk_alert = TRUE
            ORDER BY daily_return_pct ASC, stock_id ASC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new RiskAlertResponse(
            rs.getString("stock_id"),
            rs.getString("date"),
            getDouble(rs, "close"),
            getDouble(rs, "daily_return_pct"),
            getDouble(rs, "two_sigma_pct"),
            rs.getBoolean("risk_alert")
        ));
    }

    private StockAnalysisResponse mapRow(ResultSet rs) throws SQLException {
        return new StockAnalysisResponse(
            rs.getString("stock_id"),
            rs.getString("date"),
            getDouble(rs, "close"),
            getDouble(rs, "ma5"),
            getDouble(rs, "daily_return_pct"),
            getDouble(rs, "two_sigma_pct"),
            rs.getBoolean("risk_alert")
        );
    }

    private Double getDouble(ResultSet rs, String columnLabel) throws SQLException {
        java.math.BigDecimal value = rs.getBigDecimal(columnLabel);
        return value != null ? value.doubleValue() : null;
    }
}
