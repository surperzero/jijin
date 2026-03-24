package com.xianmu.news.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.news.crawler.NewsCrawler;
import com.xianmu.news.entity.FlashNews;
import com.xianmu.news.entity.News;
import com.xianmu.news.service.NewsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/news")
@RequiredArgsConstructor
public class NewsController {

    private static final String NEWS_NOT_FOUND = "News not found";
    private static final String CRAWL_COMPLETED = "Crawl completed";

    private final NewsService newsService;
    private final NewsCrawler newsCrawler;

    @GetMapping("/list")
    public R<Page<News>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Integer category) {
        return R.ok(newsService.listNews(page, size, category));
    }

    @GetMapping("/{id}")
    public R<News> get(@PathVariable Long id) {
        News news = newsService.getById(id);
        return news != null ? R.ok(news) : R.fail(NEWS_NOT_FOUND);
    }

    @GetMapping("/related/{stockCode}")
    public R<List<News>> related(@PathVariable String stockCode) {
        return R.ok(newsService.getRelatedNews(stockCode));
    }

    @GetMapping("/flash")
    public R<List<FlashNews>> flash() {
        return R.ok(newsService.getFlashNews());
    }

    @PostMapping("/crawl")
    public R<String> crawl() {
        newsCrawler.crawlNews();
        newsCrawler.crawlFlash();
        return R.ok(CRAWL_COMPLETED);
    }
}
