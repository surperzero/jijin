package com.xianmu.goal.service;

import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.goal.entity.InvestGoal;
import com.xianmu.goal.feign.TradeFeignClient;
import com.xianmu.goal.feign.dto.PortfolioDTO;
import com.xianmu.goal.mapper.InvestGoalMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    @Mock
    private InvestGoalMapper goalMapper;

    @Mock
    private TradeFeignClient tradeFeignClient;

    @InjectMocks
    private GoalService goalService;

    @Test
    void shouldRejectProgressForGoalOwnedByAnotherUser() {
        InvestGoal goal = new InvestGoal();
        goal.setId(10L);
        goal.setUserId(2L);

        when(goalMapper.selectById(10L)).thenReturn(goal);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> goalService.getProgress(1L, 10L)
        );

        assertEquals("Goal not found", exception.getMessage());
        verify(tradeFeignClient, never()).listByGoal(10L);
    }

    @Test
    void shouldRejectBindingPortfolioOwnedByAnotherUser() {
        InvestGoal goal = new InvestGoal();
        goal.setId(10L);
        goal.setUserId(1L);

        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setId(20L);
        portfolio.setUserId(2L);

        when(goalMapper.selectById(10L)).thenReturn(goal);
        when(tradeFeignClient.getPortfolio(20L)).thenReturn(R.ok(portfolio));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> goalService.bindPortfolio(1L, 10L, 20L)
        );

        assertEquals("Portfolio not found", exception.getMessage());
        verify(tradeFeignClient, never()).bindToGoal(20L, 10L);
    }

    @Test
    void shouldCalculateProgressFromOwnedGoalPortfolios() {
        InvestGoal goal = new InvestGoal();
        goal.setId(10L);
        goal.setUserId(1L);
        goal.setTargetAmount(new BigDecimal("100"));
        goal.setCurrentAmount(BigDecimal.ZERO);

        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setTotalProfit(new BigDecimal("25"));

        when(goalMapper.selectById(10L)).thenReturn(goal);
        when(tradeFeignClient.listByGoal(10L)).thenReturn(R.ok(List.of(portfolio)));

        Map<String, Object> result = goalService.getProgress(1L, 10L);

        assertEquals(new BigDecimal("25"), result.get("currentAmount"));
        assertEquals(new BigDecimal("25.0000"), result.get("progressRate"));
    }
}
