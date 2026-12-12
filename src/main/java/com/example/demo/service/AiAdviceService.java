package com.example.demo.service;

import com.example.demo.model.StockAnalysisResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AiAdviceService {

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    @Value("${app.ai.api-key:}")
    private String apiKey;

    @Value("${app.ai.model:gemini-2.5-flash}")
    private String modelName;

    public record GeneratedAdvice(String summary, String source) {}

    public String determineSignal(StockAnalysisResponse latest) {
        if (Boolean.TRUE.equals(latest.riskAlert())) {
            return "HIGH_RISK_DROP";
        }
        if (latest.close() != null && latest.ma5() != null) {
            if (latest.close() > latest.ma5()) {
                return "ABOVE_MA5";
            }
            if (latest.close() < latest.ma5()) {
                return "BELOW_MA5";
            }
        }
        return "NEUTRAL";
    }

    public GeneratedAdvice generateAdvice(StockAnalysisResponse latest, String signal) {
        String fallback = buildRuleFallbackSummary(latest, signal);

        if (apiKey == null || apiKey.isBlank()) {
            return new GeneratedAdvice(fallback, "RULE_FALLBACK");
        }

        try {
            String prompt = """
                你是台股量化與風險輔助分析助手，請用繁體中文寫出精簡、客觀的 2～3 句投資建議摘要（不要保證獲利，也不要使用絕對化買賣指令）：
                股票代號：%s，最新交易日：%s
                收盤價：%.2f，MA5：%.2f
                單日報酬率：%.4f%%，2 標準差波動門檻：%.4f%%
                風險警示（單日跌幅超過 2σ）：%s
                規則訊號：%s
                """.formatted(
                latest.stockId(),
                latest.date(),
                latest.close() != null ? latest.close() : 0.0,
                latest.ma5() != null ? latest.ma5() : 0.0,
                latest.dailyReturnPct() != null ? latest.dailyReturnPct() : 0.0,
                latest.twoSigmaPct() != null ? latest.twoSigmaPct() : 0.0,
                Boolean.TRUE.equals(latest.riskAlert()) ? "是" : "否",
                signal
            );

            String escapedPrompt = prompt
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n");

            String requestBody = """
                {
                  "contents": [
                    {
                      "parts": [
                        { "text": "%s" }
                      ]
                    }
                  ]
                }
                """.formatted(escapedPrompt);

            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                + modelName + ":generateContent?key=" + apiKey;

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
            );

         
            if (response.statusCode() == 200) {
                String extracted = extractTextFromGeminiJson(response.body());
                if (extracted != null && !extracted.isBlank()) {
                    return new GeneratedAdvice(extracted.trim(), "AI_API");
                }
                System.out.println("[AiAdviceService] 200 但解析不到文字，body=" + response.body());
            } else {
                System.out.println("[AiAdviceService] HTTP " + response.statusCode() + " -> " + response.body());
            }
        } catch (Exception e) {
            System.out.println("[AiAdviceService] 例外：" + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        
        return new GeneratedAdvice(fallback, "RULE_FALLBACK");
    }

    private String buildRuleFallbackSummary(StockAnalysisResponse latest, String signal) {
        String closeStr = latest.close() != null ? String.format("%.2f", latest.close()) : "無資料";
        String ma5Str = latest.ma5() != null ? String.format("%.2f", latest.ma5()) : "資料不足";
        String retStr = latest.dailyReturnPct() != null
            ? String.format("%.2f%%", latest.dailyReturnPct()) : "無資料";
        String sigmaStr = latest.twoSigmaPct() != null
            ? String.format("%.2f%%", latest.twoSigmaPct()) : "資料不足";

        return switch (signal) {
            case "HIGH_RISK_DROP" -> String.format(
                "%s 於 %s 收盤 %s，單日變動 %s 已跌破近 20 日 2 標準差門檻（%s），短期波動風險偏高，建議先觀察量價與止穩訊號再評估調整部位。",
                latest.stockId(), latest.date(), closeStr, retStr, sigmaStr
            );
            case "ABOVE_MA5" -> String.format(
                "%s 於 %s 收盤 %s 站上 MA5（%s），單日變動 %s（2 標準差門檻 %s），短線動能偏強，但仍需留意追高與波動變化。",
                latest.stockId(), latest.date(), closeStr, ma5Str, retStr, sigmaStr
            );
            case "BELOW_MA5" -> String.format(
                "%s 於 %s 收盤 %s 位於 MA5（%s）下方，單日變動 %s（2 標準差門檻 %s），短線處於均線整理或偏弱格局，建議搭配資金控管分批觀察。",
                latest.stockId(), latest.date(), closeStr, ma5Str, retStr, sigmaStr
            );
            default -> String.format(
                "%s 於 %s 收盤 %s，MA5 為 %s，單日變動 %s，目前無明顯偏離或異常波動訊號，建議持續追蹤後續交易日表現。",
                latest.stockId(), latest.date(), closeStr, ma5Str, retStr
            );
        };
    }

    private String extractTextFromGeminiJson(String json) {
        String marker = "\"text\"";
        int idx = json.indexOf(marker);
        if (idx == -1) {
            return null;
        }
        int colon = json.indexOf(':', idx + marker.length());
        if (colon == -1) {
            return null;
        }
        int firstQuote = json.indexOf('"', colon + 1);
        if (firstQuote == -1) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        boolean escaping = false;
        for (int i = firstQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaping) {
                switch (c) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> {}
                    case 't' -> sb.append(' ');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(c);
                }
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}