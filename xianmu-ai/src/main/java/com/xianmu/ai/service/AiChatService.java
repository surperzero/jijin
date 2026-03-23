package com.xianmu.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.ai.entity.AiChatMessage;
import com.xianmu.ai.entity.AiChatSession;
import com.xianmu.ai.entity.AiQuota;
import com.xianmu.ai.mapper.AiChatMessageMapper;
import com.xianmu.ai.mapper.AiChatSessionMapper;
import com.xianmu.ai.mapper.AiQuotaMapper;
import com.xianmu.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatService {

    private final AiChatSessionMapper sessionMapper;
    private final AiChatMessageMapper messageMapper;
    private final AiQuotaMapper quotaMapper;
    private final RestTemplate restTemplate;

    @Value("${ai.anthropic.base-url}")
    private String aiBaseUrl;

    @Value("${ai.anthropic.auth-token}")
    private String aiAuthToken;

    @Value("${ai.anthropic.model}")
    private String aiModel;

    @Transactional
    public AiChatMessage chat(Long userId, Long sessionId, String message) {
        // 检查额度
        checkQuota(userId);

        // 获取或创建会话
        AiChatSession session;
        if (sessionId != null) {
            session = sessionMapper.selectById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                throw new BusinessException("会话不存在");
            }
        } else {
            session = new AiChatSession();
            session.setUserId(userId);
            session.setTitle(message.length() > 50 ? message.substring(0, 50) : message);
            session.setMsgCount(0);
            sessionMapper.insert(session);
        }

        // 保存用户消息
        AiChatMessage userMsg = new AiChatMessage();
        userMsg.setSessionId(session.getId());
        userMsg.setRole("user");
        userMsg.setContent(message);
        userMsg.setTokens(message.length());
        messageMapper.insert(userMsg);

        // 调用AI API获取回复
        String aiReply = callAiApi(session.getId(), message);

        // 保存AI回复
        AiChatMessage aiMsg = new AiChatMessage();
        aiMsg.setSessionId(session.getId());
        aiMsg.setRole("assistant");
        aiMsg.setContent(aiReply);
        aiMsg.setTokens(aiReply.length());
        messageMapper.insert(aiMsg);

        // 更新会话
        session.setMsgCount(session.getMsgCount() + 2);
        sessionMapper.updateById(session);

        // 扣减额度
        deductQuota(userId);

        return aiMsg;
    }

    public List<AiChatSession> listSessions(Long userId) {
        return sessionMapper.selectList(
                new LambdaQueryWrapper<AiChatSession>()
                        .eq(AiChatSession::getUserId, userId)
                        .orderByDesc(AiChatSession::getUpdatedAt));
    }

    public List<AiChatMessage> getHistory(Long sessionId) {
        return messageMapper.selectList(
                new LambdaQueryWrapper<AiChatMessage>()
                        .eq(AiChatMessage::getSessionId, sessionId)
                        .orderByAsc(AiChatMessage::getCreatedAt));
    }

    public AiQuota getQuota(Long userId) {
        AiQuota quota = quotaMapper.selectOne(
                new LambdaQueryWrapper<AiQuota>().eq(AiQuota::getUserId, userId));
        if (quota == null) {
            quota = new AiQuota();
            quota.setUserId(userId);
            quota.setTotalQuota(100);
            quota.setUsedQuota(0);
            quota.setResetDate(LocalDate.now().plusMonths(1).withDayOfMonth(1));
            quotaMapper.insert(quota);
        }
        return quota;
    }

    public void checkQuota(Long userId) {
        AiQuota quota = getQuota(userId);
        if (quota.getResetDate().isBefore(LocalDate.now())) {
            quota.setUsedQuota(0);
            quota.setResetDate(LocalDate.now().plusMonths(1).withDayOfMonth(1));
            quotaMapper.updateById(quota);
        }
        if (quota.getUsedQuota() >= quota.getTotalQuota()) {
            throw new BusinessException("AI使用额度已用完，下月重置");
        }
    }

    public void deductQuota(Long userId) {
        AiQuota quota = getQuota(userId);
        quota.setUsedQuota(quota.getUsedQuota() + 1);
        quotaMapper.updateById(quota);
    }

    private String callAiApi(Long sessionId, String userMessage) {
        try {
            List<AiChatMessage> history = messageMapper.selectList(
                    new LambdaQueryWrapper<AiChatMessage>()
                            .eq(AiChatMessage::getSessionId, sessionId)
                            .orderByDesc(AiChatMessage::getCreatedAt)
                            .last("LIMIT 10"));
            Collections.reverse(history);

            List<Map<String, String>> messages = new ArrayList<>();

            Map<String, String> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", "你是闲牧AI投资助手。请用简洁专业的中文回答，使用纯文本格式，不要使用markdown语法（如##、**、--、>等符号），直接用换行和缩进组织内容。");
            messages.add(systemMsg);

            messages.addAll(history.stream()
                    .map(msg -> {
                        Map<String, String> m = new HashMap<>();
                        m.put("role", msg.getRole());
                        m.put("content", msg.getContent());
                        return m;
                    })
                    .collect(Collectors.toList()));

            Map<String, String> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            messages.add(userMsg);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", aiModel);
            requestBody.put("messages", messages);
            requestBody.put("max_tokens", 1000);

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
            return "AI服务暂时无法响应，请稍后再试。";
        } catch (Exception e) {
            log.error("调用AI API失败", e);
            return "AI服务出现错误：" + e.getMessage();
        }
    }
}
