package com.xianmu.app.ui.market

import androidx.compose.foundation.background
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
import com.xianmu.app.data.model.KlinePoint
import com.xianmu.app.data.model.StockInfo
import com.xianmu.app.data.remote.MarketApi
import com.xianmu.app.ui.components.SimpleLineChart
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class StockDetailViewModel @Inject constructor(
    private val marketApi: MarketApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val code: String = savedStateHandle["code"] ?: ""
    private val _stock = MutableStateFlow<StockInfo?>(null)
    val stock = _stock.asStateFlow()
    private val _kline = MutableStateFlow<List<KlinePoint>>(emptyList())
    val kline = _kline.asStateFlow()

    suspend fun load() {
        try {
            val res = marketApi.getStockDetail(code)
            if (res.code == 200) _stock.value = res.data
        } catch (_: Exception) {}
        try {
            val res = marketApi.getStockKline(code)
            if (res.code == 200) _kline.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailScreen(
    code: String,
    onBack: () -> Unit,
    onTrade: (String) -> Unit,
    viewModel: StockDetailViewModel = hiltViewModel()
) {
    val stock by viewModel.stock.collectAsState()
    val kline by viewModel.kline.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stock?.stockName ?: code) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
        ) {
            stock?.let { s ->
                // 价格区域
                val priceColor = if (s.changePct >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "¥${"%.2f".format(s.currentPrice)}",
                        fontSize = 32.sp, fontWeight = FontWeight.Bold, color = priceColor
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${if (s.changePct >= 0) "+" else ""}${"%.2f".format(s.changePct)}%",
                        fontSize = 16.sp, color = priceColor
                    )
                }

                // K线图
                if (kline.isNotEmpty()) {
                    Text("走势图", fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    SimpleLineChart(
                        data = kline.map { it.close },
                        modifier = Modifier.fillMaxWidth().height(200.dp).padding(horizontal = 16.dp),
                        lineColor = priceColor
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 指标
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("核心指标", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InfoItem("成交量", "${s.volume}")
                            InfoItem("成交额", "¥${"%.0f".format(s.turnover)}")
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InfoItem("市值", "¥${"%.0f".format(s.marketCap)}")
                            InfoItem("PE", "${"%.2f".format(s.peRatio)}")
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InfoItem("PB", "${"%.2f".format(s.pbRatio)}")
                            InfoItem("行业", s.industry ?: "-")
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // 买卖按钮
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onTrade(code) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF56C6C)),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("买入", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp)) }
                    Button(
                        onClick = { onTrade(code) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF67C23A)),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("卖出", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp)) }
                }
                Spacer(Modifier.height(32.dp))
            } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun InfoItem(label: String, value: String) {
    Column {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
