package com.xianmu.app.ui.social

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.model.Comment
import com.xianmu.app.data.model.Post
import com.xianmu.app.data.remote.SocialApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PostDetailViewModel @Inject constructor(
    private val socialApi: SocialApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val postId: Long = savedStateHandle["id"] ?: 0L
    private val _post = MutableStateFlow<Post?>(null)
    val post = _post.asStateFlow()
    private val _comments = MutableStateFlow<List<Comment>>(emptyList())
    val comments = _comments.asStateFlow()

    suspend fun load() {
        try {
            val res = socialApi.getPostDetail(postId)
            if (res.code == 200) _post.value = res.data
        } catch (_: Exception) {}
        try {
            val res = socialApi.getComments(postId, 1, 50)
            if (res.code == 200) _comments.value = res.data?.records ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun addComment(content: String) {
        try {
            val res = socialApi.addComment(postId, mapOf("content" to content))
            if (res.code == 200) load()
        } catch (_: Exception) {}
    }

    suspend fun toggleLike() {
        val p = _post.value ?: return
        try {
            if (p.liked) socialApi.unlikePost(postId) else socialApi.likePost(postId)
            _post.value = p.copy(liked = !p.liked, likeCount = if (p.liked) p.likeCount - 1 else p.likeCount + 1)
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(postId: Long, onBack: () -> Unit, viewModel: PostDetailViewModel = hiltViewModel()) {
    val post by viewModel.post.collectAsState()
    val comments by viewModel.comments.collectAsState()
    var commentText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("帖子详情") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 帖子内容
                post?.let { p ->
                    item {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(Modifier.size(40.dp), shape = CircleShape, color = Color(0xFF409EFF).copy(alpha = 0.15f)) {
                                    Icon(Icons.Default.Person, null, Modifier.padding(8.dp), tint = Color(0xFF409EFF))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(p.nickname ?: "用户${p.userId}", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                    Text(p.createdAt?.substring(0, 16)?.replace("T", " ") ?: "", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(p.content, fontSize = 15.sp, lineHeight = 24.sp)
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Visibility, null, Modifier.size(16.dp), tint = Color.Gray)
                                    Spacer(Modifier.width(4.dp))
                                    Text("${p.viewCount}", fontSize = 12.sp, color = Color.Gray)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.let { m -> m }
                                ) {
                                    IconButton(onClick = { scope.launch { viewModel.toggleLike() } }, Modifier.size(24.dp)) {
                                        Icon(
                                            if (p.liked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp, null,
                                            Modifier.size(16.dp), tint = if (p.liked) Color(0xFF409EFF) else Color.Gray
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text("${p.likeCount}", fontSize = 12.sp, color = if (p.liked) Color(0xFF409EFF) else Color.Gray)
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Divider(color = Color(0xFFEBEEF5))
                            Spacer(Modifier.height(12.dp))
                            Text("评论 (${comments.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
                // 评论列表
                if (comments.isEmpty()) {
                    item { Text("暂无评论", color = Color.Gray, fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp)) }
                }
                items(comments) { comment ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Surface(Modifier.size(32.dp), shape = CircleShape, color = Color(0xFFE6A23C).copy(alpha = 0.15f)) {
                            Icon(Icons.Default.Person, null, Modifier.padding(6.dp), tint = Color(0xFFE6A23C))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row {
                                Text(comment.nickname ?: "用户${comment.userId}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.width(8.dp))
                                Text(comment.createdAt?.substring(0, 16)?.replace("T", " ") ?: "", fontSize = 11.sp, color = Color.Gray)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(comment.content, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
            // 评论输入
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commentText, onValueChange = { commentText = it },
                    modifier = Modifier.weight(1f), placeholder = { Text("写评论...") },
                    shape = RoundedCornerShape(24.dp), singleLine = true
                )
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = {
                    if (commentText.isNotBlank()) {
                        val text = commentText; commentText = ""
                        scope.launch { viewModel.addComment(text) }
                    }
                }) { Icon(Icons.Default.Send, "发送", tint = Color(0xFF409EFF)) }
            }
        }
    }
}
