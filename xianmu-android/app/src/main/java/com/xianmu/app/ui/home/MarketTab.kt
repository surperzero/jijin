package com.xianmu.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.xianmu.app.data.model.FundInfo
import com.xianmu.app.data.model.StockInfo
import com.xianmu.app.data.remote.MarketApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class MarketViewModel @Inject constructor(private val marketApi: MarketApi) : ViewModel() {
    private val _stocks = MutableStateFlow<List<StockInfo>>(emptyList())
    val stocks = _stocks.asStateFlow()
    private val _funds = MutableStateFlow<List<FundInfo>>(emptyList())
    val funds = _funds.asStateFlow()

    suspend fun loadStocks() {
        try {
            val res = marketApi.getStockList(1, 30)
            if (res.code == 200) _stocks.value = res.data?.records ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun loadFunds() {
        try {
            val res = marketApi.getFundList(1, 30)
            if (res.code == 200) _funds.value = res.data?.records ?: emptyList()
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketTab(viewModel: MarketViewModel = hiltViewModel(), rootNavController: NavController) {
    val stocks by viewModel.stocks.collectAsState()
    val funds by viewModel.funds.collectAsState()
    var searchText by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        viewModel.loadStocks()
        viewModel.loadFunds()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 搜索栏
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = { Text("搜索股票/基金名称或代码", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            shape = RoundedCornerShape(10.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color(0xFFDCDFE6),
                focusedBorderColor = Color(0xFF409EFF)
            )
        )

        // 股票/基金 Tab
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                Text("股票", modifier = Modifier.padding(vertical = 12.dp), fontSize = 14.sp)
            }
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                Text("基金", modifier = Modifier.padding(vertical = 12.dp), fontSize = 14.sp)
            }
        }

        if (selectedTab == 0) {
            val filtered = if (searchText.isBlank()) stocks
            else stocks.filter { it.stockName.contains(searchText) || it.stockCode.contains(searchText) }

            // 表头
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFFF5F7FA))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("名称/代码", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f))
                Text("最新价", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("涨跌幅", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered) { stock ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rootNavController.navigate("stock/${stock.stockCode}") }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stock.stockName, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            Text(stock.stockCode, fontSize = 12.sp, color = Color.Gray)
                        }
                        Text(
                            "${"%.2f".format(stock.currentPrice)}",
                            fontWeight = FontWeight.Medium, fontSize = 15.sp,
                            modifier = Modifier.weight(1f), textAlign = TextAlign.Center
                        )
                        val pctColor = if (stock.changePct >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            Box(
                                modifier = Modifier.background(pctColor, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${if (stock.changePct >= 0) "+" else ""}${"%.2f".format(stock.changePct)}%",
                                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Divider(color = Color(0xFFEBEEF5))
                }
            }
        } else {
            val filtered = if (searchText.isBlank()) funds
            else funds.filter { it.fundName.contains(searchText) || it.fundCode.contains(searchText) }

            // 基金表头
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(Color(0xFFF5F7FA))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("名称/代码", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f))
                Text("净值", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("日涨幅", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered) { fund ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rootNavController.navigate("fund/${fund.fundCode}") }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fund.fundName, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1)
                            Text(fund.fundCode, fontSize = 12.sp, color = Color.Gray)
                        }
                        Text(
                            "${"%.4f".format(fund.nav)}",
                            fontWeight = FontWeight.Medium, fontSize = 15.sp,
                            modifier = Modifier.weight(1f), textAlign = TextAlign.Center
                        )
                        val pctColor = if (fund.dayGrowth >= 0) Color(0xFFF56C6C) else Color(0xFF67C23A)
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            Box(
                                modifier = Modifier.background(pctColor, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${if (fund.dayGrowth >= 0) "+" else ""}${"%.2f".format(fund.dayGrowth)}%",
                                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Divider(color = Color(0xFFEBEEF5))
                }
            }
        }
    }
}
