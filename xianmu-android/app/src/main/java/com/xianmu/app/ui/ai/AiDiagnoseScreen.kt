package com.xianmu.app.ui.ai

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
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.model.Portfolio
import com.xianmu.app.data.remote.AiApi
import com.xianmu.app.data.remote.AiDiagnoseResult
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiDiagnoseViewModel @Inject constructor(
    private val aiApi: AiApi,
    private val tradeApi: TradeApi
) : ViewModel() {
    private val _portfolios = MutableStateFlow<List<Portfolio>>(emptyList())
    val portfolios = _portfolios.asStateFlow()
    private val _result = MutableStateFlow<AiDiagnoseResult?>(null)
    val result = _result.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    suspend fun loadPortfolios() {
        try {
            val res = tradeApi.getPortfolioList()
            if (res.code == 200) _portfolios.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun diagnose(portfolioId: Long) {
        _loading.value = true
        try {
            val res = aiApi.diagnose(mapOf("portfolioId" to portfolioId))
            if (res.code == 200) _result.value = res.data
        } catch (_: Exception) {}
        _loading.value = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiDiagnoseScreen(onBack: () -> Unit, viewModel: AiDiagnoseViewModel = hiltViewModel()) {
    val portfolios by viewModel.portfolios.collectAsState()
    val result by viewModel.result.collectAsState()
    val loading by viewModel.loading.collectAsState()
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.loadPortfolios() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI诊断") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("选择要诊断的组合", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(12.dp))

            portfolios.forEach { p ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedId == p.id) Color(0xFF409EFF).copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                    ),
                    onClick = { selectedId = p.id }
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedId == p.id, onClick = { selectedId = p.id })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(p.name, fontWeight = FontWeight.Medium)
                            Text("¥${"%.2f".format(p.totalAmount)}", fontSize = 13.sp, color = Color.Gray)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { selectedId?.let { scope.launch { viewModel.diagnose(it) } } },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedId != null && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF409EFF)),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("开始诊断", fontSize = 15.sp, modifier = Modifier.padding(vertical = 4.dp))
            }

            result?.let { r ->
                Spacer(Modifier.height(24.dp))
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("诊断结果", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.width(12.dp))
                            val riskColor = when { r.riskScore <= 30 -> Color(0xFF67C23A); r.riskScore <= 70 -> Color(0xFFE6A23C); else -> Color(0xFFF56C6C) }
                            Surface(shape = RoundedCornerShape(4.dp), color = riskColor.copy(alpha = 0.1f)) {
                                Text("风险评分: ${r.riskScore}", color = riskColor, fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(r.summary, fontSize = 14.sp, lineHeight = 22.sp)
                        if (r.suggestions.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text("建议", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            Spacer(Modifier.height(8.dp))
                            r.suggestions.forEachIndexed { i, s ->
                                Text("${i + 1}. $s", fontSize = 14.sp, lineHeight = 22.sp,
                                    modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
