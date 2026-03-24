package com.xianmu.trade.service;

import com.xianmu.common.exception.BusinessException;
import com.xianmu.trade.entity.Portfolio;
import com.xianmu.trade.mapper.PortfolioMapper;
import com.xianmu.trade.mapper.PositionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock
    private PortfolioMapper portfolioMapper;

    @Mock
    private PositionMapper positionMapper;

    @Mock
    private PositionRefreshService positionRefreshService;

    @InjectMocks
    private PortfolioService portfolioService;

    @Test
    void shouldReturnOwnedPortfolioWhenUserMatches() {
        Portfolio portfolio = new Portfolio();
        portfolio.setId(10L);
        portfolio.setUserId(1L);
        portfolio.setStatus(1);

        when(portfolioMapper.selectById(10L)).thenReturn(portfolio);

        Portfolio result = portfolioService.getOwnedById(1L, 10L);

        assertEquals(portfolio, result);
        verify(positionRefreshService).refreshPortfolio(10L);
    }

    @Test
    void shouldRejectPortfolioOwnedByAnotherUser() {
        Portfolio portfolio = new Portfolio();
        portfolio.setId(10L);
        portfolio.setUserId(2L);
        portfolio.setStatus(1);

        when(portfolioMapper.selectById(10L)).thenReturn(portfolio);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> portfolioService.getOwnedById(1L, 10L)
        );

        assertEquals("Portfolio not found", exception.getMessage());
    }

    @Test
    void shouldRejectInactivePortfolioEvenWhenUserMatches() {
        Portfolio portfolio = new Portfolio();
        portfolio.setId(10L);
        portfolio.setUserId(1L);
        portfolio.setStatus(0);

        when(portfolioMapper.selectById(10L)).thenReturn(portfolio);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> portfolioService.getOwnedById(1L, 10L)
        );

        assertEquals("Portfolio not found", exception.getMessage());
    }

    @Test
    void shouldForceRefreshOnlyForOwnedPortfolio() {
        Portfolio portfolio = new Portfolio();
        portfolio.setId(10L);
        portfolio.setUserId(1L);
        portfolio.setStatus(1);

        when(portfolioMapper.selectById(10L)).thenReturn(portfolio);

        portfolioService.refreshOwnedPortfolio(1L, 10L);

        verify(positionRefreshService).refreshPortfolio(10L);
        verify(positionRefreshService).forceRefreshPortfolio(10L);
    }

    @Test
    void shouldNotForceRefreshWhenOwnershipCheckFails() {
        Portfolio portfolio = new Portfolio();
        portfolio.setId(10L);
        portfolio.setUserId(2L);
        portfolio.setStatus(1);

        when(portfolioMapper.selectById(10L)).thenReturn(portfolio);

        assertThrows(BusinessException.class, () -> portfolioService.refreshOwnedPortfolio(1L, 10L));
        verify(positionRefreshService, never()).forceRefreshPortfolio(10L);
    }
}
