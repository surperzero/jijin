package com.xianmu.ai.service;

import com.xianmu.ai.entity.AiChatSession;
import com.xianmu.ai.entity.AiQuota;
import com.xianmu.ai.mapper.AiChatMessageMapper;
import com.xianmu.ai.mapper.AiChatSessionMapper;
import com.xianmu.ai.mapper.AiQuotaMapper;
import com.xianmu.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiChatServiceTest {

    @Mock
    private AiChatSessionMapper sessionMapper;

    @Mock
    private AiChatMessageMapper messageMapper;

    @Mock
    private AiQuotaMapper quotaMapper;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private AiChatService aiChatService;

    @Test
    void shouldRejectHistoryForSessionOwnedByAnotherUser() {
        AiChatSession session = new AiChatSession();
        session.setId(7L);
        session.setUserId(2L);

        when(sessionMapper.selectById(7L)).thenReturn(session);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> aiChatService.getHistory(1L, 7L)
        );

        assertEquals("Chat session not found", exception.getMessage());
        verify(messageMapper, never()).selectList(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldRejectChatWhenQuotaIsExhausted() {
        AiQuota quota = new AiQuota();
        quota.setUserId(1L);
        quota.setTotalQuota(1);
        quota.setUsedQuota(1);
        quota.setResetDate(LocalDate.now().plusDays(1));

        when(quotaMapper.selectOne(org.mockito.ArgumentMatchers.any())).thenReturn(quota);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> aiChatService.chat(1L, null, "hello")
        );

        assertEquals("AI quota has been exhausted and will reset next month", exception.getMessage());
        verify(sessionMapper, never()).insert(org.mockito.ArgumentMatchers.any());
    }
}
