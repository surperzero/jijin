package com.xianmu.app.ui.market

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
import com.xianmu.app.data.model.FundInfo
import com.xianmu.app.data.model.FundNavPoint
import com.xianmu.app.data.remote.MarketApi
import com.xianmu.app.ui.components.SimpleLineChart
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class FundDetailViewModel @Inject constructor(
    private val marketApi: MarketApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val code: String = savedStateHandle["code"] ?: ""
    private val _fund = MutableStateFlow<FundInfo?>(null)
    val fund = _fund.asStateFlow()
    private val _navPoints = MutableStateFlow<List<FundNavPoint>>(emptyList())
    val navPoints = _navPoints.asStateFlow()

    suspend fun load() {
        try {
            val res = marketApi.getFundDetail(code)
            if (res.code == 200) _fund.value = res.data
        } catch (_: Exception) {}
        try {
            val res = marketApi.getFundNav(code)
            if (res.code == 200) _navPoints.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundDetailScreen(
    code: String,
    onBack: () -> Unit,
    onTrade: (String) -> Unit,
    viewModel: FundDetailViewModel = hiltViewModel()
) {
    val fund by viewModel.fund.collectAsState()
    val navPoints by viewModel.navPoints.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(fund?.fundName ?: code) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
        ) {
            fund?.let { f ->
                val growthColor = if (f.dayGrowth >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("${"%.4f".format(f.nav)}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = growthColor)
                    Spacer(Modifier.height(4.dp))
                    Text("日涨幅 ${if (f.dayGrowth >= 0) "+" else ""}${"%.2f".format(f.dayGrowth)}%",
                        fontSize = 16.sp, color = growthColor)
                }

                // 净值走势图
                if (navPoints.isNotEmpty()) {
                    Text("净值走势", fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    SimpleLineChart(
                        data = navPoints.map { it.nav },
                        modifier = Modifier.fillMaxWidth().height(200.dp).padding(horizontal = 16.dp),
                        lineColor = growthColor
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 基金信息
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("基金信息", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(12.dp))
                        FundInfoRow("基金类型", f.fundType ?: "-")
                        FundInfoRow("基金公司", f.company ?: "-")
                        FundInfoRow("基金经理", f.manager ?: "-")
                        FundInfoRow("基金规模", "¥${"%.2f".format(f.fundSize)}亿")
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 收益率
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("收益率", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            GrowthItem("近1周", f.weekGrowth)
                            GrowthItem("近1月", f.monthGrowth)
                            GrowthItem("近1年", f.yearGrowth)
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = { onTrade(code) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF409EFF)),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("买入", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp)) }

                Spacer(Modifier.height(32.dp))
            } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun FundInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp)
    }
}

@Composable
private fun GrowthItem(label: String, value: Double) {
    val color = if (value >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${if (value >= 0) "+" else ""}${"%.2f".format(value)}%",
            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}
