package com.xianmu.app.ui.goal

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
import com.xianmu.app.data.model.Goal
import com.xianmu.app.data.remote.GoalApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class GoalListViewModel @Inject constructor(private val goalApi: GoalApi) : ViewModel() {
    private val _goals = MutableStateFlow<List<Goal>>(emptyList())
    val goals = _goals.asStateFlow()

    suspend fun load() {
        try {
            val res = goalApi.getGoalList()
            if (res.code == 200) _goals.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalListScreen(
    onBack: () -> Unit,
    onGoalClick: (Long) -> Unit,
    onCreate: () -> Unit,
    viewModel: GoalListViewModel = hiltViewModel()
) {
    val goals by viewModel.goals.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("目标投资") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } },
                actions = { IconButton(onClick = onCreate) { Icon(Icons.Default.Add, "新建") } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("暂无投资目标", color = Color.Gray, fontSize = 14.sp)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onCreate) { Text("创建目标") }
                        }
                    }
                }
            }
            items(goals) { goal ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onGoalClick(goal.id) },
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(goal.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            val statusText = when (goal.status) { 1 -> "进行中"; 2 -> "已完成"; else -> "已取消" }
                            val statusColor = when (goal.status) { 1 -> Color(0xFF409EFF); 2 -> Color(0xFF67C23A); else -> Color.Gray }
                            Surface(shape = RoundedCornerShape(4.dp), color = statusColor.copy(alpha = 0.1f)) {
                                Text(statusText, color = statusColor, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { (goal.progress / 100).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = Color(0xFF409EFF),
                            trackColor = Color(0xFFEBEEF5)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("¥${"%.2f".format(goal.currentAmount)} / ¥${"%.2f".format(goal.targetAmount)}", fontSize = 13.sp, color = Color.Gray)
                            Text("${"%.1f".format(goal.progress)}%", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF409EFF))
                        }
                        goal.deadline?.let {
                            Spacer(Modifier.height(4.dp))
                            Text("截止: ${it.substring(0, 10)}", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}
