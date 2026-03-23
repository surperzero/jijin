package com.xianmu.app.ui.trade

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xianmu.app.data.model.Portfolio
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Primary = Color(0xFF409EFF)
private val BuyColor = Color(0xFFF56C6C)
private val SellColor = Color(0xFF67C23A)

@HiltViewModel
class StockTradeViewModel @Inject constructor(
    private val tradeApi: TradeApi
) : ViewModel() {

    private val _portfolios = MutableStateFlow<List<Portfolio>>(emptyList())
    val portfolios: StateFlow<List<Portfolio>> = _portfolios

    private val _selectedPortfolioId = MutableStateFlow<Long?>(null)
    val selectedPortfolioId: StateFlow<Long?> = _selectedPortfolioId

    private val _stockCode = MutableStateFlow("")
    val stockCode: StateFlow<String> = _stockCode

    private val _quantity = MutableStateFlow("")
    val quantity: StateFlow<String> = _quantity

    private val _price = MutableStateFlow("")
    val price: StateFlow<String> = _price

    private val _direction = MutableStateFlow(1)
    val direction: StateFlow<Int> = _direction
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _orderSuccess = MutableStateFlow(false)
    val orderSuccess: StateFlow<Boolean> = _orderSuccess

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    fun setSelectedPortfolioId(id: Long?) { _selectedPortfolioId.value = id }
    fun setStockCode(code: String) { _stockCode.value = code }
    fun setQuantity(qty: String) { _quantity.value = qty }
    fun setPrice(p: String) { _price.value = p }
    fun setDirection(d: Int) { _direction.value = d }
    fun clearOrderSuccess() { _orderSuccess.value = false }
    fun clearError() { _errorMessage.value = null }

    fun load() {
        viewModelScope.launch {
            try {
                val res = tradeApi.getPortfolioList()
                if (res.code == 200) _portfolios.value = res.data ?: emptyList()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "加载组合失败"
            }
        }
    }

    fun placeOrder() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val params = mapOf(
                    "portfolioId" to _selectedPortfolioId.value,
                    "stockCode" to _stockCode.value,
                    "direction" to _direction.value,
                    "quantity" to _quantity.value.toDouble(),
                    "price" to _price.value.toDouble()
                )
                tradeApi.placeStockOrder(params)
                _orderSuccess.value = true
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "下单失败"
            } finally {
                _loading.value = false
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockTradeScreen(
    prefilledCode: String = "",
    onBack: () -> Unit = {},
    viewModel: StockTradeViewModel = hiltViewModel()
) {
    val portfolios by viewModel.portfolios.collectAsState()
    val selectedPortfolioId by viewModel.selectedPortfolioId.collectAsState()
    val stockCode by viewModel.stockCode.collectAsState()
    val quantity by viewModel.quantity.collectAsState()
    val price by viewModel.price.collectAsState()
    val direction by viewModel.direction.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val orderSuccess by viewModel.orderSuccess.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var dropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.setStockCode(prefilledCode)
        viewModel.load()
    }

    LaunchedEffect(orderSuccess) {
        if (orderSuccess) {
            snackbarHostState.showSnackbar("下单成功")
            viewModel.clearOrderSuccess()
            onBack()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val selectedPortfolio = portfolios.find { it.id == selectedPortfolioId }
    val isFormValid = selectedPortfolioId != null &&
        stockCode.isNotBlank() &&
        quantity.isNotBlank() &&
        price.isNotBlank()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("股票交易") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Portfolio selector
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedPortfolio?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("选择组合") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                    },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    portfolios.forEach { portfolio ->
                        DropdownMenuItem(
                            text = { Text(portfolio.name) },
                            onClick = {
                                viewModel.setSelectedPortfolioId(portfolio.id)
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // Stock code input
            OutlinedTextField(
                value = stockCode,
                onValueChange = { viewModel.setStockCode(it) },
                label = { Text("股票代码") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Direction toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.setDirection(1) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (direction == 1) BuyColor
                            else BuyColor.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text("买入", color = Color.White) }

                Button(
                    onClick = { viewModel.setDirection(2) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (direction == 2) SellColor
                            else SellColor.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text("卖出", color = Color.White) }
            }
            // Price input
            OutlinedTextField(
                value = price,
                onValueChange = { viewModel.setPrice(it) },
                label = { Text("价格") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            // Quantity input
            OutlinedTextField(
                value = quantity,
                onValueChange = { viewModel.setQuantity(it) },
                label = { Text("数量") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            // Submit button
            Button(
                onClick = { viewModel.placeOrder() },
                enabled = isFormValid && !loading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (direction == 1) BuyColor else SellColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (direction == 1) "确认买入" else "确认卖出",
                        color = Color.White
                    )
                }
            }
        }
    }
}
