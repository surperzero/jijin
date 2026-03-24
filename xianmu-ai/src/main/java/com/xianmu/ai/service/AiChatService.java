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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatService {

    private static final String SESSION_NOT_FOUND = "Chat session not found";
    private static final String AI_QUOTA_EXHAUSTED = "AI quota has been exhausted and will reset next month";
    private static final String SYSTEM_PROMPT =
            "You are Xianmu AI, an investment assistant. Reply in concise, professional Simplified Chinese plain text. "
                    + "Do not use Markdown syntax such as headings, bullets, or emphasis markers.";
    private static final String AI_SERVICE_UNAVAILABLE = "AI service is temporarily unavailable. Please try again later.";
    private static final String AI_SERVICE_ERROR = "AI service error: ";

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
        checkQuota(userId);

        AiChatSession session = resolveOwnedSession(userId, sessionId, message);

        AiChatMessage userMsg = new AiChatMessage();
        userMsg.setSessionId(session.getId());
        userMsg.setRole("user");
        userMsg.setContent(message);
        userMsg.setTokens(message.length());
        messageMapper.insert(userMsg);

        String aiReply = callAiApi(session.getId(), message);

        AiChatMessage aiMsg = new AiChatMessage();
        aiMsg.setSessionId(session.getId());
        aiMsg.setRole("assistant");
        aiMsg.setContent(aiReply);
        aiMsg.setTokens(aiReply.length());
        messageMapper.insert(aiMsg);

        session.setMsgCount(session.getMsgCount() + 2);
        sessionMapper.updateById(session);

        deductQuota(userId);

        return aiMsg;
    }

    public List<AiChatSession> listSessions(Long userId) {
        return sessionMapper.selectList(
                new LambdaQueryWrapper<AiChatSession>()
                        .eq(AiChatSession::getUserId, userId)
                        .orderByDesc(AiChatSession::getUpdatedAt));
    }

    public List<AiChatMessage> getHistory(Long userId, Long sessionId) {
        resolveOwnedSession(userId, sessionId, null);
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
            throw new BusinessException(AI_QUOTA_EXHAUSTED);
        }
    }

    public void deductQuota(Long userId) {
        AiQuota quota = getQuota(userId);
        quota.setUsedQuota(quota.getUsedQuota() + 1);
        quotaMapper.updateById(quota);
    }

    private AiChatSession resolveOwnedSession(Long userId, Long sessionId, String seedTitle) {
        if (sessionId != null) {
            AiChatSession session = sessionMapper.selectById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                throw new BusinessException(SESSION_NOT_FOUND);
            }
            return session;
        }

        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        session.setTitle(seedTitle != null && seedTitle.length() > 50 ? seedTitle.substring(0, 50) : seedTitle);
        session.setMsgCount(0);
        sessionMapper.insert(session);
        return session;
    }

    @SuppressWarnings("unchecked")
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
            systemMsg.put("content", SYSTEM_PROMPT);
            messages.add(systemMsg);

            messages.addAll(history.stream()
                    .map(msg -> {
                        Map<String, String> mapped = new HashMap<>();
                        mapped.put("role", msg.getRole());
                        mapped.put("content", msg.getContent());
                        return mapped;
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
            return AI_SERVICE_UNAVAILABLE;
        } catch (Exception e) {
            log.error("Failed to call AI API", e);
            return AI_SERVICE_ERROR + e.getMessage();
        }
    }
}
