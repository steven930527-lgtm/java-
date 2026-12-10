package com.stockapp.service;

import com.stockapp.dao.PriceDao;
import com.stockapp.dao.StockDao;
import com.stockapp.model.DailyPrice;
import com.stockapp.model.PriceResponse;
import com.stockapp.model.Stock;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** 商業邏輯層：防呆檢查 → 名稱轉代碼 → 查股價 */
@Service
public class PriceService {

    private final StockDao stockDao;
    private final PriceDao priceDao;

    public PriceService(StockDao stockDao, PriceDao priceDao) {
        this.stockDao = stockDao;
        this.priceDao = priceDao;
    }

    public PriceResponse getPrices(String input, String from, String to) {
        if (input == null || input.isBlank()) {
            throw new BadRequestException("請輸入股票名稱或代碼");
        }
        LocalDate f = parse(from, "起始日期");
        LocalDate t = parse(to, "結束日期");
        if (f.isAfter(t)) {
            throw new BadRequestException("起始日期不能晚於結束日期");
        }
        // 1. 查 stocks 總表：名稱轉代碼
        Stock stock = stockDao.find(input.trim())
                .orElseThrow(() -> new NotFoundException("查無「" + input.trim() + "」，請確認名稱或代碼"));
        // 2. 查 daily_prices
        if (!priceDao.exists(stock.stockId())) {
            // 下一步：在這裡用 ProcessBuilder 執行 crawler/Java_期末報告.py <代碼>，寫入後再查一次
            throw new NotFoundException("資料庫還沒有 " + stock.stockName() + " 的股價資料");
        }
        List<DailyPrice> prices = priceDao.findPrices(stock.stockId(), f.toString(), t.toString());
        if (prices.isEmpty()) {
            throw new NotFoundException("這段期間沒有交易資料，可能是休市或尚未更新");
        }
        return new PriceResponse(stock.stockId(), stock.stockName(), prices);
    }

    private LocalDate parse(String s, String label) {
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BadRequestException(label + "格式錯誤，請用 yyyy-MM-dd");
        }
    }

    public static class BadRequestException extends RuntimeException {
        public BadRequestException(String m) { super(m); }
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String m) { super(m); }
    }
}
