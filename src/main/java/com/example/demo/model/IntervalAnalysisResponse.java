package com.example.demo.model;

public record IntervalAnalysisResponse(
    String stockId,
    String startDate,
    String endDate,
    int tradingDays,
    Double intervalReturnPct,
    Double latestMa5,
    Double latestDailyReturnPct,
    Double latestTwoSigmaPct,
    Boolean latestRiskAlert
) {}