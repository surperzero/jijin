package com.xianmu.app.ui.goal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.model.Goal
import com.xianmu.app.data.remote.GoalApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    private val goalApi: GoalApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val goalId: Long = savedStateHandle["id"] ?: 0L
    private val _goal = MutableStateFlow<Goal?>(null)
    val goal = _goal.asStateFlow()

    suspend fun load() {
        try {
            val res = goalApi.getGoalDetail(goalId)
            if (res.code == 200) _goal.value = res.data
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(goalId: Long, onBack: () -> Unit, viewModel: GoalDetailViewModel = hiltViewModel()) {
    val goal by viewModel.goal.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(goal?.name ?: "目标详情") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            goal?.let { g ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Text(g.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { (g.progress / 100).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                            color = Color(0xFF409EFF),
                            trackColor = Color(0xFFEBEEF5)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${"%.1f".format(g.progress)}%", fontWeight = FontWeight.Medium, color = Color(0xFF409EFF))
                        }
                        Spacer(Modifier.height(20.dp))
                        DetailRow("当前金额", "¥${"%.2f".format(g.currentAmount)}")
                        DetailRow("目标金额", "¥${"%.2f".format(g.targetAmount)}")
                        DetailRow("截止日期", g.deadline?.substring(0, 10) ?: "-")
                        DetailRow("关联组合", g.portfolioName ?: "未关联")
                        DetailRow("创建时间", g.createdAt?.substring(0, 10) ?: "-")
                    }
                }
            } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = Color.Gray)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
