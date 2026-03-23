package com.xianmu.news.crawler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xianmu.news.entity.FlashNews;
import com.xianmu.news.entity.News;
import com.xianmu.news.mapper.FlashNewsMapper;
import com.xianmu.news.mapper.NewsMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class NewsCrawler {

    private final NewsMapper newsMapper;
    private final FlashNewsMapper flashNewsMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String BASE_URL = "https://np-listapi.eastmoney.com/comm/web/getNewsByColumns";
    private static final String REFERER = "https://finance.eastmoney.com/";

    private String curlGet(String url, String referer) {
        try {
            String curlCmd = "curl -s -m 15 --compressed"
                    + " -H 'Referer: " + referer + "'"
                    + " -H 'User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'"
                    + " -H 'Accept: */*'"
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
            if (!finished) { process.destroyForcibly(); return null; }
            if (process.exitValue() != 0) return null;
            return body;
        } catch (Exception e) {
            log.error("curl执行异常: {}", url, e);
            return null;
        }
    }

    private String buildUrl(String column, int pageSize) {
        return BASE_URL + "?client=web&biz=web&column=" + column
                + "&pageSize=" + pageSize + "&page=1&req_trace=" + System.currentTimeMillis();
    }

    /**
     * 每30分钟抓取东方财富财经新闻
     */
    @Scheduled(fixedRate = 30 * 60 * 1000, initialDelay = 5000)
    public void crawlNews() {
        log.info("开始抓取财经新闻...");
        // column 350=财经要闻, 1350=财经导读, 1354=产经新闻, 467=重大事件, 1791=股票新闻, 353=科技, 466=基金
        crawlColumn("350", 3, 30);   // 宏观
        crawlColumn("1350", 3, 20);  // 宏观
        crawlColumn("1791", 1, 20);  // 股票
        crawlColumn("466", 2, 20);   // 基金
        crawlColumn("1354", 4, 20);  // 行业
        crawlColumn("467", 3, 20);   // 宏观-重大事件
        crawlColumn("353", 4, 20);   // 行业-科技
        log.info("财经新闻抓取完成");
    }

    /**
     * 每10分钟抓取快讯（用财经要闻当快讯源）
     */
    @Scheduled(fixedRate = 10 * 60 * 1000, initialDelay = 8000)
    public void crawlFlash() {
        log.info("开始抓取快讯...");
        crawlFlashFromColumn("350", 30);
        log.info("快讯抓取完成");
    }
    private void crawlColumn(String column, int category, int pageSize) {
        try {
            String url = buildUrl(column, pageSize);
            String body = curlGet(url, REFERER);
            if (body == null) { log.warn("抓取column={}返回空", column); return; }
            JsonNode root = objectMapper.readTree(body);
            JsonNode list = root.path("data").path("list");
            if (!list.isArray()) return;
            int count = 0;
            for (JsonNode item : list) {
                if (saveNewsItem(item, category)) count++;
            }
            log.info("column={} 新增{}条新闻", column, count);
        } catch (Exception e) {
            log.error("抓取column={}失败", column, e);
        }
    }

    private boolean saveNewsItem(JsonNode item, int category) {
        try {
            String title = item.path("title").asText("").trim();
            String url = item.path("url").asText("");
            if (title.isEmpty()) return false;

            // 用uniqueUrl或url去重
            String uniqueUrl = item.path("uniqueUrl").asText(url);
            if (!uniqueUrl.isEmpty()) {
                Long cnt = newsMapper.selectCount(new LambdaQueryWrapper<News>()
                        .eq(News::getSourceUrl, uniqueUrl));
                if (cnt > 0) return false;
            }

            String summary = item.path("summary").asText("");
            String source = item.path("mediaName").asText("东方财富");
            String showTime = item.path("showTime").asText("");

            News news = new News();
            news.setTitle(title);
            news.setContent(summary.isEmpty() ? title : summary);
            news.setSource(source);
            news.setSourceUrl(uniqueUrl.isEmpty() ? url : uniqueUrl);
            news.setCategory(category);
            news.setCreatedAt(LocalDateTime.now());
            try {
                news.setPublishTime(LocalDateTime.parse(showTime, FMT));
            } catch (Exception e) {
                news.setPublishTime(LocalDateTime.now());
            }
            newsMapper.insert(news);
            return true;
        } catch (Exception e) {
            log.warn("保存新闻失败: {}", item.path("title").asText(""), e);
            return false;
        }
    }
    private void crawlFlashFromColumn(String column, int pageSize) {
        try {
            String url = buildUrl(column, pageSize);
            String body = curlGet(url, REFERER);
            if (body == null) return;
            JsonNode root = objectMapper.readTree(body);
            JsonNode list = root.path("data").path("list");
            if (!list.isArray()) return;
            int count = 0;
            for (JsonNode item : list) {
                if (saveFlashItem(item)) count++;
            }
            log.info("快讯新增{}条", count);
        } catch (Exception e) {
            log.error("抓取快讯失败", e);
        }
    }

    private boolean saveFlashItem(JsonNode item) {
        try {
            String title = item.path("title").asText("").trim();
            String summary = item.path("summary").asText("").trim();
            String content = summary.isEmpty() ? title : summary;
            if (content.isEmpty()) return false;

            String uniqueUrl = item.path("uniqueUrl").asText(item.path("url").asText(""));
            // 用url去重
            if (!uniqueUrl.isEmpty()) {
                Long cnt = flashNewsMapper.selectCount(new LambdaQueryWrapper<FlashNews>()
                        .eq(FlashNews::getSource, uniqueUrl));
                if (cnt > 0) return false;
            }

            String showTime = item.path("showTime").asText("");
            FlashNews flash = new FlashNews();
            flash.setContent(content);
            flash.setSource(uniqueUrl.isEmpty() ? "东方财富" : uniqueUrl);
            flash.setImportance(1);
            flash.setCreatedAt(LocalDateTime.now());
            try {
                flash.setPublishTime(LocalDateTime.parse(showTime, FMT));
            } catch (Exception e) {
                flash.setPublishTime(LocalDateTime.now());
            }
            flashNewsMapper.insert(flash);
            return true;
        } catch (Exception e) {
            log.warn("保存快讯失败", e);
            return false;
        }
    }
}