package com.xianmu.app.data.model

data class Post(
    val id: Long = 0,
    val userId: Long = 0,
    val nickname: String? = null,
    val content: String = "",
    val viewCount: Int = 0,
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val liked: Boolean = false,
    val createdAt: String? = null
)

data class Comment(
    val id: Long = 0,
    val postId: Long = 0,
    val userId: Long = 0,
    val nickname: String? = null,
    val content: String = "",
    val createdAt: String? = null
)

data class FlashNews(
    val id: Long = 0,
    val content: String = "",
    val source: String? = null,
    val importance: Int = 1,
    val publishTime: String? = null
)
