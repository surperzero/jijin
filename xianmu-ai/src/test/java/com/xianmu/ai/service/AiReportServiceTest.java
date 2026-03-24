package com.xianmu.ai.service;

import com.xianmu.ai.entity.AiReport;
import com.xianmu.ai.feign.TradeFeignClient;
import com.xianmu.ai.feign.dto.PortfolioDTO;
import com.xianmu.ai.mapper.AiReportMapper;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiReportServiceTest {

    @Mock
    private AiReportMapper reportMapper;

    @Mock
    private AiChatService aiChatService;

    @Mock
    private TradeFeignClient tradeFeignClient;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private AiReportService aiReportService;

    @Test
    void shouldRejectReportOwnedByAnotherUser() {
        AiReport report = new AiReport();
        report.setId(5L);
        report.setUserId(2L);

        when(reportMapper.selectById(5L)).thenReturn(report);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> aiReportService.getReport(1L, 5L)
        );

        assertEquals("AI report not found", exception.getMessage());
    }

    @Test
    void shouldRejectDiagnoseForPortfolioOwnedByAnotherUser() {
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setId(10L);
        portfolio.setUserId(2L);

        when(tradeFeignClient.getPortfolio(10L)).thenReturn(R.ok(portfolio));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> aiReportService.diagnosePortfolio(1L, 10L)
        );

        assertEquals("Portfolio not found", exception.getMessage());
        verify(aiChatService).checkQuota(1L);
        verify(reportMapper, never()).insert(org.mockito.ArgumentMatchers.any());
    }
}
