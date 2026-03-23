package com.xianmu.app.ui.login

import androidx.lifecycle.ViewModel
import com.xianmu.app.data.local.TokenManager
import com.xianmu.app.data.model.LoginRequest
import com.xianmu.app.data.model.RegisterRequest
import com.xianmu.app.data.remote.AuthApi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authApi: AuthApi,
    private val tokenManager: TokenManager
) : ViewModel() {

    suspend fun login(username: String, password: String): Boolean {
        val response = authApi.login(LoginRequest(username, password))
        if (response.code == 200 && response.data != null) {
            val data = response.data
            tokenManager.saveTokens(data.accessToken, data.refreshToken, data.userId, data.username, data.nickname)
            return true
        }
        return false
    }

    suspend fun register(username: String, password: String): Boolean {
        val response = authApi.register(RegisterRequest(username, password))
        return response.code == 200
    }
}
