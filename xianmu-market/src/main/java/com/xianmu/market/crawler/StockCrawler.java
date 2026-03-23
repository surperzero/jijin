package com.xianmu.market.crawler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xianmu.market.entity.KlineDaily;
import com.xianmu.market.entity.StockInfo;
import com.xianmu.market.mapper.KlineDailyMapper;
import com.xianmu.market.mapper.StockInfoMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
public class StockCrawler {

    private final StockInfoMapper stockInfoMapper;
    private final KlineDailyMapper klineDailyMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final org.springframework.web.client.RestTemplate eastMoneyRestTemplate;

    public StockCrawler(StockInfoMapper stockInfoMapper,
                        KlineDailyMapper klineDailyMapper,
                        @Qualifier("eastMoneyRestTemplate") org.springframework.web.client.RestTemplate eastMoneyRestTemplate) {
        this.stockInfoMapper = stockInfoMapper;
        this.klineDailyMapper = klineDailyMapper;
        this.eastMoneyRestTemplate = eastMoneyRestTemplate;
    }

    /**
     * 通过bash调用Git Bash的curl（绕过Java TLS指纹检测，避免Windows系统curl兼容性问题）
     */
    private String curlGet(String url, String referer) {
        try {
            String curlCmd = "curl -s -m 15 --compressed"
                    + " -H 'Referer: " + referer + "'"
                    + " -H 'User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'"
                    + " -H 'Accept: */*'"
                    + " -H 'Accept-Language: zh-CN,zh;q=0.9'"
                    + " '" + url + "'";
            ProcessBuilder pb = new ProcessBuilder("D:\\study\\Git\\bin\\bash.exe", "-c", curlCmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String body;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                body = reader.lines().collect(Collectors.joining("\n"));
            }
            boolean finished = process.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("curl请求超时: {}", url);
                return null;
            }
            if (process.exitValue() != 0) {
                log.warn("curl请求失败, exitCode={}, body={}, url={}", process.exitValue(),
                        body.length() > 200 ? body.substring(0, 200) : body, url);
                return null;
            }
            return body;
        } catch (Exception e) {
            log.error("curl执行异常: {}", url, e);
            return null;
        }
    }

    /**
     * 获取沪深A股列表（使用新浪财经API，push2不稳定）
     */
    public List<StockInfo> fetchStockList(int page, int size) {
        List<StockInfo> result = new ArrayList<>();
        try {
            String url = "http://vip.stock.finance.sina.com.cn/quotes_service/api/json_v2.php/Market_Center.getHQNodeData"
                    + "?page=" + page + "&num=" + size
                    + "&sort=changepercent&asc=0&node=hs_a";

            String body = curlGet(url, "http://finance.sina.com.cn/");
            if (body == null || body.isEmpty()) return result;

            JsonNode arr = objectMapper.readTree(body);
            for (JsonNode item : arr) {
                String symbol = item.path("symbol").asText();
                String market;
                if (symbol.startsWith("sh")) market = "SH";
                else if (symbol.startsWith("sz")) market = "SZ";
                else market = "BJ";

                StockInfo stock = new StockInfo();
                stock.setStockCode(item.path("code").asText());
                stock.setStockName(item.path("name").asText());
                stock.setMarket(market);
                stock.setCurrentPrice(parseBigDecimal(item.path("trade").asText()));
                stock.setChangePct(parseBigDecimal(String.valueOf(item.path("changepercent").asDouble())));
                stock.setVolume(item.path("volume").asLong());
                stock.setTurnover(parseBigDecimal(String.valueOf(item.path("amount").asDouble())));
                // mktcap单位是万元，转换为亿
                double mktcap = item.path("mktcap").asDouble();
                stock.setMarketCap(mktcap > 0 ? new BigDecimal(mktcap).divide(new BigDecimal("10000"), 2, RoundingMode.HALF_UP) : null);
                stock.setPeRatio(parseBigDecimal(String.valueOf(item.path("per").asDouble())));
                stock.setPbRatio(parseBigDecimal(String.valueOf(item.path("pb").asDouble())));
                stock.setStatus(1);
                result.add(stock);
            }
            log.info("获取股票列表成功，第{}页共{}条", page, result.size());
        } catch (Exception e) {
            log.error("获取股票列表失败", e);
        }
        return result;
    }

    /**
     * 获取股票K线数据（使用东方财富API）
     */
    public List<KlineDaily> fetchStockKline(String code, int market, int limit) {
        return fetchStockKlineEastMoney(code, market, 101, limit);
    }

    /**
     * 从东方财富API获取K线数据
     * @param klt 101=日线, 102=周线, 103=月线
     */
    public List<KlineDaily> fetchStockKlineEastMoney(String code, int market, int klt, int limit) {
        List<KlineDaily> result = new ArrayList<>();
        try {
            String secid = market + "." + code;
            String url = "http://push2his.eastmoney.com/api/qt/stock/kline/get"
                    + "?secid=" + secid + "&klt=" + klt + "&fqt=1&lmt=" + limit
                    + "&end=20500101&fields1=f1,f2,f3,f4,f5,f6"
                    + "&fields2=f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61";

            String body = eastMoneyRestTemplate.getForObject(url, String.class);
            if (body == null || body.isEmpty()) return result;

            JsonNode root = objectMapper.readTree(body);
            JsonNode klines = root.path("data").path("klines");
            if (!klines.isArray()) return result;

            int type = klt == 101 ? 2 : (klt == 102 ? 3 : 4);
            for (JsonNode item : klines) {
                String[] parts = item.asText().split(",");
                if (parts.length < 7) continue;

                KlineDaily kline = new KlineDaily();
                kline.setCode(code);
                kline.setType(type);
                kline.setTradeDate(LocalDate.parse(parts[0]));
                kline.setOpenPrice(parseBigDecimal(parts[1]));
                kline.setClosePrice(parseBigDecimal(parts[2]));
                kline.setHighPrice(parseBigDecimal(parts[3]));
                kline.setLowPrice(parseBigDecimal(parts[4]));
                kline.setVolume(Long.parseLong(parts[5]));
                kline.setTurnover(parseBigDecimal(parts[6]));
                result.add(kline);
            }
            result.sort((a, b) -> a.getTradeDate().compareTo(b.getTradeDate()));
            log.info("获取股票 {} K线数据(klt={}) {} 条", code, klt, result.size());
        } catch (Exception e) {
            log.error("获取股票 {} K线失败(klt={})", code, klt, e);
        }
        return result;
    }

    /**
     * 获取大盘指数行情（使用新浪财经简化接口）
     */
    public List<StockInfo> fetchIndexList() {
        List<StockInfo> result = new ArrayList<>();
        try {
            String url = "http://hq.sinajs.cn/list=s_sh000001,s_sz399001,s_sz399006,s_sh000300,s_sh000016,s_sh000905";
            String body = curlGet(url, "http://finance.sina.com.cn/");
            if (body == null || body.isEmpty()) return result;

            // 指数名称硬编码（API返回GBK编码会乱码）
            String[][] indexMeta = {
                    {"000001", "上证指数"}, {"399001", "深证成指"}, {"399006", "创业板指"},
                    {"000300", "沪深300"}, {"000016", "上证50"}, {"000905", "中证500"}
            };

            String[] lines = body.split("\n");
            int i = 0;
            for (String line : lines) {
                // 格式: var hq_str_s_sh000001="名称,价格,涨跌额,涨跌幅,成交量(万手),成交额(万元)";
                int q1 = line.indexOf('"');
                int q2 = line.lastIndexOf('"');
                if (q1 < 0 || q2 <= q1) continue;
                String[] parts = line.substring(q1 + 1, q2).split(",");
                if (parts.length < 4) continue;

                StockInfo index = new StockInfo();
                if (i < indexMeta.length) {
                    index.setStockCode(indexMeta[i][0]);
                    index.setStockName(indexMeta[i][1]);
                }
                index.setCurrentPrice(parseBigDecimal(parts[1]));
                index.setChangePct(parseBigDecimal(parts[3]));
                if (parts.length >= 6) {
                    // 成交额单位万元，转亿
                    BigDecimal amount = parseBigDecimal(parts[5]);
                    if (amount != null) {
                        index.setTurnover(amount.divide(new BigDecimal("10000"), 2, RoundingMode.HALF_UP));
                    }
                }
                index.setMarket("INDEX");
                index.setStatus(1);
                result.add(index);
                i++;
            }
            log.info("获取大盘指数成功，共{}条", result.size());
        } catch (Exception e) {
            log.error("获取大盘指数失败", e);
        }
        return result;
    }

    /**
     * 批量同步股票数据到数据库
     */
    public void syncStocks(int pages) {
        int total = 0;
        for (int p = 1; p <= pages; p++) {
            List<StockInfo> stocks = fetchStockList(p, 50);
            for (StockInfo stock : stocks) {
                try {
                    StockInfo existing = stockInfoMapper.selectOne(
                            new LambdaQueryWrapper<StockInfo>()
                                    .eq(StockInfo::getStockCode, stock.getStockCode()));
                    if (existing != null) {
                        stock.setId(existing.getId());
                        stockInfoMapper.updateById(stock);
                    } else {
                        stockInfoMapper.insert(stock);
                    }
                    total++;
                } catch (Exception e) {
                    log.warn("同步股票 {} 失败", stock.getStockCode());
                }
            }
            try { Thread.sleep(300); } catch (InterruptedException ignored) {}
        }
        log.info("股票数据同步完成，共同步 {} 只", total);
    }

    /**
     * 同步指定股票的K线数据
     */
    public void syncKline(String code, int market, int limit) {
        List<KlineDaily> klines = fetchStockKline(code, market, limit);
        for (KlineDaily kline : klines) {
            try {
                klineDailyMapper.insert(kline);
            } catch (Exception ignored) {}
        }
    }

    /**
     * 获取股票分时数据（东方财富trends2 API）
     */
    public Map<String, Object> fetchStockTrends(String code, int market) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> points = new ArrayList<>();
        result.put("trends", points);
        try {
            String secid = market + "." + code;
            String url = "http://push2his.eastmoney.com/api/qt/stock/trends2/get"
                    + "?secid=" + secid
                    + "&fields1=f1,f2,f3,f4,f5,f6,f7,f8,f9,f10,f11,f12,f13"
                    + "&fields2=f51,f52,f53,f54,f55,f56,f57,f58";

            String body = eastMoneyRestTemplate.getForObject(url, String.class);
            if (body == null || body.isEmpty()) return result;

            JsonNode root = objectMapper.readTree(body);
            JsonNode data = root.path("data");
            BigDecimal preClose = parseBigDecimal(data.path("preClose").asText());
            result.put("preClose", preClose);

            JsonNode trends = data.path("trends");
            if (!trends.isArray()) return result;

            for (JsonNode item : trends) {
                try {
                    String[] parts = item.asText().split(",");
                    if (parts.length < 6) continue;
                    Map<String, Object> point = new HashMap<>();
                    point.put("time", parts[0]);
                    point.put("price", parseBigDecimal(parts[1]));
                    point.put("avgPrice", parseBigDecimal(parts[2]));
                    BigDecimal vol = parseBigDecimal(parts[3]);
                    point.put("volume", vol != null ? vol.longValue() : 0L);
                    point.put("amount", parseBigDecimal(parts[4]));
                    points.add(point);
                } catch (Exception e) {
                    log.warn("解析分时数据点失败: {}", item.asText());
                }
            }
            log.info("获取股票 {} 分时数据 {} 条", code, points.size());
        } catch (Exception e) {
            log.error("获取股票 {} 分时数据失败", code, e);
        }
        return result;
    }

    /**
     * 从东方财富API获取股票行业板块信息
     */
    public void enrichStockSectorIndustry(StockInfo stock) {
        try {
            int market = "SH".equals(stock.getMarket()) ? 1 : 0;
            String secid = market + "." + stock.getStockCode();
            String url = "http://push2.eastmoney.com/api/qt/stock/get"
                    + "?secid=" + secid + "&fields=f127,f128";

            String body = eastMoneyRestTemplate.getForObject(url, String.class);
            if (body == null || body.isEmpty()) return;

            JsonNode data = objectMapper.readTree(body).path("data");
            String industry = data.path("f127").asText(null);
            String sector = data.path("f128").asText(null);

            if (industry != null && !industry.equals("-") && !industry.isEmpty()) {
                stock.setIndustry(industry);
            }
            if (sector != null && !sector.equals("-") && !sector.isEmpty()) {
                stock.setSector(sector);
            }
            log.info("获取股票 {} 行业板块: industry={}, sector={}", stock.getStockCode(), industry, sector);
        } catch (Exception e) {
            log.warn("获取股票 {} 行业板块信息失败", stock.getStockCode(), e);
        }
    }

    private BigDecimal parseBigDecimal(String value) {
        try {
            if (value == null || value.isEmpty() || value.equals("-") || value.equals("--")) return null;
            return new BigDecimal(value);
        } catch (Exception e) {
            return null;
        }
    }

}
