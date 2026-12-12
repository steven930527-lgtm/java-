package com.stockapp.model;

/** stocks 總表的一列：代碼、名稱、類別（股票／ETF） */
public record Stock(String stockId, String stockName, String category) {
}
