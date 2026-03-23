package com.xianmu.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.WatchlistGroup;
import com.xianmu.trade.entity.WatchlistStock;
import com.xianmu.trade.feign.MarketFeignClient;
import com.xianmu.trade.feign.dto.MarketFundDTO;
import com.xianmu.trade.feign.dto.MarketStockDTO;
import com.xianmu.trade.mapper.WatchlistGroupMapper;
import com.xianmu.trade.mapper.WatchlistStockMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class WatchlistService {

    private final WatchlistGroupMapper groupMapper;
    private final WatchlistStockMapper stockMapper;
    private final MarketFeignClient marketFeignClient;

    public WatchlistGroup createGroup(Long userId, String name) {
        WatchlistGroup group = new WatchlistGroup();
        group.setUserId(userId);
        group.setName(name);
        group.setCreatedAt(LocalDateTime.now());
        groupMapper.insert(group);
        return group;
    }

    public List<WatchlistGroup> listGroups(Long userId) {
        return groupMapper.selectList(
                new LambdaQueryWrapper<WatchlistGroup>()
                        .eq(WatchlistGroup::getUserId, userId)
                        .orderByAsc(WatchlistGroup::getSortOrder)
                        .orderByAsc(WatchlistGroup::getId));
    }

    public void renameGroup(Long userId, Long groupId, String name) {
        WatchlistGroup group = groupMapper.selectById(groupId);
        if (group == null || !group.getUserId().equals(userId)) {
            throw new BusinessException("分组不存在");
        }
        group.setName(name);
        groupMapper.updateById(group);
    }
    @Transactional
    public void deleteGroup(Long userId, Long groupId) {
        WatchlistGroup group = groupMapper.selectById(groupId);
        if (group == null || !group.getUserId().equals(userId)) {
            throw new BusinessException("分组不存在");
        }
        stockMapper.delete(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getGroupId, groupId)
                .eq(WatchlistStock::getUserId, userId));
        groupMapper.deleteById(groupId);
    }

    public WatchlistStock addStock(Long userId, Long groupId, String code, String name, Integer type) {
        // 检查同分组是否已存在
        Long cnt = stockMapper.selectCount(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getUserId, userId)
                .eq(WatchlistStock::getGroupId, groupId)
                .eq(WatchlistStock::getCode, code));
        if (cnt > 0) {
            throw new BusinessException("该分组已存在此自选");
        }
        WatchlistStock stock = new WatchlistStock();
        stock.setUserId(userId);
        stock.setGroupId(groupId);
        stock.setCode(code);
        stock.setName(name);
        stock.setType(type);
        stock.setCreatedAt(LocalDateTime.now());
        stockMapper.insert(stock);
        return stock;
    }

    public void removeStock(Long userId, Long stockId) {
        WatchlistStock stock = stockMapper.selectById(stockId);
        if (stock == null || !stock.getUserId().equals(userId)) {
            throw new BusinessException("自选不存在");
        }
        stockMapper.deleteById(stockId);
    }

    public List<WatchlistStock> listStocks(Long userId, Long groupId) {
        return stockMapper.selectList(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getUserId, userId)
                .eq(WatchlistStock::getGroupId, groupId)
                .orderByAsc(WatchlistStock::getSortOrder)
                .orderByDesc(WatchlistStock::getId));
    }

    public List<WatchlistStock> listAllStocks(Long userId) {
        return stockMapper.selectList(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getUserId, userId)
                .orderByDesc(WatchlistStock::getId));
    }
    public boolean isWatched(Long userId, String code) {
        Long cnt = stockMapper.selectCount(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getUserId, userId)
                .eq(WatchlistStock::getCode, code));
        return cnt > 0;
    }

    /**
     * 批量获取行情，返回 code -> {price, changePct} 的映射
     */
    public Map<String, Map<String, Object>> batchQuote(List<WatchlistStock> stocks) {
        Map<String, Map<String, Object>> result = new HashMap<>();
        for (WatchlistStock s : stocks) {
            if (result.containsKey(s.getCode())) continue;
            try {
                Map<String, Object> quote = new HashMap<>();
                if (s.getType() != null && s.getType() == 1) {
                    // 基金
                    R<MarketFundDTO> r = marketFeignClient.getFundRealtime(s.getCode());
                    if (r != null && r.getCode() == 200 && r.getData() != null) {
                        MarketFundDTO dto = r.getData();
                        quote.put("price", dto.getNav());
                        quote.put("changePct", dto.getDayGrowth());
                    }
                } else {
                    // 股票
                    R<MarketStockDTO> r = marketFeignClient.getStock(s.getCode());
                    if (r != null && r.getCode() == 200 && r.getData() != null) {
                        MarketStockDTO dto = r.getData();
                        quote.put("price", dto.getCurrentPrice());
                        quote.put("changePct", dto.getChangePct());
                    }
                }
                result.put(s.getCode(), quote);
            } catch (Exception ignored) {
                // 单个查询失败不影响其他
            }
        }
        return result;
    }
}
