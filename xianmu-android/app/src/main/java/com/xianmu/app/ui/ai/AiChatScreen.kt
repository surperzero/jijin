package com.xianmu.app.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.xianmu.app.data.remote.AiApi
import com.xianmu.app.data.remote.AiChatMessage
import com.xianmu.app.data.remote.AiChatSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiChatViewModel @Inject constructor(private val aiApi: AiApi) : ViewModel() {
    private val _sessions = MutableStateFlow<List<AiChatSession>>(emptyList())
    val sessions = _sessions.asStateFlow()
    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()
    private val _currentSessionId = MutableStateFlow<Long?>(null)
    val currentSessionId = _currentSessionId.asStateFlow()
    private val _sending = MutableStateFlow(false)
    val sending = _sending.asStateFlow()

    suspend fun loadSessions() {
        try {
            val res = aiApi.getChatSessions()
            if (res.code == 200) _sessions.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun selectSession(id: Long) {
        _currentSessionId.value = id
        try {
            val res = aiApi.getChatHistory(id)
            if (res.code == 200) _messages.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun createSession() {
        try {
            val res = aiApi.createSession(mapOf("title" to "新对话"))
            if (res.code == 200) {
                res.data?.let {
                    loadSessions()
                    selectSession(it.id)
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun sendMessage(content: String) {
        val sessionId = _currentSessionId.value ?: return
        _sending.value = true
        _messages.value = _messages.value + AiChatMessage(role = "user", content = content, sessionId = sessionId)
        try {
            val res = aiApi.chat(mapOf("sessionId" to sessionId, "message" to content))
            if (res.code == 200) {
                res.data?.let { _messages.value = _messages.value + it }
            }
        } catch (_: Exception) {}
        _sending.value = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(onBack: () -> Unit, viewModel: AiChatViewModel = hiltViewModel()) {
    val sessions by viewModel.sessions.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val currentSessionId by viewModel.currentSessionId.collectAsState()
    val sending by viewModel.sending.collectAsState()
    var inputText by remember { mutableStateOf("") }
    var showSessions by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { viewModel.loadSessions() }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (showSessions) "AI对话" else "聊天") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (!showSessions) showSessions = true else onBack()
                    }) { Icon(Icons.Default.ArrowBack, "返回") }
                },
                actions = {
                    if (showSessions) {
                        IconButton(onClick = { scope.launch { viewModel.createSession() ; showSessions = false } }) {
                            Icon(Icons.Default.Add, "新建")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (showSessions) {
            // 会话列表
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sessions.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("暂无对话", color = Color.Gray, fontSize = 14.sp)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { scope.launch { viewModel.createSession(); showSessions = false } }) {
                                    Text("开始新对话")
                                }
                            }
                        }
                    }
                }
                items(sessions) { session ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch { viewModel.selectSession(session.id); showSessions = false }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SmartToy, null, tint = Color(0xFF409EFF))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(session.title, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                Text(session.updatedAt?.substring(0, 16)?.replace("T", " ") ?: "",
                                    fontSize = 12.sp, color = Color.Gray)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFC0C4CC))
                        }
                    }
                }
            }
        } else {
            // 聊天界面
            Column(Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { msg ->
                        val isUser = msg.role == "user"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .background(
                                        if (isUser) Color(0xFF409EFF) else Color(0xFFF5F7FA),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(msg.content, color = if (isUser) Color.White else Color.Black, fontSize = 14.sp)
                            }
                        }
                    }
                }
                // 输入框
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("输入消息...") },
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank() && !sending) {
                                val text = inputText; inputText = ""
                                scope.launch { viewModel.sendMessage(text) }
                            }
                        },
                        enabled = !sending && inputText.isNotBlank()
                    ) {
                        Icon(Icons.Default.Send, "发送", tint = if (inputText.isNotBlank()) Color(0xFF409EFF) else Color.Gray)
                    }
                }
            }
        }
    }
}
