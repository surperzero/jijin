package com.xianmu.app.ui.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.xianmu.app.data.model.WatchlistGroup
import com.xianmu.app.data.model.WatchlistStock
import com.xianmu.app.data.remote.WatchlistApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(private val api: WatchlistApi) : ViewModel() {
    private val _groups = MutableStateFlow<List<WatchlistGroup>>(emptyList())
    val groups = _groups.asStateFlow()
    private val _stocks = MutableStateFlow<List<WatchlistStock>>(emptyList())
    val stocks = _stocks.asStateFlow()
    private val _selectedGroupId = MutableStateFlow<Long?>(null)
    val selectedGroupId = _selectedGroupId.asStateFlow()

    suspend fun load() {
        try {
            val res = api.getGroups()
            if (res.code == 200) {
                _groups.value = res.data ?: emptyList()
                _groups.value.firstOrNull()?.let { selectGroup(it.id) }
            }
        } catch (_: Exception) {}
    }

    suspend fun selectGroup(id: Long) {
        _selectedGroupId.value = id
        try {
            val res = api.getStocks(id)
            if (res.code == 200) _stocks.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun createGroup(name: String) {
        try {
            val res = api.createGroup(mapOf("name" to name))
            if (res.code == 200) load()
        } catch (_: Exception) {}
    }

    suspend fun addStock(groupId: Long, code: String, name: String, type: Int) {
        try {
            api.addStock(mapOf("groupId" to groupId, "code" to code, "name" to name, "type" to type))
            selectGroup(groupId)
        } catch (_: Exception) {}
    }

    suspend fun removeStock(id: Long) {
        try {
            api.removeStock(id)
            _selectedGroupId.value?.let { selectGroup(it) }
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    onBack: () -> Unit,
    onStockClick: (String) -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel()
) {
    val groups by viewModel.groups.collectAsState()
    val stocks by viewModel.stocks.collectAsState()
    val selectedGroupId by viewModel.selectedGroupId.collectAsState()
    var showAddGroup by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("自选") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } },
                actions = {
                    IconButton(onClick = { showAddGroup = true }) { Icon(Icons.Default.Add, "新建分组") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // 分组Tab
            if (groups.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = groups.indexOfFirst { it.id == selectedGroupId }.coerceAtLeast(0),
                    edgePadding = 16.dp
                ) {
                    groups.forEach { group ->
                        Tab(
                            selected = group.id == selectedGroupId,
                            onClick = { scope.launch { viewModel.selectGroup(group.id) } }
                        ) {
                            Text(group.name, modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp))
                        }
                    }
                }
            }

            // 自选列表
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (stocks.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("暂无自选，点击右上角添加", color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                }
                items(stocks) { stock ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onStockClick(stock.code) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stock.name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            Text(stock.code, fontSize = 12.sp, color = Color.Gray)
                        }
                        Text("${"%.2f".format(stock.currentPrice)}", fontSize = 15.sp, fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        val pctColor = if (stock.changePct >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            Box(Modifier.background(pctColor, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("${if (stock.changePct >= 0) "+" else ""}${"%.2f".format(stock.changePct)}%",
                                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Divider(color = Color(0xFFEBEEF5))
                }
            }
        }
    }

    // 新建分组对话框
    if (showAddGroup) {
        AlertDialog(
            onDismissRequest = { showAddGroup = false },
            title = { Text("新建分组") },
            text = {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    placeholder = { Text("分组名称") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { viewModel.createGroup(newGroupName) }
                    newGroupName = ""
                    showAddGroup = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showAddGroup = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun rememberCoroutineScope() = androidx.compose.runtime.rememberCoroutineScope()
