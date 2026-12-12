package com.example.demo.model;

public record RiskAlertResponse(
    String stockId,
    String date,
    Double close,
    Double dailyReturnPct,
    Double twoSigmaPct,
    Boolean riskAlert
) {}