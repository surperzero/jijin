package com.xianmu.social.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xianmu.common.result.R;
import com.xianmu.social.entity.Comment;
import com.xianmu.social.entity.Post;
import com.xianmu.social.service.FollowService;
import com.xianmu.social.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/social")
@RequiredArgsConstructor
public class SocialController {

    private static final String POST_NOT_FOUND = "Post not found";

    private final PostService postService;
    private final FollowService followService;

    @PostMapping("/post")
    public R<Post> publishPost(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        return R.ok(postService.publish(
                userId,
                (String) body.get("content"),
                (String) body.get("images"),
                body.get("topicId") != null ? Long.parseLong(body.get("topicId").toString()) : null,
                body.get("portfolioId") != null ? Long.parseLong(body.get("portfolioId").toString()) : null));
    }

    @GetMapping("/post/list")
    public R<Page<Post>> listPosts(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return R.ok(postService.listPosts(page, size));
    }

    @GetMapping("/post/{id}")
    public R<Post> getPost(@PathVariable Long id) {
        Post post = postService.getById(id);
        return post != null ? R.ok(post) : R.fail(POST_NOT_FOUND);
    }

    @DeleteMapping("/post/{id}")
    public R<?> deletePost(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        postService.delete(userId, id);
        return R.ok();
    }

    @PostMapping("/post/{id}/comment")
    public R<Comment> addComment(@RequestHeader("X-User-Id") Long userId,
                                 @PathVariable Long id,
                                 @RequestBody Map<String, Object> body) {
        return R.ok(postService.addComment(
                userId,
                id,
                body.get("parentId") != null ? Long.parseLong(body.get("parentId").toString()) : null,
                (String) body.get("content")));
    }

    @GetMapping("/post/{id}/comments")
    public R<List<Comment>> getComments(@PathVariable Long id) {
        return R.ok(postService.getComments(id));
    }

    @PostMapping("/post/{id}/like")
    public R<?> likePost(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        postService.like(userId, id, 1);
        return R.ok();
    }

    @DeleteMapping("/post/{id}/like")
    public R<?> unlikePost(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        postService.unlike(userId, id, 1);
        return R.ok();
    }

    @PostMapping("/comment/{id}/like")
    public R<?> likeComment(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        postService.like(userId, id, 2);
        return R.ok();
    }

    @DeleteMapping("/comment/{id}/like")
    public R<?> unlikeComment(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        postService.unlike(userId, id, 2);
        return R.ok();
    }

    @PostMapping("/follow/{targetUserId}")
    public R<?> follow(@RequestHeader("X-User-Id") Long userId, @PathVariable Long targetUserId) {
        followService.follow(userId, targetUserId);
        return R.ok();
    }

    @DeleteMapping("/follow/{targetUserId}")
    public R<?> unfollow(@RequestHeader("X-User-Id") Long userId, @PathVariable Long targetUserId) {
        followService.unfollow(userId, targetUserId);
        return R.ok();
    }

    @GetMapping("/follow/list")
    public R<List<Long>> getFollowList(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(followService.getFollowingIds(userId));
    }

    @GetMapping("/fans/list")
    public R<List<Long>> getFansList(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(followService.getFansIds(userId));
    }
}
