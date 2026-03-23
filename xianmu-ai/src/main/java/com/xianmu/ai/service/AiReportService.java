package com.xianmu.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.ai.entity.AiReport;
import com.xianmu.ai.feign.TradeFeignClient;
import com.xianmu.ai.feign.dto.PortfolioDTO;
import com.xianmu.ai.feign.dto.PositionDTO;
import com.xianmu.ai.mapper.AiReportMapper;
import com.xianmu.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiReportService {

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
        // 检查额度
        aiChatService.checkQuota(userId);

        // 获取组合信息
        R<PortfolioDTO> portfolioResult = tradeFeignClient.getPortfolio(portfolioId);
        PortfolioDTO portfolio = portfolioResult.getData();

        // 获取持仓数据
        R<List<PositionDTO>> positionResult = tradeFeignClient.getPositions(portfolioId);
        List<PositionDTO> positions = positionResult.getData();

        // 构建提示词
        String prompt = buildDiagnosePrompt(portfolio, positions);

        // 调用AI生成诊断报告
        String aiContent = callAiForReport(prompt);

        // 提取评分（从AI回复中解析，默认75）
        int score = extractScore(aiContent);

        AiReport report = new AiReport();
        report.setUserId(userId);
        report.setPortfolioId(portfolioId);
        report.setType(1);
        report.setTitle("投资组合诊断报告 - " + (portfolio != null ? portfolio.getName() : "未知组合"));
        report.setContent(aiContent);
        report.setScore(score);
        report.setModel(aiModel);
        report.setTokensUsed(aiContent.length());
        reportMapper.insert(report);

        // 扣减额度
        aiChatService.deductQuota(userId);

        return report;
    }

    public AiReport getReport(Long id) {
        return reportMapper.selectById(id);
    }

    private String buildDiagnosePrompt(PortfolioDTO portfolio, List<PositionDTO> positions) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位专业的投资顾问，请对以下投资组合进行诊断分析。\n\n");
        sb.append("【输出要求】\n");
        sb.append("1. 使用简洁专业的中文，避免冗长表述\n");
        sb.append("2. 每个分析点2-3句话，直接给出结论和依据\n");
        sb.append("3. 使用清晰的段落格式，不使用过多的标题层级\n");
        sb.append("4. 针对用户的实际持仓给出具体建议，不要泛泛而谈\n\n");

        if (portfolio != null) {
            sb.append("【组合概况】\n");
            sb.append("- 组合名称：").append(portfolio.getName()).append("\n");
            sb.append("- 总资产：").append(portfolio.getTotalAmount()).append("元\n");
            sb.append("- 总收益：").append(portfolio.getTotalProfit()).append("元\n");
            sb.append("- 收益率：").append(portfolio.getProfitRate()).append("%\n");
            sb.append("- 今日收益：").append(portfolio.getTodayProfit()).append("元\n\n");
        }

        if (positions != null && !positions.isEmpty()) {
            sb.append("【持仓明细】\n");
            for (PositionDTO p : positions) {
                String typeStr = p.getType() != null && p.getType() == 1 ? "基金" : "股票";
                sb.append("- ").append(p.getName()).append("(").append(p.getCode()).append(") ");
                sb.append("[").append(typeStr).append("] ");
                sb.append("持有数量：").append(p.getQuantity());
                sb.append("，成本价：").append(p.getAvgCost());
                sb.append("，现价：").append(p.getCurrentPrice());
                sb.append("，市值：").append(p.getMarketValue());
                sb.append("，盈亏：").append(p.getProfit());
                sb.append("，收益率：").append(p.getProfitRate()).append("%\n");
            }
        } else {
            sb.append("【持仓明细】\n当前组合暂无持仓。\n");
        }

        sb.append("\n请从以下几个方面进行简要诊断分析（每项2-3句话），并在最后给出一个0-100的综合评分（格式为综合评分：XX分）：\n");
        sb.append("1. 资产配置分析\n");
        sb.append("2. 风险评估\n");
        sb.append("3. 收益归因分析\n");
        sb.append("4. 优化建议\n");
        return sb.toString();
    }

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
            return "AI诊断服务暂时无法响应，请稍后再试。";
        } catch (Exception e) {
            log.error("调用AI诊断API失败", e);
            return "AI诊断服务出现错误：" + e.getMessage();
        }
    }

    private int extractScore(String content) {
        try {
            int idx = content.indexOf("综合评分：");
            if (idx == -1) idx = content.indexOf("综合评分:");
            if (idx != -1) {
                String after = content.substring(idx + 5).trim();
                StringBuilder num = new StringBuilder();
                for (char c : after.toCharArray()) {
                    if (Character.isDigit(c)) num.append(c);
                    else if (num.length() > 0) break;
                }
                if (num.length() > 0) {
                    int score = Integer.parseInt(num.toString());
                    return Math.min(100, Math.max(0, score));
                }
            }
        } catch (Exception ignored) {}
        return 75;
    }

    public List<AiReport> listReports(Long userId) {
        return reportMapper.selectList(
                new LambdaQueryWrapper<AiReport>()
                        .eq(AiReport::getUserId, userId)
                        .orderByDesc(AiReport::getCreatedAt));
    }
}
