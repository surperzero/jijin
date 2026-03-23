package com.xianmu.market.crawler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xianmu.market.entity.FundInfo;
import com.xianmu.market.entity.FundNavHistory;
import com.xianmu.market.mapper.FundInfoMapper;
import com.xianmu.market.mapper.FundNavHistoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Component
public class FundCrawler {

    private final RestTemplate restTemplate;
    private final FundInfoMapper fundInfoMapper;
    private final FundNavHistoryMapper fundNavHistoryMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FundCrawler(@Qualifier("eastMoneyRestTemplate") RestTemplate restTemplate,
                       FundInfoMapper fundInfoMapper,
                       FundNavHistoryMapper fundNavHistoryMapper) {
        this.restTemplate = restTemplate;
        this.fundInfoMapper = fundInfoMapper;
        this.fundNavHistoryMapper = fundNavHistoryMapper;
    }

    /**
     * 获取全部基金代码列表
     * 来源: http://fund.eastmoney.com/js/fundcode_search.js
     */
    public List<String[]> fetchFundCodeList() {
        List<String[]> result = new ArrayList<>();
        try {
            String url = "http://fund.eastmoney.com/js/fundcode_search.js";
            String body = restTemplate.getForObject(url, String.class);
            if (body == null) return result;

            int start = body.indexOf("[[");
            int end = body.lastIndexOf("]]") + 2;
            if (start < 0 || end < 2) return result;

            String jsonArray = body.substring(start, end);
            JsonNode arr = objectMapper.readTree(jsonArray);
            for (JsonNode item : arr) {
                String[] row = new String[]{
                        item.get(0).asText(),
                        item.get(2).asText(),
                        item.get(3).asText()
                };
                result.add(row);
            }
            log.info("获取基金代码列表成功，共 {} 只基金", result.size());
        } catch (Exception e) {
            log.error("获取基金代码列表失败", e);
        }
        return result;
    }

    /**
     * 获取基金实时估值
     * 来源: http://fundgz.1234567.com.cn/js/{fundCode}.js
     */
    public FundInfo fetchFundRealtime(String fundCode) {
        try {
            String url = "http://fundgz.1234567.com.cn/js/" + fundCode + ".js";
            String body = restTemplate.getForObject(url, String.class);
            if (body == null) return null;

            String json = extractJsonFromJsonp(body);
            if (json == null) return null;

            JsonNode node = objectMapper.readTree(json);
            FundInfo fund = new FundInfo();
            fund.setFundCode(node.path("fundcode").asText());
            fund.setFundName(node.path("name").asText());
            fund.setNav(parseBigDecimal(node.path("dwjz").asText()));
            fund.setNavDate(parseDate(node.path("jzrq").asText()));
            fund.setDayGrowth(parseBigDecimal(node.path("gszzl").asText()));
            fund.setStatus(1);
            return fund;
        } catch (Exception e) {
            log.error("获取基金 {} 实时估值失败", fundCode, e);
            return null;
        }
    }

    /**
     * 通过bash调用Git Bash的curl（绕过Java HTTP客户端反爬检测，避免Windows系统curl兼容性问题）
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
     * 获取基金历史净值（API单页上限20条，超过自动分页，最多80页）
     * 来源: http://api.fund.eastmoney.com/f10/lsjz
     */
    public List<FundNavHistory> fetchFundNavHistory(String fundCode, int pageSize) {
        List<FundNavHistory> result = new ArrayList<>();
        try {
            int maxPerPage = 20; // 东方财富lsjz API实际每页最多返回20条
            int maxPages = 80;   // 限制最大页数，避免超时（80页=1600条≈6.5年）
            int remaining = pageSize;
            int pageIndex = 1;

            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Referer", "http://fundf10.eastmoney.com/jjjz_" + fundCode + ".html");

            while (remaining > 0 && pageIndex <= maxPages) {
                int curSize = Math.min(remaining, maxPerPage);
                String url = "http://api.fund.eastmoney.com/f10/lsjz?fundCode=" + fundCode
                        + "&pageIndex=" + pageIndex + "&pageSize=" + curSize;

                String body;
                try {
                    org.springframework.http.HttpEntity<String> entity = new org.springframework.http.HttpEntity<>(headers);
                    body = restTemplate.exchange(url, org.springframework.http.HttpMethod.GET, entity, String.class).getBody();
                } catch (Exception e) {
                    log.warn("基金 {} 第{}页请求失败: {}", fundCode, pageIndex, e.getMessage());
                    break;
                }
                if (body == null || body.isEmpty()) break;

                JsonNode root = objectMapper.readTree(body);
                JsonNode list = root.path("Data").path("LSJZList");
                if (list.isMissingNode() || list.isEmpty()) {
                    if (pageIndex == 1) {
                        log.warn("基金 {} 历史净值API返回空数据, response={}", fundCode,
                                body.length() > 200 ? body.substring(0, 200) : body);
                    }
                    break;
                }
                int fetched = 0;
                for (JsonNode item : list) {
                    FundNavHistory nav = new FundNavHistory();
                    nav.setFundCode(fundCode);
                    nav.setNavDate(parseDate(item.path("FSRQ").asText()));
                    nav.setNav(parseBigDecimal(item.path("DWJZ").asText()));
                    nav.setAccNav(parseBigDecimal(item.path("LJJZ").asText()));
                    nav.setDayGrowth(parseBigDecimal(item.path("JZZZL").asText()));
                    result.add(nav);
                    fetched++;
                }
                remaining -= fetched;
                if (fetched < curSize) break; // API返回不足一页，说明已无更多数据
                pageIndex++;
            }
            if (pageIndex > maxPages) {
                log.info("基金 {} 历史净值达到最大页数限制({}页)，已获取 {} 条", fundCode, maxPages, result.size());
            } else {
                log.info("获取基金 {} 历史净值 {} 条", fundCode, result.size());
            }
        } catch (Exception e) {
            log.error("获取基金 {} 历史净值失败", fundCode, e);
        }
        return result;
    }

