package com.xianmu.app.ui.trade

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xianmu.app.data.model.Portfolio
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Primary = Color(0xFF409EFF)

@HiltViewModel
class FundTradeViewModel @Inject constructor(
    private val tradeApi: TradeApi
) : ViewModel() {

    private val _portfolios = MutableStateFlow<List<Portfolio>>(emptyList())
    val portfolios = _portfolios.asStateFlow()

    private val _selectedPortfolioId = MutableStateFlow<Long?>(null)
    val selectedPortfolioId = _selectedPortfolioId.asStateFlow()

    private val _fundCode = MutableStateFlow("")
    val fundCode = _fundCode.asStateFlow()

    private val _amount = MutableStateFlow("")
    val amount = _amount.asStateFlow()

    private val _tradeType = MutableStateFlow(0) // 0=买入, 1=卖出, 2=定投
    val tradeType = _tradeType.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    fun load() {
        viewModelScope.launch {
            try {
                val res = tradeApi.getPortfolioList()
                if (res.code == 200) {
                    _portfolios.value = res.data ?: emptyList()
                    _portfolios.value.firstOrNull()?.let {
                        _selectedPortfolioId.value = it.id
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun setSelectedPortfolioId(id: Long) { _selectedPortfolioId.value = id }
    fun setFundCode(code: String) { _fundCode.value = code }
    fun setAmount(value: String) { _amount.value = value }
    fun setTradeType(type: Int) { _tradeType.value = type }

    fun trade(onSuccess: () -> Unit, onError: (String) -> Unit) {
        val portfolioId = _selectedPortfolioId.value
        if (portfolioId == null) { onError("请选择组合"); return }
        if (_fundCode.value.isBlank()) { onError("请输入基金代码"); return }
        val amountDouble = _amount.value.toDoubleOrNull()
        if (amountDouble == null || amountDouble <= 0) { onError("请输入有效金额"); return }

        viewModelScope.launch {
            _loading.value = true
            try {
                val params = mapOf(
                    "portfolioId" to portfolioId,
                    "fundCode" to _fundCode.value,
                    "amount" to amountDouble
                )
                when (_tradeType.value) {
                    0 -> tradeApi.buyFund(params)
                    1 -> tradeApi.sellFund(params)
                    2 -> tradeApi.createFundDca(params)
                }
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "交易失败")
            } finally {
                _loading.value = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundTradeScreen(
    prefilledCode: String = "",
    onBack: () -> Unit = {},
    viewModel: FundTradeViewModel = hiltViewModel()
) {
    val portfolios by viewModel.portfolios.collectAsState()
    val selectedPortfolioId by viewModel.selectedPortfolioId.collectAsState()
    val fundCode by viewModel.fundCode.collectAsState()
    val amount by viewModel.amount.collectAsState()
    val tradeType by viewModel.tradeType.collectAsState()
    val loading by viewModel.loading.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var dropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.setFundCode(prefilledCode)
        viewModel.load()
    }

    val tradeLabels = listOf("买入", "卖出", "定投")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("基金交易") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Primary)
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
                val selected = portfolios.find { it.id == selectedPortfolioId }
                OutlinedTextField(
                    value = selected?.name ?: "请选择组合",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("投资组合") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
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

            // Fund code input
            OutlinedTextField(
                value = fundCode,
                onValueChange = { viewModel.setFundCode(it) },
                label = { Text("基金代码") },
                modifier = Modifier.fillMaxWidth()
            )

            // Trade type buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tradeLabels.forEachIndexed { index, label ->
                    Button(
                        onClick = { viewModel.setTradeType(index) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tradeType == index) Primary else Color.LightGray
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label)
                    }
                }
            }

            // Amount input
            OutlinedTextField(
                value = amount,
                onValueChange = { viewModel.setAmount(it) },
                label = { Text("金额") },
                modifier = Modifier.fillMaxWidth()
            )

            // Submit button
            Button(
                onClick = {
                    viewModel.trade(
                        onSuccess = {
                            scope.launch {
                                snackbarHostState.showSnackbar("交易提交成功")
                                onBack()
                            }
                        },
                        onError = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                },
                enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White
                    )
                } else {
                    Text("提交交易")
                }
            }
        }
    }
}
