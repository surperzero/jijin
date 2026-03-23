package com.xianmu.market.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.constant.RedisConstant;
import com.xianmu.market.entity.FundInfo;
import com.xianmu.market.entity.FundNavHistory;
import com.xianmu.market.entity.KlineDaily;
import com.xianmu.market.entity.StockInfo;
import com.xianmu.market.crawler.FundCrawler;
import com.xianmu.market.crawler.StockCrawler;
import com.xianmu.market.mapper.FundInfoMapper;
import com.xianmu.market.mapper.FundNavHistoryMapper;
import com.xianmu.market.mapper.KlineDailyMapper;
import com.xianmu.market.mapper.StockInfoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketService {

    private final FundInfoMapper fundInfoMapper;
    private final StockInfoMapper stockInfoMapper;
    private final KlineDailyMapper klineDailyMapper;
    private final FundNavHistoryMapper fundNavHistoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final StockCrawler stockCrawler;
    private final FundCrawler fundCrawler;

    public Page<FundInfo> getFundList(int page, int size, String type) {
        Page<FundInfo> p = new Page<>(page, size);
        LambdaQueryWrapper<FundInfo> wrapper = new LambdaQueryWrapper<>();
        if (type != null && !type.isEmpty()) {
            wrapper.eq(FundInfo::getFundType, type);
        }
        wrapper.eq(FundInfo::getStatus, 1).orderByDesc(FundInfo::getDayGrowth);
        return fundInfoMapper.selectPage(p, wrapper);
    }

    public FundInfo getFundByCode(String code) {
        FundInfo fund = fundInfoMapper.selectOne(
                new LambdaQueryWrapper<FundInfo>().eq(FundInfo::getFundCode, code));
        if (fund == null && code.matches("\\d{6}")) {
            // 数据库没有，尝试实时抓取并入库
            fund = fundCrawler.fetchFundRealtime(code);
            if (fund != null) {
                fundCrawler.enrichFundInfo(fund);
                fundInfoMapper.insert(fund);
            }
        } else if (fund != null && needsEnrich(fund)) {
            // 已有基金但缺少详细信息，补充并更新
            fundCrawler.enrichFundInfo(fund);
            fundInfoMapper.updateById(fund);
        }
        return fund;
    }

    /**
     * 实时获取基金估值（从天天基金实时抓取）
     * 如果实时抓取失败，回退到数据库数据
     * QDII等无实时估值的基金，用最近两条历史净值计算涨跌幅
     */
    public FundInfo getFundRealtime(String code) {
        FundInfo fund = fundCrawler.fetchFundRealtime(code);
        if (fund == null) {
            fund = getFundByCode(code);
        }
        if (fund == null) return null;

        // 始终从lsjz API获取最新历史净值，检测fundgz数据是否过期（QDII基金fundgz可能返回过期的非零gszzl）
        List<FundNavHistory> fetched = fundCrawler.fetchFundNavHistory(code, 2);
        for (FundNavHistory nav : fetched) {
            try { fundNavHistoryMapper.insert(nav); } catch (Exception ignored) {}
        }

        if (fetched.size() >= 2) {
            java.time.LocalDate lsjzDate = fetched.get(0).getNavDate();
            java.time.LocalDate fundgzDate = fund.getNavDate();
            // lsjz有更新的净值 或 dayGrowth为空/0 → 用lsjz数据计算
            if (fund.getDayGrowth() == null
                    || fund.getDayGrowth().compareTo(java.math.BigDecimal.ZERO) == 0
                    || (lsjzDate != null && fundgzDate != null && lsjzDate.isAfter(fundgzDate))) {
                java.math.BigDecimal latestNav = fetched.get(0).getNav();
                java.math.BigDecimal prevNav = fetched.get(1).getNav();
                if (latestNav != null && prevNav != null && prevNav.compareTo(java.math.BigDecimal.ZERO) > 0) {
                    java.math.BigDecimal growth = latestNav.subtract(prevNav)
                            .divide(prevNav, 4, java.math.RoundingMode.HALF_UP)
                            .multiply(new java.math.BigDecimal("100"));
                    fund.setDayGrowth(growth);
                    fund.setNav(latestNav);
                    fund.setNavDate(fetched.get(0).getNavDate());
                }
            }
        } else if (fetched.size() == 1) {
            if ((fund.getDayGrowth() == null || fund.getDayGrowth().compareTo(java.math.BigDecimal.ZERO) == 0)
                    && fetched.get(0).getDayGrowth() != null) {
                fund.setDayGrowth(fetched.get(0).getDayGrowth());
                fund.setNav(fetched.get(0).getNav());
                fund.setNavDate(fetched.get(0).getNavDate());
            }
        }
        return fund;
    }

    public List<FundNavHistory> getFundNavHistory(String code, int limit) {
        List<FundNavHistory> list = fundNavHistoryMapper.selectList(
                new LambdaQueryWrapper<FundNavHistory>()
                        .eq(FundNavHistory::getFundCode, code)
                        .orderByDesc(FundNavHistory::getNavDate)
                        .last("LIMIT " + limit));
        // 数据库数据不足时，从东方财富抓取补充
        if (list.size() < limit) {
            log.info("基金 {} 历史净值不足(需{}条,现{}条)，实时抓取补充...", code, limit, list.size());
            List<FundNavHistory> fetched = fundCrawler.fetchFundNavHistory(code, limit);
            int newCount = 0;
            for (FundNavHistory nav : fetched) {
                try { fundNavHistoryMapper.insert(nav); newCount++; } catch (Exception ignored) {}
            }
            if (newCount > 0) {
                list = fundNavHistoryMapper.selectList(
                        new LambdaQueryWrapper<FundNavHistory>()
                                .eq(FundNavHistory::getFundCode, code)
                                .orderByDesc(FundNavHistory::getNavDate)
                                .last("LIMIT " + limit));
            }
        }
        return list;
    }

    public Page<StockInfo> getStockList(int page, int size, String sector) {
        Page<StockInfo> p = new Page<>(page, size);
        LambdaQueryWrapper<StockInfo> wrapper = new LambdaQueryWrapper<>();
        if (sector != null && !sector.isEmpty()) {
            wrapper.eq(StockInfo::getSector, sector);
        }
        wrapper.eq(StockInfo::getStatus, 1).orderByDesc(StockInfo::getChangePct);
        return stockInfoMapper.selectPage(p, wrapper);
    }

    @SuppressWarnings("unchecked")
    public StockInfo getStockByCode(String code) {
        String cacheKey = RedisConstant.MARKET_STOCK + code;
        StockInfo cached = (StockInfo) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) return cached;

        StockInfo stock = stockInfoMapper.selectOne(
                new LambdaQueryWrapper<StockInfo>().eq(StockInfo::getStockCode, code));
        if (stock != null) {
            if (stock.getSector() == null || stock.getIndustry() == null) {
                stockCrawler.enrichStockSectorIndustry(stock);
                stockInfoMapper.updateById(stock);
            }
            redisTemplate.opsForValue().set(cacheKey, stock, 5, TimeUnit.SECONDS);
        }
        return stock;
    }

    public List<KlineDaily> getKlineData(String code, int klt) {
        int type = klt == 101 ? 2 : (klt == 102 ? 3 : 4);
        List<KlineDaily> list = klineDailyMapper.selectList(
                new LambdaQueryWrapper<KlineDaily>()
                        .eq(KlineDaily::getCode, code)
                        .eq(KlineDaily::getType, type)
                        .orderByDesc(KlineDaily::getTradeDate)
                        .last("LIMIT 120"));
        // 如果数据库没有K线数据，实时从东方财富抓取
        if (list.isEmpty()) {
            log.info("股票 {} K线数据为空(klt={})，实时抓取...", code, klt);
            StockInfo stock = stockInfoMapper.selectOne(
                    new LambdaQueryWrapper<StockInfo>().eq(StockInfo::getStockCode, code));
            int market = (stock != null && "SH".equals(stock.getMarket())) ? 1 : 0;
            List<KlineDaily> fetched = stockCrawler.fetchStockKlineEastMoney(code, market, klt, 120);
            for (KlineDaily kline : fetched) {
                try {
                    klineDailyMapper.insert(kline);
                } catch (Exception ignored) {}
            }
            list = fetched;
        }
        // 统一按日期ASC排序
        list.sort((a, b) -> a.getTradeDate().compareTo(b.getTradeDate()));
        return list;
    }

    public Map<String, Object> getStockTrends(String code) {
        StockInfo stock = stockInfoMapper.selectOne(
                new LambdaQueryWrapper<StockInfo>().eq(StockInfo::getStockCode, code));
        int market = (stock != null && "SH".equals(stock.getMarket())) ? 1 : 0;
        return stockCrawler.fetchStockTrends(code, market);
    }

    public List<FundInfo> searchFund(String keyword) {
        List<FundInfo> list = fundInfoMapper.selectList(
                new LambdaQueryWrapper<FundInfo>()
                        .like(FundInfo::getFundName, keyword)
                        .or().like(FundInfo::getFundCode, keyword)
                        .last("LIMIT 20"));
        // 本地没结果且关键词像基金代码（纯数字6位），实时从东方财富抓取
        if (list.isEmpty() && keyword.matches("\\d{6}")) {
            FundInfo fund = fundCrawler.fetchFundRealtime(keyword);
            if (fund == null) {
                // 估值接口不支持该基金，用 pingzhongdata + 历史净值兜底
                fund = new FundInfo();
                fund.setFundCode(keyword);
                fund.setStatus(1);
                fundCrawler.enrichFundInfo(fund);
                // enrichFundInfo 会尝试解析基金名称，如果名称仍为空说明基金不存在
                if (fund.getFundName() == null || fund.getFundName().isEmpty()) {
                    return list;
                }
                // 从历史净值获取最新净值
                List<FundNavHistory> navList = fundCrawler.fetchFundNavHistory(keyword, 1);
                if (!navList.isEmpty()) {
                    fund.setNav(navList.get(0).getNav());
                    fund.setNavDate(navList.get(0).getNavDate());
                    fund.setDayGrowth(navList.get(0).getDayGrowth());
                }
            } else {
                fundCrawler.enrichFundInfo(fund);
            }
            if (fund.getFundCode() != null && fund.getFundName() != null) {
                FundInfo existing = fundInfoMapper.selectOne(
                        new LambdaQueryWrapper<FundInfo>().eq(FundInfo::getFundCode, keyword));
                if (existing != null) {
                    fund.setId(existing.getId());
                    fundInfoMapper.updateById(fund);
                } else {
                    fundInfoMapper.insert(fund);
                }
                list.add(fund);
                log.info("实时抓取基金 {} ({}) 成功并入库", keyword, fund.getFundName());
            }
        }
        return list;
    }

    public List<StockInfo> searchStock(String keyword) {
        return stockInfoMapper.selectList(
                new LambdaQueryWrapper<StockInfo>()
                        .like(StockInfo::getStockName, keyword)
                        .or().like(StockInfo::getStockCode, keyword)
                        .last("LIMIT 20"));
    }

    private boolean needsEnrich(FundInfo fund) {
        return (fund.getFundType() == null || fund.getFundType().isEmpty())
                || (fund.getCompany() == null || fund.getCompany().isEmpty())
                || (fund.getManager() == null || fund.getManager().isEmpty())
                || fund.getEstablishDate() == null;
    }
}
