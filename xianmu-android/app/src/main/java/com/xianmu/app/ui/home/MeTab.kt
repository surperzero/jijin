package com.xianmu.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.xianmu.app.data.local.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.navigation.NavController
import com.xianmu.app.ui.navigation.NavRoutes
import javax.inject.Inject

@HiltViewModel
class MeViewModel @Inject constructor(private val tokenManager: TokenManager) : ViewModel() {
    private val _nickname = MutableStateFlow("")
    val nickname = _nickname.asStateFlow()

    suspend fun load() {
        _nickname.value = tokenManager.getNickname() ?: "用户"
    }

    suspend fun logout() {
        tokenManager.clear()
    }
}

@Composable
fun MeTab(viewModel: MeViewModel = hiltViewModel(), rootNavController: NavController) {
    val nickname by viewModel.nickname.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // 个人信息头部
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF409EFF))
                .padding(horizontal = 20.dp, vertical = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Icon(
                        Icons.Default.Person, null,
                        modifier = Modifier.padding(14.dp),
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(nickname, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text("查看个人主页 >", fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.clickable { rootNavController.navigate(NavRoutes.EDIT_PROFILE) })
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 功能菜单 - 投资工具
        MenuSection("投资工具", listOf(
            MenuItem("AI对话", Icons.Default.SmartToy, Color(0xFF409EFF), NavRoutes.AI_CHAT),
            MenuItem("目标投资", Icons.Default.Flag, Color(0xFFE6A23C), NavRoutes.GOAL),
            MenuItem("家庭空间", Icons.Default.Home, Color(0xFF67C23A), NavRoutes.FAMILY),
        ), rootNavController)

        Spacer(Modifier.height(12.dp))

        // 功能菜单 - 其他
        MenuSection("更多服务", listOf(
            MenuItem("资讯", Icons.Default.Article, Color(0xFF909399), NavRoutes.NEWS),
            MenuItem("设置", Icons.Default.Settings, Color(0xFF909399), NavRoutes.SETTINGS),
        ), rootNavController)

        Spacer(Modifier.height(24.dp))

        // 退出登录
        OutlinedButton(
            onClick = {
                scope.launch {
                    viewModel.logout()
                    rootNavController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF56C6C))
        ) {
            Text("退出登录", fontSize = 15.sp)
        }

        Spacer(Modifier.height(32.dp))
    }
}

private data class MenuItem(val label: String, val icon: ImageVector, val iconColor: Color, val route: String = "")

@Composable
private fun MenuSection(title: String, items: List<MenuItem>, navController: NavController) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Text(
                title, fontSize = 13.sp, color = Color.Gray,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
            )
            items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (item.route.isNotEmpty()) navController.navigate(item.route) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = item.iconColor.copy(alpha = 0.1f)
                    ) {
                        Icon(
                            item.icon, null,
                            modifier = Modifier.padding(6.dp),
                            tint = item.iconColor
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(item.label, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFC0C4CC), modifier = Modifier.size(20.dp))
                }
                if (index < items.size - 1) {
                    Divider(
                        modifier = Modifier.padding(start = 60.dp),
                        color = Color(0xFFEBEEF5)
                    )
                }
            }
        }
    }
}
