package com.xianmu.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.xianmu.app.data.model.Portfolio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTab(navController: NavController, viewModel: HomeViewModel = hiltViewModel()) {
    val portfolios by viewModel.portfolios.collectAsState()
    val flashNews by viewModel.flashNews.collectAsState()

    LaunchedEffect(Unit) { viewModel.load() }

    val totalAmount = portfolios.sumOf { it.totalAmount }
    val totalProfit = portfolios.sumOf { it.totalProfit }
    val totalRate = if (totalAmount > 0) totalProfit / totalAmount * 100 else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 总资产概览卡片
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF409EFF), Color(0xFF2B7DE9))
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("总资产(元)", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                        Icon(Icons.Default.Notifications, null, tint = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "¥${"%.2f".format(totalAmount)}",
                        color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Column {
                            Text("累计收益", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            Text(
                                "${if (totalProfit >= 0) "+" else ""}¥${"%.2f".format(totalProfit)}",
                                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium
                            )
                        }
                        Column {
                            Text("收益率", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            Text(
                                "${if (totalRate >= 0) "+" else ""}${"%.2f".format(totalRate)}%",
                                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium
                            )
                        }
                        Column {
                            Text("组合数", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            Text(
                                "${portfolios.size}",
                                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // 我的组合 - 横向滚动
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("我的组合", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("查看全部", fontSize = 13.sp, color = Color(0xFF409EFF),
                    modifier = Modifier.clickable { navController.navigate("tab_trade") })
            }
        }
        if (portfolios.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F7FA))
                ) {
                    Text("暂无投资组合，去创建一个吧", modifier = Modifier.padding(24.dp), color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(portfolios) { p -> PortfolioCard(p, onClick = { navController.navigate("portfolio/${p.id}") }) }
                }
            }
        }

        // 快讯
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("快讯", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("更多", fontSize = 13.sp, color = Color(0xFF409EFF))
            }
        }
        items(flashNews.take(10)) { news ->
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        news.publishTime?.substring(11, 16) ?: "",
                        fontSize = 12.sp, color = Color.Gray,
                        modifier = Modifier.width(42.dp)
                    )
                    Text(news.content, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                }
                Divider(color = Color(0xFFEBEEF5))
            }
        }
    }
}

@Composable
fun PortfolioCard(portfolio: Portfolio, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.width(200.dp).clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(portfolio.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            Text(
                "¥${"%.2f".format(portfolio.totalAmount)}",
                fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = if (portfolio.profitRate >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                Box(
                    modifier = Modifier
                        .background(color.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "${if (portfolio.profitRate >= 0) "+" else ""}${"%.2f".format(portfolio.profitRate)}%",
                        color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
