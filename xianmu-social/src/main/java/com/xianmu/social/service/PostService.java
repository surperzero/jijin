package com.xianmu.social.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.social.entity.Comment;
import com.xianmu.social.entity.Like;
import com.xianmu.social.entity.Post;
import com.xianmu.social.mapper.CommentMapper;
import com.xianmu.social.mapper.LikeMapper;
import com.xianmu.social.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private static final String POST_NOT_FOUND = "Post not found";

    private final PostMapper postMapper;
    private final CommentMapper commentMapper;
    private final LikeMapper likeMapper;

    public Post publish(Long userId, String content, String images, Long topicId, Long portfolioId) {
        Post post = new Post();
        post.setUserId(userId);
        post.setContent(content);
        post.setImages(images);
        post.setTopicId(topicId);
        post.setPortfolioId(portfolioId);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setStatus(1);
        postMapper.insert(post);
        return post;
    }

    public Page<Post> listPosts(int page, int size) {
        return postMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<Post>()
                        .eq(Post::getStatus, 1)
                        .orderByDesc(Post::getCreatedAt));
    }

    public Post getById(Long id) {
        Post post = postMapper.selectById(id);
        if (post != null) {
            post.setViewCount(post.getViewCount() + 1);
            postMapper.updateById(post);
        }
        return post;
    }

    public void delete(Long userId, Long id) {
        Post post = postMapper.selectById(id);
        if (post == null || !post.getUserId().equals(userId)) {
            throw new BusinessException(POST_NOT_FOUND);
        }
        post.setStatus(0);
        postMapper.updateById(post);
    }

    public Comment addComment(Long userId, Long postId, Long parentId, String content) {
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setParentId(parentId != null ? parentId : 0L);
        comment.setContent(content);
        comment.setLikeCount(0);
        comment.setStatus(1);
        commentMapper.insert(comment);

        Post post = postMapper.selectById(postId);
        if (post != null) {
            post.setCommentCount(post.getCommentCount() + 1);
            postMapper.updateById(post);
        }
        return comment;
    }

    public List<Comment> getComments(Long postId) {
        return commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getPostId, postId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreatedAt));
    }

    public void like(Long userId, Long targetId, Integer targetType) {
        Like existing = likeMapper.selectOne(new LambdaQueryWrapper<Like>()
                .eq(Like::getUserId, userId)
                .eq(Like::getTargetId, targetId)
                .eq(Like::getTargetType, targetType));
        if (existing != null) {
            return;
        }

        Like like = new Like();
        like.setUserId(userId);
        like.setTargetId(targetId);
        like.setTargetType(targetType);
        likeMapper.insert(like);

        if (targetType == 1) {
            Post post = postMapper.selectById(targetId);
            if (post != null) {
                post.setLikeCount(post.getLikeCount() + 1);
                postMapper.updateById(post);
            }
        } else if (targetType == 2) {
            Comment comment = commentMapper.selectById(targetId);
            if (comment != null) {
                comment.setLikeCount(comment.getLikeCount() + 1);
                commentMapper.updateById(comment);
            }
        }
    }

    public void unlike(Long userId, Long targetId, Integer targetType) {
        likeMapper.delete(new LambdaQueryWrapper<Like>()
                .eq(Like::getUserId, userId)
                .eq(Like::getTargetId, targetId)
                .eq(Like::getTargetType, targetType));

        if (targetType == 1) {
            Post post = postMapper.selectById(targetId);
            if (post != null && post.getLikeCount() > 0) {
                post.setLikeCount(post.getLikeCount() - 1);
                postMapper.updateById(post);
            }
        } else if (targetType == 2) {
            Comment comment = commentMapper.selectById(targetId);
            if (comment != null && comment.getLikeCount() > 0) {
                comment.setLikeCount(comment.getLikeCount() - 1);
                commentMapper.updateById(comment);
            }
        }
    }
}
