package com.example.demo.model;

public record AdviceResponse(
    String stockId,
    String date,
    Double close,
    Double ma5,
    Double dailyReturnPct,
    Double twoSigmaPct,
    Boolean riskAlert,
    String signal,
    String adviceSummary,
    String adviceSource,
    String disclaimer
) {}