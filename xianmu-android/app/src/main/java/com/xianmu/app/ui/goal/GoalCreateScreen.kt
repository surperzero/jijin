package com.xianmu.app.ui.goal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.remote.GoalApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GoalCreateViewModel @Inject constructor(private val goalApi: GoalApi) : ViewModel() {
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    suspend fun create(name: String, targetAmount: Double, deadline: String): Boolean {
        _loading.value = true
        return try {
            val res = goalApi.createGoal(mapOf("name" to name, "targetAmount" to targetAmount, "deadline" to deadline))
            res.code == 200
        } catch (_: Exception) { false }
        .also { _loading.value = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalCreateScreen(onBack: () -> Unit, onCreated: () -> Unit, viewModel: GoalCreateViewModel = hiltViewModel()) {
    var name by remember { mutableStateOf("") }
    var targetAmount by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    val loading by viewModel.loading.collectAsState()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("创建目标") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("目标名称") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = targetAmount, onValueChange = { targetAmount = it },
                label = { Text("目标金额(元)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = deadline, onValueChange = { deadline = it },
                label = { Text("截止日期 (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), singleLine = true
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = {
                    scope.launch {
                        val amount = targetAmount.toDoubleOrNull() ?: return@launch
                        if (viewModel.create(name, amount, deadline)) onCreated()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && targetAmount.isNotBlank() && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF409EFF)),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("创建", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}
