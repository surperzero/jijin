package com.xianmu.app.ui.settings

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
import com.xianmu.app.data.model.User
import com.xianmu.app.data.remote.UserApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(private val userApi: UserApi) : ViewModel() {
    private val _user = MutableStateFlow<User?>(null)
    val user = _user.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    suspend fun load() {
        try {
            val res = userApi.getProfile()
            if (res.code == 200) _user.value = res.data
        } catch (_: Exception) {}
    }

    suspend fun save(nickname: String, phone: String, email: String): Boolean {
        _loading.value = true
        return try {
            val data = mutableMapOf<String, Any>("nickname" to nickname)
            if (phone.isNotBlank()) data["phone"] = phone
            if (email.isNotBlank()) data["email"] = email
            val res = userApi.updateProfile(data)
            res.code == 200
        } catch (_: Exception) { false }
        .also { _loading.value = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onBack: () -> Unit, viewModel: EditProfileViewModel = hiltViewModel()) {
    val user by viewModel.user.collectAsState()
    val loading by viewModel.loading.collectAsState()
    var nickname by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(user) {
        user?.let {
            nickname = it.nickname ?: ""
            phone = it.phone ?: ""
            email = it.email ?: ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("编辑资料") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = nickname, onValueChange = { nickname = it },
                label = { Text("昵称") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = phone, onValueChange = { phone = it },
                label = { Text("手机号") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("邮箱") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), singleLine = true
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = {
                    scope.launch {
                        if (viewModel.save(nickname, phone, email)) {
                            snackbarHostState.showSnackbar("保存成功")
                            onBack()
                        } else {
                            snackbarHostState.showSnackbar("保存失败")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = nickname.isNotBlank() && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF409EFF)),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("保存", fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}
