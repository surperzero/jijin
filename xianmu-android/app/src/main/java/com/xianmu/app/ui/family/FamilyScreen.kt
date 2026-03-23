package com.xianmu.app.ui.family

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.xianmu.app.data.remote.Family
import com.xianmu.app.data.remote.FamilyApi
import com.xianmu.app.data.remote.FamilyMember
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FamilyViewModel @Inject constructor(private val familyApi: FamilyApi) : ViewModel() {
    private val _family = MutableStateFlow<Family?>(null)
    val family = _family.asStateFlow()
    private val _members = MutableStateFlow<List<FamilyMember>>(emptyList())
    val members = _members.asStateFlow()

    suspend fun load() {
        try {
            val res = familyApi.getFamily()
            if (res.code == 200) {
                _family.value = res.data
                loadMembers()
            }
        } catch (_: Exception) {}
    }

    private suspend fun loadMembers() {
        try {
            val res = familyApi.getMembers()
            if (res.code == 200) _members.value = res.data ?: emptyList()
        } catch (_: Exception) {}
    }

    suspend fun createFamily(name: String) {
        try {
            val res = familyApi.createFamily(mapOf("name" to name))
            if (res.code == 200) load()
        } catch (_: Exception) {}
    }

    suspend fun joinFamily(code: String) {
        try {
            val res = familyApi.joinFamily(mapOf("inviteCode" to code))
            if (res.code == 200) load()
        } catch (_: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(onBack: () -> Unit, viewModel: FamilyViewModel = hiltViewModel()) {
    val family by viewModel.family.collectAsState()
    val members by viewModel.members.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("家庭空间") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (family == null) {
                // 未加入家庭
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(Icons.Default.Home, null, Modifier.size(64.dp), tint = Color(0xFF409EFF).copy(alpha = 0.5f))
                        Spacer(Modifier.height(16.dp))
                        Text("还未加入家庭空间", fontSize = 16.sp, color = Color.Gray)
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { showCreate = true },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF409EFF)),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("创建家庭", modifier = Modifier.padding(vertical = 4.dp)) }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showJoin = true },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("加入家庭") }
                    }
                }
            } else {
                // 家庭信息
                Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Text(family!!.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("邀请码: ${family!!.inviteCode}", fontSize = 14.sp, color = Color(0xFF409EFF))
                        Text("成员数: ${family!!.memberCount}", fontSize = 13.sp, color = Color.Gray)
                    }
                }
                Text("家庭成员", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    items(members) { member ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(Modifier.size(40.dp), shape = CircleShape, color = Color(0xFF67C23A).copy(alpha = 0.15f)) {
                                Icon(Icons.Default.Person, null, Modifier.padding(8.dp), tint = Color(0xFF67C23A))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(member.nickname, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                Text(if (member.role == "owner") "创建者" else "成员", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                        Divider(color = Color(0xFFEBEEF5))
                    }
                }
            }
        }
    }

    // 创建家庭对话框
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("创建家庭") },
            text = { OutlinedTextField(value = inputText, onValueChange = { inputText = it }, placeholder = { Text("家庭名称") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { scope.launch { viewModel.createFamily(inputText) }; inputText = ""; showCreate = false }) { Text("创建") } },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("取消") } }
        )
    }
    // 加入家庭对话框
    if (showJoin) {
        AlertDialog(
            onDismissRequest = { showJoin = false },
            title = { Text("加入家庭") },
            text = { OutlinedTextField(value = inputText, onValueChange = { inputText = it }, placeholder = { Text("邀请码") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { scope.launch { viewModel.joinFamily(inputText) }; inputText = ""; showJoin = false }) { Text("加入") } },
            dismissButton = { TextButton(onClick = { showJoin = false }) { Text("取消") } }
        )
    }
}
