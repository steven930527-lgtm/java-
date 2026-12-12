package com.example.demo.controller;

import com.example.demo.model.IntervalAnalysisResponse;
import com.example.demo.model.RiskAlertResponse;
import com.example.demo.model.StockAnalysisResponse;
import com.example.demo.service.AnalysisService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @GetMapping
    public List<StockAnalysisResponse> getStockAnalysis(
        @RequestParam("stock") String stock,
        @RequestParam(name = "limit", defaultValue = "15") int limit
    ) {
        return analysisService.getAnalysis(stock, limit);
    }

@GetMapping("/range")
    public IntervalAnalysisResponse getStockRangeAnalysis(
        @RequestParam("stock") String stock,
        @RequestParam("startDate") String startDate,
        @RequestParam("endDate") String endDate
    ) {
        return analysisService.getIntervalAnalysis(stock, startDate, endDate);
    }

@GetMapping("/alerts")
    public List<RiskAlertResponse> getLatestRiskAlerts() {
    return analysisService.getLatestRiskAlerts();
    }
}