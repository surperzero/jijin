package com.xianmu.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import androidx.navigation.NavController
import com.xianmu.app.ui.navigation.NavRoutes

@HiltViewModel
class TradeViewModel @Inject constructor(private val tradeApi: TradeApi) : ViewModel() {
    private val _portfolios = MutableStateFlow<List<Portfolio>>(emptyList())
    val portfolios = _portfolios.asStateFlow()

    suspend fun load() {
        try {
            val res = tradeApi.getPortfolioList()
            if (res.code == 200) _portfolios.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }
}

@Composable
fun TradeTab(viewModel: TradeViewModel = hiltViewModel(), rootNavController: NavController) {
    val portfolios by viewModel.portfolios.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    val totalAmount = portfolios.sumOf { it.totalAmount }
    val totalProfit = portfolios.sumOf { it.totalProfit }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部汇总
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF409EFF))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("组合总览", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "¥${"%.2f".format(totalAmount)}",
                    color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column {
                        Text("累计收益", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(
                            "${if (totalProfit >= 0) "+" else ""}¥${"%.2f".format(totalProfit)}",
                            color = Color.White, fontSize = 15.sp
                        )
                    }
                    Column {
                        Text("组合数量", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text("${portfolios.size}", color = Color.White, fontSize = 15.sp)
                    }
                }
            }
        }

        // 标题 + 新建按钮
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("我的组合", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            FilledTonalButton(
                onClick = { rootNavController.navigate(NavRoutes.CREATE_PORTFOLIO) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("新建组合", fontSize = 13.sp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (portfolios.isEmpty()) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F7FA))
                    ) {
                        Text("暂无组合，点击右上角创建", Modifier.padding(24.dp), color = Color.Gray, fontSize = 14.sp)
                    }
                }
            }
            items(portfolios) { p ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { rootNavController.navigate("portfolio/${p.id}") },
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            val color = if (p.profitRate >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                            Box(
                                modifier = Modifier
                                    .background(color.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${if (p.profitRate >= 0) "+" else ""}${"%.2f".format(p.profitRate)}%",
                                    color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("总金额", fontSize = 12.sp, color = Color.Gray)
                                Text("¥${"%.2f".format(p.totalAmount)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("收益", fontSize = 12.sp, color = Color.Gray)
                                val profitColor = if (p.totalProfit >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                                Text(
                                    "${if (p.totalProfit >= 0) "+" else ""}¥${"%.2f".format(p.totalProfit)}",
                                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = profitColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
