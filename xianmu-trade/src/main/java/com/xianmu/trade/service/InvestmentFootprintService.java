package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.trade.entity.InvestmentFootprint;
import com.xianmu.trade.mapper.InvestmentFootprintMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InvestmentFootprintService {

    private static final String FOOTPRINT_NOT_FOUND = "Footprint not found";

    private final InvestmentFootprintMapper footprintMapper;

    public void record(Long userId, Long portfolioId, Long familyId, String code, String name,
                       Integer assetType, Integer direction, BigDecimal quantity, BigDecimal amount) {
        InvestmentFootprint footprint = new InvestmentFootprint();
        footprint.setUserId(userId);
        footprint.setPortfolioId(portfolioId);
        footprint.setFamilyId(familyId);
        footprint.setTradeDate(LocalDate.now());
        footprint.setActionType(direction);
        footprint.setCode(code);
        footprint.setName(name);
        footprint.setAssetType(assetType);
        footprint.setQuantity(quantity);
        footprint.setAmount(amount);
        footprint.setVisibility(0);
        footprintMapper.insert(footprint);
    }

    public List<InvestmentFootprint> listByUser(Long userId) {
        return footprintMapper.selectList(
                new LambdaQueryWrapper<InvestmentFootprint>()
                        .eq(InvestmentFootprint::getUserId, userId)
                        .orderByDesc(InvestmentFootprint::getTradeDate));
    }

    public List<InvestmentFootprint> listPublicByUser(Long userId) {
        return footprintMapper.selectList(
                new LambdaQueryWrapper<InvestmentFootprint>()
                        .eq(InvestmentFootprint::getUserId, userId)
                        .eq(InvestmentFootprint::getVisibility, 0)
                        .orderByDesc(InvestmentFootprint::getTradeDate));
    }

    public void toggleVisibility(Long userId, Long footprintId) {
        InvestmentFootprint footprint = footprintMapper.selectById(footprintId);
        if (footprint == null || !footprint.getUserId().equals(userId)) {
            throw new BusinessException(FOOTPRINT_NOT_FOUND);
        }
        footprint.setVisibility(footprint.getVisibility() == 0 ? 1 : 0);
        footprintMapper.updateById(footprint);
    }

    public Page<InvestmentFootprint> searchPublic(String keyword, int page, int size) {
        LambdaQueryWrapper<InvestmentFootprint> wrapper = new LambdaQueryWrapper<InvestmentFootprint>()
                .eq(InvestmentFootprint::getVisibility, 0);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(query -> query.like(InvestmentFootprint::getCode, keyword)
                    .or().like(InvestmentFootprint::getName, keyword));
        }
        wrapper.orderByDesc(InvestmentFootprint::getTradeDate);
        return footprintMapper.selectPage(new Page<>(page, size), wrapper);
    }
}
