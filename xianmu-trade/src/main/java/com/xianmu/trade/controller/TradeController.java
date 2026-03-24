package com.xianmu.trade.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.trade.entity.InvestmentFootprint;
import com.xianmu.trade.entity.Portfolio;
import com.xianmu.trade.entity.Position;
import com.xianmu.trade.entity.TradeOrder;
import com.xianmu.trade.entity.WatchlistGroup;
import com.xianmu.trade.entity.WatchlistStock;
import com.xianmu.trade.mapper.TradeOrderMapper;
import com.xianmu.trade.service.InvestmentFootprintService;
import com.xianmu.trade.service.PortfolioService;
import com.xianmu.trade.service.WatchlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/trade")
@RequiredArgsConstructor
public class TradeController {

    private final PortfolioService portfolioService;
    private final InvestmentFootprintService footprintService;
    private final TradeOrderMapper tradeOrderMapper;
    private final WatchlistService watchlistService;
    private final com.xianmu.trade.service.FundTradeService fundTradeService;

    @PostMapping("/portfolio")
    public R<Portfolio> createPortfolio(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        return R.ok(portfolioService.create(userId,
                (String) body.get("name"),
                (String) body.get("description"),
                body.get("type") != null ? Integer.parseInt(body.get("type").toString()) : 1,
                body.get("initialAmount") != null ? new BigDecimal(body.get("initialAmount").toString()) : null));
    }

    @GetMapping("/portfolio/list")
    public R<List<Portfolio>> listPortfolios(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(portfolioService.listByUser(userId));
    }

    @GetMapping("/portfolio/{id}")
    public R<Portfolio> getPortfolio(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(portfolioService.getOwnedById(userId, id));
    }

    @PutMapping("/portfolio/{id}")
    public R<?> updatePortfolio(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id, @RequestBody Portfolio portfolio) {
        portfolioService.update(userId, id, portfolio);
        return R.ok();
    }

    @DeleteMapping("/portfolio/{id}")
    public R<?> deletePortfolio(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        portfolioService.delete(userId, id);
        return R.ok();
    }

    @GetMapping("/position/{portfolioId}")
    public R<List<Position>> getPositions(@RequestHeader("X-User-Id") Long userId,
                                          @PathVariable Long portfolioId,
                                          @RequestParam(required = false) Integer type) {
        return R.ok(portfolioService.getOwnedPositions(userId, portfolioId, type));
    }

    @PostMapping("/portfolio/{id}/refresh")
    public R<?> refreshPortfolio(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        portfolioService.refreshOwnedPortfolio(userId, id);
        return R.ok();
    }

    @GetMapping("/order/portfolio/{portfolioId}")
    public R<Page<TradeOrder>> listOrdersByPortfolio(@RequestHeader("X-User-Id") Long userId,
                                                     @PathVariable Long portfolioId,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        portfolioService.getOwnedById(userId, portfolioId);
        Page<TradeOrder> result = tradeOrderMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getPortfolioId, portfolioId)
                        .orderByDesc(TradeOrder::getCreatedAt));
        return R.ok(result);
    }

    @GetMapping("/footprint/list")
    public R<List<InvestmentFootprint>> myFootprints(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(footprintService.listByUser(userId));
    }

    @PutMapping("/footprint/{id}/visibility")
    public R<?> toggleFootprintVisibility(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        footprintService.toggleVisibility(userId, id);
        return R.ok();
    }

    @GetMapping("/footprint/user/{userId}")
    public R<List<InvestmentFootprint>> userPublicFootprints(@PathVariable Long userId) {
        return R.ok(footprintService.listPublicByUser(userId));
    }

    @GetMapping("/discover/portfolios")
    public R<Page<Portfolio>> discoverPortfolios(@RequestParam(required = false) String keyword,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return R.ok(portfolioService.searchPublic(keyword, page, size));
    }

    @GetMapping("/discover/footprints")
    public R<Page<InvestmentFootprint>> discoverFootprints(@RequestParam(required = false) String keyword,
                                                           @RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return R.ok(footprintService.searchPublic(keyword, page, size));
    }

    @GetMapping("/discover/user/{userId}/portfolios")
    public R<List<Portfolio>> userPublicPortfolios(@PathVariable Long userId) {
        return R.ok(portfolioService.listPublicByUser(userId));
    }

    @GetMapping("/discover/user/{userId}/footprints")
    public R<List<InvestmentFootprint>> discoverUserFootprints(@PathVariable Long userId) {
        return R.ok(footprintService.listPublicByUser(userId));
    }

    @PostMapping("/watchlist/group")
    public R<WatchlistGroup> createWatchlistGroup(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        return R.ok(watchlistService.createGroup(userId, (String) body.get("name")));
    }

    @GetMapping("/watchlist/group")
    public R<List<WatchlistGroup>> listWatchlistGroups(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(watchlistService.listGroups(userId));
    }

    @PutMapping("/watchlist/group/{id}")
    public R<?> renameWatchlistGroup(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id, @RequestBody Map<String, Object> body) {
        watchlistService.renameGroup(userId, id, (String) body.get("name"));
        return R.ok();
    }

    @DeleteMapping("/watchlist/group/{id}")
    public R<?> deleteWatchlistGroup(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        watchlistService.deleteGroup(userId, id);
        return R.ok();
    }

    @PostMapping("/watchlist/stock")
    public R<WatchlistStock> addWatchlistStock(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        return R.ok(watchlistService.addStock(userId,
                Long.parseLong(body.get("groupId").toString()),
                (String) body.get("code"),
                (String) body.get("name"),
                body.get("type") != null ? Integer.parseInt(body.get("type").toString()) : 2));
    }

    @DeleteMapping("/watchlist/stock/{id}")
    public R<?> removeWatchlistStock(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        watchlistService.removeStock(userId, id);
        return R.ok();
    }

    @GetMapping("/watchlist/stocks")
    public R<Map<String, Object>> listWatchlistStocks(@RequestHeader("X-User-Id") Long userId,
                                                      @RequestParam(required = false) Long groupId) {
        List<WatchlistStock> stocks = groupId != null
                ? watchlistService.listStocks(userId, groupId)
                : watchlistService.listAllStocks(userId);
        Map<String, Map<String, Object>> quotes = watchlistService.batchQuote(stocks);
        Map<String, Object> result = new HashMap<>();
        result.put("stocks", stocks);
        result.put("quotes", quotes);
        return R.ok(result);
    }

    @GetMapping("/watchlist/check/{code}")
    public R<Boolean> checkWatchlist(@RequestHeader("X-User-Id") Long userId, @PathVariable String code) {
        return R.ok(watchlistService.isWatched(userId, code));
    }

    @PostMapping("/admin/settle")
    public R<Integer> manualSettle() {
        int count = fundTradeService.settlePendingOrders();
        return R.ok(count);
    }
}
