package com.xianmu.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.model.Post
import com.xianmu.app.data.remote.SocialApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.navigation.NavController
import com.xianmu.app.ui.navigation.NavRoutes
import javax.inject.Inject

@HiltViewModel
class SocialViewModel @Inject constructor(private val socialApi: SocialApi) : ViewModel() {
    private val _posts = MutableStateFlow<List<Post>>(emptyList())
    val posts = _posts.asStateFlow()

    suspend fun load() {
        try {
            val res = socialApi.getPostList(1, 20)
            if (res.code == 200) _posts.value = res.data?.records ?: emptyList()
        } catch (_: Exception) {}
    }
}

@Composable
fun SocialTab(viewModel: SocialViewModel = hiltViewModel(), rootNavController: NavController) {
    val posts by viewModel.posts.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { rootNavController.navigate(NavRoutes.CREATE_POST) },
                containerColor = Color(0xFF409EFF)
            ) {
                Icon(Icons.Default.Edit, "发帖", tint = Color.White)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("社区动态", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            if (posts.isEmpty()) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F7FA))
                    ) {
                        Text("暂无动态，快来发第一条吧", Modifier.padding(24.dp), color = Color.Gray, fontSize = 14.sp)
                    }
                }
            }
            items(posts) { post ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { rootNavController.navigate("post/${post.id}") },
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        // 用户信息行
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = Color(0xFF409EFF).copy(alpha = 0.15f)
                            ) {
                                Icon(
                                    Icons.Default.Person, null,
                                    modifier = Modifier.padding(8.dp),
                                    tint = Color(0xFF409EFF)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("用户${post.userId}", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    post.createdAt?.substring(0, 16)?.replace("T", " ") ?: "",
                                    fontSize = 11.sp, color = Color.Gray
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // 内容
                        Text(post.content, fontSize = 14.sp, lineHeight = 22.sp)

                        Spacer(Modifier.height(12.dp))

                        // 底部交互栏
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                                Spacer(Modifier.width(4.dp))
                                Text("${post.viewCount}", fontSize = 12.sp, color = Color.Gray)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                                Spacer(Modifier.width(4.dp))
                                Text("${post.commentCount}", fontSize = 12.sp, color = Color.Gray)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.ThumbUp, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                                Spacer(Modifier.width(4.dp))
                                Text("${post.likeCount}", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}
