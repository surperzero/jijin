package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.trade.entity.SimAccount;
import com.xianmu.trade.mapper.SimAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class SimAccountService {

    private static final String INSUFFICIENT_BALANCE = "Insufficient balance";

    private final SimAccountMapper simAccountMapper;

    public SimAccount getOrCreateAccount(Long userId) {
        SimAccount account = simAccountMapper.selectOne(
                new LambdaQueryWrapper<SimAccount>().eq(SimAccount::getUserId, userId));
        if (account == null) {
            account = new SimAccount();
            account.setUserId(userId);
            account.setBalance(new BigDecimal("1000000"));
            account.setTotalAsset(new BigDecimal("1000000"));
            account.setTotalProfit(BigDecimal.ZERO);
            account.setProfitRate(BigDecimal.ZERO);
            simAccountMapper.insert(account);
        }
        return account;
    }

    @Transactional
    public void deductBalance(Long userId, BigDecimal amount) {
        SimAccount account = getOrCreateAccount(userId);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new BusinessException(INSUFFICIENT_BALANCE);
        }
        account.setBalance(account.getBalance().subtract(amount));
        simAccountMapper.updateById(account);
    }

    @Transactional
    public void addBalance(Long userId, BigDecimal amount) {
        SimAccount account = getOrCreateAccount(userId);
        account.setBalance(account.getBalance().add(amount));
        simAccountMapper.updateById(account);
    }
}
