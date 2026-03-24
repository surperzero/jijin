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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WatchlistService {

    private static final String GROUP_NOT_FOUND = "Watchlist group not found";
    private static final String GROUP_STOCK_ALREADY_EXISTS = "This watchlist group already contains the symbol";
    private static final String WATCHLIST_ITEM_NOT_FOUND = "Watchlist item not found";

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
            throw new BusinessException(GROUP_NOT_FOUND);
        }
        group.setName(name);
        groupMapper.updateById(group);
    }

    @Transactional
    public void deleteGroup(Long userId, Long groupId) {
        WatchlistGroup group = groupMapper.selectById(groupId);
        if (group == null || !group.getUserId().equals(userId)) {
            throw new BusinessException(GROUP_NOT_FOUND);
        }
        stockMapper.delete(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getGroupId, groupId)
                .eq(WatchlistStock::getUserId, userId));
        groupMapper.deleteById(groupId);
    }

    public WatchlistStock addStock(Long userId, Long groupId, String code, String name, Integer type) {
        Long count = stockMapper.selectCount(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getUserId, userId)
                .eq(WatchlistStock::getGroupId, groupId)
                .eq(WatchlistStock::getCode, code));
        if (count > 0) {
            throw new BusinessException(GROUP_STOCK_ALREADY_EXISTS);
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
            throw new BusinessException(WATCHLIST_ITEM_NOT_FOUND);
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
        Long count = stockMapper.selectCount(new LambdaQueryWrapper<WatchlistStock>()
                .eq(WatchlistStock::getUserId, userId)
                .eq(WatchlistStock::getCode, code));
        return count > 0;
    }

    public Map<String, Map<String, Object>> batchQuote(List<WatchlistStock> stocks) {
        Map<String, Map<String, Object>> result = new HashMap<>();
        for (WatchlistStock stock : stocks) {
            if (result.containsKey(stock.getCode())) {
                continue;
            }
            try {
                Map<String, Object> quote = new HashMap<>();
                if (stock.getType() != null && stock.getType() == 1) {
                    R<MarketFundDTO> response = marketFeignClient.getFundRealtime(stock.getCode());
                    if (response != null && response.getCode() == 200 && response.getData() != null) {
                        MarketFundDTO dto = response.getData();
                        quote.put("price", dto.getNav());
                        quote.put("changePct", dto.getDayGrowth());
                    }
                } else {
                    R<MarketStockDTO> response = marketFeignClient.getStock(stock.getCode());
                    if (response != null && response.getCode() == 200 && response.getData() != null) {
                        MarketStockDTO dto = response.getData();
                        quote.put("price", dto.getCurrentPrice());
                        quote.put("changePct", dto.getChangePct());
                    }
                }
                result.put(stock.getCode(), quote);
            } catch (Exception ignored) {
                // Ignore individual quote failures so a partial response is still returned.
            }
        }
        return result;
    }
}
