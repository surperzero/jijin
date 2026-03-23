package com.xianmu.app.ui.trade

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.lifecycle.viewModelScope
import com.xianmu.app.data.model.TradeOrder
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrderHistoryViewModel @Inject constructor(
    private val tradeApi: TradeApi
) : ViewModel() {

    private val _orders = MutableStateFlow<List<TradeOrder>>(emptyList())
    val orders = _orders.asStateFlow()
    private var page = 1

    init { load() }

    fun load() {
        viewModelScope.launch {
            try {
                val res = tradeApi.getOrderList(page, 20)
                if (res.code == 200) _orders.value = _orders.value + (res.data?.list ?: emptyList())
            } catch (_: Exception) {}
        }
    }

    fun loadMore() {
        page++
        load()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(
    onBack: () -> Unit,
    viewModel: OrderHistoryViewModel = hiltViewModel()
) {
    val primaryColor = Color(0xFF409EFF)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("交易记录") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        val orders by viewModel.orders.collectAsState()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            itemsIndexed(orders) { index, order ->
                OrderItem(order)
                if (index < orders.lastIndex) {
                    HorizontalDivider(color = Color(0xFFEBEEF5))
                }
            }
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = { viewModel.loadMore() }) {
                        Text("加载更多", color = primaryColor)
                    }
                }
            }
        }
    }
}
@Composable
private fun OrderItem(order: TradeOrder) {
    val buyColor = Color(0xFFF56C6C)
    val sellColor = Color(0xFF67C23A)
    val isBuy = order.direction == 1
    val directionColor = if (isBuy) buyColor else sellColor
    val directionText = if (isBuy) "买入" else "卖出"

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${order.name ?: ""}  ${order.code}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Surface(
                color = directionColor.copy(alpha = 0.15f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = directionText,
                    color = directionColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("数量: ${"%.0f".format(order.quantity)}", fontSize = 13.sp, color = Color.Gray)
            Text("价格: ${"%.2f".format(order.price)}", fontSize = 13.sp, color = Color.Gray)
            Text("金额: ${"%.2f".format(order.amount)}", fontSize = 13.sp, color = Color.Gray)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = order.createdAt ?: "",
            fontSize = 12.sp,
            color = Color(0xFFC0C4CC)
        )
    }
}