import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { AuthUser, LoginResponse } from '@/types/auth'
import { getToken, getUser, setUser, clearAuth, setAuthTokens } from '@/utils/storage'
import { loginApi, logoutApi } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const userInfo = ref<AuthUser | null>(getUser())
  const isLoggedIn = ref(!!getToken())

  function syncFromStorage() {
    userInfo.value = getUser()
    isLoggedIn.value = !!getToken()
  }

  async function login(username: string, password: string) {
    const res = await loginApi({ username, password })
    const data = res.data as LoginResponse
    const nextUser: AuthUser = {
      userId: Number(data.userId),
      username: data.username,
      nickname: data.nickname,
      role: Number(data.role || 0),
    }

    setAuthTokens({
      accessToken: data.accessToken,
      refreshToken: data.refreshToken,
    })
    setUser(nextUser)
    userInfo.value = nextUser
    isLoggedIn.value = true
    return data
  }

  async function logout() {
    try {
      await logoutApi()
    } finally {
      clearAuth()
      userInfo.value = null
      isLoggedIn.value = false
    }
  }

  const isAdmin = computed(() => userInfo.value?.role === 1)

  if (typeof window !== 'undefined') {
    window.addEventListener('storage', (event) => {
      if (event.key === null || ['xm_token', 'xm_refresh_token', 'xm_user'].includes(event.key)) {
        syncFromStorage()
      }
    })
  }

  return { userInfo, isLoggedIn, isAdmin, login, logout, syncFromStorage }
})