    /**
     * 获取基金详细信息（名称、经理、公司）
     * 来源: http://fund.eastmoney.com/pingzhongdata/{fundCode}.js
     */
    public void enrichFundInfo(FundInfo fund) {
        // 1. 从 pingzhongdata 获取基金名称、经理、收益率
        try {
            String url = "http://fund.eastmoney.com/pingzhongdata/" + fund.getFundCode() + ".js";
            String body = restTemplate.getForObject(url, String.class);
            if (body != null) {
                Pattern namePattern = Pattern.compile("var fS_name = \"([^\"]*)\";");
                Matcher m = namePattern.matcher(body);
                if (m.find() && (fund.getFundName() == null || fund.getFundName().isEmpty())) {
                    fund.setFundName(m.group(1));
                }

                // 经理信息在 Data_currentFundManager JSON 数组中
                Matcher managerMatcher = Pattern.compile("\"name\":\"([^\"]+)\"").matcher(body);
                if (managerMatcher.find()) {
                    fund.setManager(managerMatcher.group(1));
                }

                // 提取收益率: syl_1n=近1年, syl_1y=近1月, syl_1z=近1周
                Matcher ym = Pattern.compile("var syl_1n\\s*=\\s*\"([^\"]*)\";").matcher(body);
                if (ym.find()) fund.setYearGrowth(parseBigDecimal(ym.group(1)));

                Matcher mm = Pattern.compile("var syl_1y\\s*=\\s*\"([^\"]*)\";").matcher(body);
                if (mm.find()) fund.setMonthGrowth(parseBigDecimal(mm.group(1)));

                Matcher wm = Pattern.compile("var syl_1z\\s*=\\s*\"([^\"]*)\";").matcher(body);
                if (wm.find()) fund.setWeekGrowth(parseBigDecimal(wm.group(1)));
            }
        } catch (Exception e) {
            log.warn("获取基金 {} pingzhongdata失败", fund.getFundCode());
        }

        // 2. 从 jbgk 页面获取基金类型、成立日期、资产规模、公司、经理
        try {
            String jbgkUrl = "http://fundf10.eastmoney.com/jbgk_" + fund.getFundCode() + ".html";
            String html = curlGet(jbgkUrl, "http://fundf10.eastmoney.com/");
            if (html != null) {
                // 基金类型（HTML结构: 基金类型</th><td>...</td>）
                if (fund.getFundType() == null || fund.getFundType().isEmpty()) {
                    Matcher tm = Pattern.compile("基金类型</th>.*?<td[^>]*>(.*?)</td>", Pattern.DOTALL).matcher(html);
                    if (tm.find()) {
                        fund.setFundType(tm.group(1).replaceAll("<[^>]*>", "").trim());
                    }
                }
                // 成立日期（HTML结构: 成立日期/规模</th><td>2023年03月17日 / --</td>）
                if (fund.getEstablishDate() == null) {
                    Matcher em = Pattern.compile("成立日期[^<]*</th>.*?<td[^>]*>(.*?)</td>", Pattern.DOTALL).matcher(html);
                    if (em.find()) {
                        Matcher dm = Pattern.compile("(\\d{4})[-年](\\d{2})[-月](\\d{2})").matcher(em.group(1));
                        if (dm.find()) {
                            fund.setEstablishDate(LocalDate.parse(dm.group(1) + "-" + dm.group(2) + "-" + dm.group(3)));
                        }
                    }
                }
                // 资产规模（HTML结构: 资产规模</th><td>15.12亿元...</td>）
                if (fund.getFundSize() == null) {
                    Matcher sm = Pattern.compile("资产规模</th>.*?<td[^>]*>(.*?)</td>", Pattern.DOTALL).matcher(html);
                    if (sm.find()) {
                        Matcher vm = Pattern.compile("([\\d.]+)亿元").matcher(sm.group(1));
                        if (vm.find()) {
                            fund.setFundSize(parseBigDecimal(vm.group(1)));
                        }
                    }
                }
                // 基金管理人（公司）（HTML结构: 基金管理人</th><td><a>建信基金</a></td>）
                if (fund.getCompany() == null || fund.getCompany().isEmpty()) {
                    Matcher cm = Pattern.compile("基金管理人</th>.*?<td[^>]*>(.*?)</td>", Pattern.DOTALL).matcher(html);
                    if (cm.find()) {
                        fund.setCompany(cm.group(1).replaceAll("<[^>]*>", "").trim());
                    }
                }
                // 基金经理人（作为经理的兜底，HTML结构: 基金经理人</th><td><a>李博涵</a>、<a>程星烨</a></td>）
                if (fund.getManager() == null || fund.getManager().isEmpty()) {
                    Matcher mgr = Pattern.compile("基金经理人</th>.*?<td[^>]*>(.*?)</td>", Pattern.DOTALL).matcher(html);
                    if (mgr.find()) {
                        fund.setManager(mgr.group(1).replaceAll("<[^>]*>", "").trim());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("获取基金 {} 基本概况失败", fund.getFundCode());
        }

        // 3. 如果近一周收益率仍为空，从历史净值计算（取最近6个交易日）
        if (fund.getWeekGrowth() == null) {
            try {
                List<FundNavHistory> navList = fetchFundNavHistory(fund.getFundCode(), 6);
                if (navList.size() >= 2) {
                    BigDecimal latest = navList.get(0).getNav();
                    BigDecimal weekAgo = navList.get(navList.size() - 1).getNav();
                    if (latest != null && weekAgo != null && weekAgo.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal weekGrowth = latest.subtract(weekAgo)
                                .divide(weekAgo, 4, java.math.RoundingMode.HALF_UP)
                                .multiply(new BigDecimal("100"));
                        fund.setWeekGrowth(weekGrowth);
                    }
                }
            } catch (Exception e) {
                log.warn("计算基金 {} 近一周收益率失败", fund.getFundCode());
            }
        }
    }

    /**
     * 批量同步基金数据到数据库
     */
    public void syncFunds(int limit) {
        List<String[]> codeList = fetchFundCodeList();
        int count = 0;
        for (String[] row : codeList) {
            if (count >= limit) break;
            String code = row[0];
            String name = row[1];
            String type = row[2];

            try {
                FundInfo fund = fetchFundRealtime(code);
                if (fund == null) {
                    fund = new FundInfo();
                    fund.setFundCode(code);
                    fund.setFundName(name);
                }
                fund.setFundType(type);
                enrichFundInfo(fund);

                FundInfo existing = fundInfoMapper.selectOne(
                        new LambdaQueryWrapper<FundInfo>().eq(FundInfo::getFundCode, code));
                if (existing != null) {
                    fund.setId(existing.getId());
                    fundInfoMapper.updateById(fund);
                } else {
                    fundInfoMapper.insert(fund);
                }
                count++;

                List<FundNavHistory> navList = fetchFundNavHistory(code, 30);
                for (FundNavHistory nav : navList) {
                    try {
                        fundNavHistoryMapper.insert(nav);
                    } catch (Exception ignored) {}
                }

                Thread.sleep(200);
            } catch (Exception e) {
                log.warn("同步基金 {} 失败: {}", code, e.getMessage());
            }
        }
        log.info("基金数据同步完成，共同步 {} 只", count);
    }

    private String extractJsonFromJsonp(String jsonp) {
        int start = jsonp.indexOf('(');
        int end = jsonp.lastIndexOf(')');
        if (start >= 0 && end > start) {
            return jsonp.substring(start + 1, end);
        }
        return null;
    }

    private BigDecimal parseBigDecimal(String value) {
        try {
            if (value == null || value.isEmpty() || value.equals("--")) return null;
            return new BigDecimal(value);
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        try {
            if (value == null || value.isEmpty()) return null;
            return LocalDate.parse(value);
        } catch (Exception e) {
            return null;
        }
    }
}
