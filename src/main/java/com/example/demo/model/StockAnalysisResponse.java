package com.example.demo.model;

public record StockAnalysisResponse(
    String stockId,
    String date,
    Double close,
    Double ma5,
    Double dailyReturnPct,
    Double twoSigmaPct,
    Boolean riskAlert
) {}
