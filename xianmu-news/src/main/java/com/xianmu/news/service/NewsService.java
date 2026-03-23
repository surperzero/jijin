package com.xianmu.news.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.news.entity.FlashNews;
import com.xianmu.news.entity.News;
import com.xianmu.news.mapper.FlashNewsMapper;
import com.xianmu.news.mapper.NewsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NewsService {

    private final NewsMapper newsMapper;
    private final FlashNewsMapper flashNewsMapper;

    public Page<News> listNews(int page, int size, Integer category) {
        Page<News> p = new Page<>(page, size);
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<>();
        if (category != null) {
            wrapper.eq(News::getCategory, category);
        }
        wrapper.orderByDesc(News::getPublishTime);
        return newsMapper.selectPage(p, wrapper);
    }

    public News getById(Long id) {
        return newsMapper.selectById(id);
    }

    public List<News> getRelatedNews(String stockCode) {
        return newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .like(News::getTags, stockCode)
                        .orderByDesc(News::getPublishTime)
                        .last("LIMIT 20"));
    }

    public List<FlashNews> getFlashNews() {
        return flashNewsMapper.selectList(
                new LambdaQueryWrapper<FlashNews>()
                        .orderByDesc(FlashNews::getPublishTime)
                        .last("LIMIT 50"));
    }
}
