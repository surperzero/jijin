package com.xianmu.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.ai.entity.AiReport;
import com.xianmu.ai.feign.TradeFeignClient;
import com.xianmu.ai.feign.dto.PortfolioDTO;
import com.xianmu.ai.feign.dto.PositionDTO;
import com.xianmu.ai.mapper.AiReportMapper;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiReportService {

    private static final String REPORT_NOT_FOUND = "AI report not found";
    private static final String PORTFOLIO_NOT_FOUND = "Portfolio not found";
    private static final String REPORT_TITLE_PREFIX = "Portfolio diagnosis report - ";
    private static final String UNKNOWN_PORTFOLIO = "Unknown portfolio";
    private static final String REPORT_SERVICE_UNAVAILABLE = "AI diagnosis service is temporarily unavailable. Please try again later.";
    private static final String REPORT_SERVICE_ERROR = "AI diagnosis service error: ";

    private final AiReportMapper reportMapper;
    private final AiChatService aiChatService;
    private final TradeFeignClient tradeFeignClient;
    private final RestTemplate restTemplate;

    @Value("${ai.anthropic.base-url}")
    private String aiBaseUrl;

    @Value("${ai.anthropic.auth-token}")
    private String aiAuthToken;

    @Value("${ai.anthropic.model}")
    private String aiModel;

    public AiReport diagnosePortfolio(Long userId, Long portfolioId) {
        aiChatService.checkQuota(userId);

        PortfolioDTO portfolio = getOwnedPortfolio(userId, portfolioId);
        R<List<PositionDTO>> positionResult = tradeFeignClient.getPositions(portfolioId);
        List<PositionDTO> positions = positionResult.getData();

        String prompt = buildDiagnosePrompt(portfolio, positions);
        String aiContent = callAiForReport(prompt);
        int score = extractScore(aiContent);

        AiReport report = new AiReport();
        report.setUserId(userId);
        report.setPortfolioId(portfolioId);
        report.setType(1);
        report.setTitle(REPORT_TITLE_PREFIX + (portfolio != null ? portfolio.getName() : UNKNOWN_PORTFOLIO));
        report.setContent(aiContent);
        report.setScore(score);
        report.setModel(aiModel);
        report.setTokensUsed(aiContent.length());
        reportMapper.insert(report);

        aiChatService.deductQuota(userId);
        return report;
    }

    public AiReport getReport(Long userId, Long id) {
        AiReport report = reportMapper.selectById(id);
        if (report == null || !userId.equals(report.getUserId())) {
            throw new BusinessException(REPORT_NOT_FOUND);
        }
        return report;
    }

    private PortfolioDTO getOwnedPortfolio(Long userId, Long portfolioId) {
        R<PortfolioDTO> portfolioResult = tradeFeignClient.getPortfolio(portfolioId);
        PortfolioDTO portfolio = portfolioResult.getData();
        if (portfolio == null || !userId.equals(portfolio.getUserId())) {
            throw new BusinessException(PORTFOLIO_NOT_FOUND);
        }
        return portfolio;
    }

    private String buildDiagnosePrompt(PortfolioDTO portfolio, List<PositionDTO> positions) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a professional investment advisor. Analyze the following portfolio and reply in concise Simplified Chinese plain text.\n\n");
        sb.append("Output requirements:\n");
        sb.append("1. Keep the analysis concise and practical.\n");
        sb.append("2. Each section should provide direct conclusions and supporting reasons.\n");
        sb.append("3. Avoid unnecessary formatting or Markdown.\n");
        sb.append("4. End with a final score in the format 综合评分：XX分.\n\n");

        if (portfolio != null) {
            sb.append("Portfolio overview:\n");
            sb.append("- Name: ").append(portfolio.getName()).append("\n");
            sb.append("- Total assets: ").append(portfolio.getTotalAmount()).append("\n");
            sb.append("- Total profit: ").append(portfolio.getTotalProfit()).append("\n");
            sb.append("- Profit rate: ").append(portfolio.getProfitRate()).append("%\n");
            sb.append("- Today's profit: ").append(portfolio.getTodayProfit()).append("\n\n");
        }

        if (positions != null && !positions.isEmpty()) {
            sb.append("Positions:\n");
            for (PositionDTO position : positions) {
                String type = position.getType() != null && position.getType() == 1 ? "fund" : "stock";
                sb.append("- ").append(position.getName()).append(" (").append(position.getCode()).append(")");
                sb.append(" [").append(type).append("]");
                sb.append(", quantity=").append(position.getQuantity());
                sb.append(", avgCost=").append(position.getAvgCost());
                sb.append(", currentPrice=").append(position.getCurrentPrice());
                sb.append(", marketValue=").append(position.getMarketValue());
                sb.append(", profit=").append(position.getProfit());
                sb.append(", profitRate=").append(position.getProfitRate()).append("%\n");
            }
        } else {
            sb.append("Positions:\n- No current positions.\n");
        }

        sb.append("\nPlease analyze the portfolio from these aspects:\n");
        sb.append("1. Asset allocation\n");
        sb.append("2. Risk exposure\n");
        sb.append("3. Profit and loss drivers\n");
        sb.append("4. Optimization suggestions\n");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String callAiForReport(String prompt) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);
            messages.add(userMsg);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", aiModel);
            requestBody.put("messages", messages);
            requestBody.put("max_tokens", 1500);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + aiAuthToken);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            Map<String, Object> response = restTemplate.postForObject(
                    aiBaseUrl + "/v1/chat/completions", request, Map.class);

            if (response != null && response.containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }
            return REPORT_SERVICE_UNAVAILABLE;
        } catch (Exception e) {
            log.error("Failed to call AI diagnosis API", e);
            return REPORT_SERVICE_ERROR + e.getMessage();
        }
    }

    private int extractScore(String content) {
        try {
            int idx = content.indexOf("综合评分：");
            if (idx == -1) {
                idx = content.indexOf("综合评分:");
            }
            if (idx != -1) {
                String after = content.substring(idx + 5).trim();
                StringBuilder num = new StringBuilder();
                for (char c : after.toCharArray()) {
                    if (Character.isDigit(c)) {
                        num.append(c);
                    } else if (num.length() > 0) {
                        break;
                    }
                }
                if (num.length() > 0) {
                    int score = Integer.parseInt(num.toString());
                    return Math.min(100, Math.max(0, score));
                }
            }
        } catch (Exception ignored) {
            // Fall back to a neutral score if parsing fails.
        }
        return 75;
    }

    public List<AiReport> listReports(Long userId) {
        return reportMapper.selectList(
                new LambdaQueryWrapper<AiReport>()
                        .eq(AiReport::getUserId, userId)
                        .orderByDesc(AiReport::getCreatedAt));
    }
}
