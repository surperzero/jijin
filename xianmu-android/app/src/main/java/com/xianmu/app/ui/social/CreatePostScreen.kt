package com.xianmu.app.ui.social

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.remote.SocialApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreatePostViewModel @Inject constructor(private val socialApi: SocialApi) : ViewModel() {
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    suspend fun publish(content: String): Boolean {
        _loading.value = true
        return try {
            val res = socialApi.publishPost(mapOf("content" to content))
            res.code == 200
        } catch (_: Exception) { false }
        .also { _loading.value = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(onBack: () -> Unit, onCreated: () -> Unit, viewModel: CreatePostViewModel = hiltViewModel()) {
    var content by remember { mutableStateOf("") }
    val loading by viewModel.loading.collectAsState()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("发帖") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } },
                actions = {
                    TextButton(
                        onClick = {
                            scope.launch { if (viewModel.publish(content)) onCreated() }
                        },
                        enabled = content.isNotBlank() && !loading
                    ) { Text("发布", color = if (content.isNotBlank()) Color(0xFF409EFF) else Color.Gray) }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                placeholder = { Text("分享你的投资心得...") },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color(0xFFDCDFE6),
                    focusedBorderColor = Color(0xFF409EFF)
                )
            )
            Spacer(Modifier.height(12.dp))
            Text("${content.length}/500", fontSize = 12.sp, color = Color.Gray)
        }
    }
}
