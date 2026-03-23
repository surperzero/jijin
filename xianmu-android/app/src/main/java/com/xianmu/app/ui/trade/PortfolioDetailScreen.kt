package com.xianmu.app.ui.trade

import androidx.compose.foundation.clickable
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
import com.xianmu.app.data.model.Portfolio
import com.xianmu.app.data.model.Position
import com.xianmu.app.data.model.TradeOrder
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

private val Primary = Color(0xFF409EFF)
private val Rise = Color(0xFFF56C6C)
private val Fall = Color(0xFF67C23A)

@HiltViewModel
class PortfolioDetailViewModel @Inject constructor(
    private val tradeApi: TradeApi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val id: Long = savedStateHandle["id"] ?: 0L
    private val _portfolio = MutableStateFlow<Portfolio?>(null)
    val portfolio = _portfolio.asStateFlow()
    private val _positions = MutableStateFlow<List<Position>>(emptyList())
    val positions = _positions.asStateFlow()
    private val _orders = MutableStateFlow<List<TradeOrder>>(emptyList())
    val orders = _orders.asStateFlow()

    suspend fun load() {
        try {
            val res = tradeApi.getPortfolioDetail(id)
            if (res.code == 200) _portfolio.value = res.data
        } catch (_: Exception) {}
        try {
            val res = tradeApi.getPositions(id)
            if (res.code == 200) _positions.value = res.data ?: emptyList()
        } catch (_: Exception) {}
        try {
            val res = tradeApi.getPortfolioOrders(id, page = 1, size = 20)
            if (res.code == 200) _orders.value = res.data?.list ?: emptyList()
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioDetailScreen(
    portfolioId: Long,
    onBack: () -> Unit,
    onStockClick: (String) -> Unit,
    onTrade: () -> Unit,
    viewModel: PortfolioDetailViewModel = hiltViewModel()
) {
    val portfolio by viewModel.portfolio.collectAsState()
    val positions by viewModel.positions.collectAsState()
    val orders by viewModel.orders.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(portfolio?.name ?: "组合详情") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTrade,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Rise),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("买入", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp)) }
                Button(
                    onClick = onTrade,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Fall),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("卖出", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp)) }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
        ) {
            portfolio?.let { p ->
                // Summary card
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("总资产", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            "¥${"%.2f".format(p.totalAmount)}",
                            fontSize = 28.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("总收益", fontSize = 12.sp, color = Color.Gray)
                                val profitColor = if (p.totalProfit >= 0) Rise else Fall
                                Text(
                                    "${if (p.totalProfit >= 0) "+" else ""}${"%.2f".format(p.totalProfit)}",
                                    fontSize = 16.sp, fontWeight = FontWeight.Medium, color = profitColor
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("收益率", fontSize = 12.sp, color = Color.Gray)
                                val rateColor = if (p.profitRate >= 0) Rise else Fall
                                Text(
                                    "${if (p.profitRate >= 0) "+" else ""}${"%.2f".format(p.profitRate * 100)}%",
                                    fontSize = 16.sp, fontWeight = FontWeight.Medium, color = rateColor
                                )
                            }
                        }
                    }
                }
            } ?: Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }

            // Positions section
            if (positions.isNotEmpty()) {
                Text(
                    "持仓", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
                )
                positions.forEach { pos ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { onStockClick(pos.code) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(pos.name ?: pos.code, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(pos.code, fontSize = 12.sp, color = Color.Gray)
                                Text("持仓 ${"%.0f".format(pos.quantity)}", fontSize = 12.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("¥${"%.2f".format(pos.marketValue)}", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                val profitColor = if (pos.profit >= 0) Rise else Fall
                                Text(
                                    "${if (pos.profit >= 0) "+" else ""}${"%.2f".format(pos.profit)}",
                                    fontSize = 12.sp, color = profitColor
                                )
                                Text(
                                    "${if (pos.profitRate >= 0) "+" else ""}${"%.2f".format(pos.profitRate * 100)}%",
                                    fontSize = 12.sp, color = profitColor
                                )
                            }
                        }
                    }
                }
            }

            // Orders section
            if (orders.isNotEmpty()) {
                Text(
                    "交易记录", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                )
                orders.forEach { order ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(order.name ?: order.code, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                val dirColor = if (order.direction == 1) Rise else Fall
                                val dirText = if (order.direction == 1) "买入" else "卖出"
                                Text(dirText, fontSize = 12.sp, color = dirColor)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${"%.0f".format(order.quantity)}股 × ¥${"%.2f".format(order.price)}", fontSize = 13.sp)
                                Text(order.createdAt ?: "", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}