package com.stockapp.model;

import java.util.List;

/** /api/prices 回傳給前端的 JSON 格式 */
public record PriceResponse(String stockId, String stockName, List<DailyPrice> prices) {
}
