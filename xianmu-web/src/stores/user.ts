import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getUser, setUser, clearAuth, setToken, setRefreshToken } from '@/utils/storage'
import { loginApi, logoutApi } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const userInfo = ref<any>(getUser())
  const isLoggedIn = ref(!!getUser())

  async function login(username: string, password: string) {
    const res: any = await loginApi({ username, password })
    const data = res.data
    setToken(data.accessToken)
    setRefreshToken(data.refreshToken)
    setUser({ userId: Number(data.userId), username: data.username, nickname: data.nickname, role: Number(data.role || 0) })
    userInfo.value = { userId: Number(data.userId), username: data.username, nickname: data.nickname, role: Number(data.role || 0) }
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

  return { userInfo, isLoggedIn, isAdmin, login, logout }
})
