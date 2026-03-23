package com.xianmu.app.ui.news

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.remote.NewsApi
import com.xianmu.app.data.remote.NewsItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewsViewModel @Inject constructor(private val newsApi: NewsApi) : ViewModel() {
    private val _news = MutableStateFlow<List<NewsItem>>(emptyList())
    val news = _news.asStateFlow()
    private var page = 1

    suspend fun load() {
        try {
            val res = newsApi.getNewsList(page, 20)
            if (res.code == 200) _news.value = res.data?.records ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun loadMore() {
        page++
        try {
            val res = newsApi.getNewsList(page, 20)
            if (res.code == 200) _news.value = _news.value + (res.data?.records ?: emptyList())
        } catch (_: Exception) { page-- }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(onBack: () -> Unit, viewModel: NewsViewModel = hiltViewModel()) {
    val news by viewModel.news.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("资讯") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(news) { item ->
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(item.title, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(6.dp))
                    if (item.summary.isNotBlank()) {
                        Text(item.summary, fontSize = 13.sp, color = Color.Gray, lineHeight = 20.sp, maxLines = 2)
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(item.source, fontSize = 12.sp, color = Color(0xFF409EFF))
                        Text(item.publishTime?.substring(0, 16)?.replace("T", " ") ?: "", fontSize = 12.sp, color = Color.Gray)
                    }
                }
                Divider(color = Color(0xFFEBEEF5), modifier = Modifier.padding(horizontal = 16.dp))
            }
            item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { scope.launch { viewModel.loadMore() } }) {
                        Text("加载更多", color = Color(0xFF409EFF))
                    }
                }
            }
        }
    }
}
