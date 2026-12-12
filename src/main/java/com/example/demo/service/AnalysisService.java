package com.example.demo.service;

import com.example.demo.model.AdviceResponse;
import com.example.demo.model.IntervalAnalysisResponse;
import com.example.demo.model.RiskAlertResponse;
import com.example.demo.model.StockAnalysisResponse;
import com.example.demo.repository.AnalysisRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AnalysisService {

    private static final String DISCLAIMER =
        "本系統分析與建議僅供學術研究與量化資訊參考，不構成任何投資買賣邀約或報酬保證，投資人應審慎評估自身風險。";

    private final AnalysisRepository analysisRepository;
    private final AiAdviceService aiAdviceService;

    public AnalysisService(AnalysisRepository analysisRepository, AiAdviceService aiAdviceService) {
        this.analysisRepository = analysisRepository;
        this.aiAdviceService = aiAdviceService;
    }

    public List<StockAnalysisResponse> getAnalysis(String stockId, int limit) {
        String normalizedStockId = stockId.trim();
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return analysisRepository.findRecentAnalysis(normalizedStockId, safeLimit);
    }

    public IntervalAnalysisResponse getIntervalAnalysis(String stockId, String startDate, String endDate) {
        String normalizedStock = stockId.trim();
        List<StockAnalysisResponse> rows = analysisRepository.findAllInRangeForMetrics(
            normalizedStock,
            startDate.trim(),
            endDate.trim()
        );

        int count = rows.size();
        if (count < 2) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "交易日資料不足（目前 " + count + " 筆），計算日報酬率至少需要 2 個交易日"
            );
        }
        if (count < 5) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "交易日資料不足（目前 " + count + " 筆），計算 MA5 至少需要 5 個交易日"
            );
        }
        if (count < 21) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "交易日資料不足（目前 " + count + " 筆），計算 20 日波動度至少需要 21 個交易日"
            );
        }

        StockAnalysisResponse first = rows.get(0);
        StockAnalysisResponse last = rows.get(count - 1);

        Double intervalReturnPct = null;
        if (first.close() != null && first.close() != 0.0 && last.close() != null) {
            double rawPct = ((last.close() - first.close()) / first.close()) * 100.0;
            intervalReturnPct = BigDecimal.valueOf(rawPct)
                .setScale(4, RoundingMode.HALF_UP)
                .doubleValue();
        }

        return new IntervalAnalysisResponse(
            normalizedStock,
            first.date(),
            last.date(),
            count,
            intervalReturnPct,
            last.ma5(),
            last.dailyReturnPct(),
            last.twoSigmaPct(),
            last.riskAlert()
        );
    }

    public AdviceResponse getAdvice(String stockId) {
        String normalizedStock = stockId.trim();
        StockAnalysisResponse latest = analysisRepository.findLatestAnalysis(normalizedStock);
        if (latest == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "找不到股票代號 " + normalizedStock + " 的行情資料"
            );
        }
    
          String signal = aiAdviceService.determineSignal(latest);
        AiAdviceService.GeneratedAdvice generated = aiAdviceService.generateAdvice(latest, signal);

        return new AdviceResponse(
            latest.stockId(),
            latest.date(),
            latest.close(),
            latest.ma5(),
            latest.dailyReturnPct(),
            latest.twoSigmaPct(),
            latest.riskAlert(),
            signal,
            generated.summary(),
            generated.source(),
            DISCLAIMER
        );
    }

  public List<RiskAlertResponse> getLatestRiskAlerts() {
        return analysisRepository.findLatestRiskAlerts();
        }
}