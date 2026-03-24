import axios, { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuth, getRefreshToken, getToken, setAuthTokens } from '@/utils/storage'
import type { ApiResponse, AuthTokens } from '@/types/auth'
import router from '@/router'

interface RetriableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

const API_BASE_URL = import.meta.env.VITE_API_BASE as string
const AUTH_REFRESH_PATH = '/auth/refresh'

const service = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
})

const refreshClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
})

let refreshPromise: Promise<string> | null = null
let redirectingToLogin = false

function isRefreshRequest(url?: string) {
  return (url || '').includes(AUTH_REFRESH_PATH)
}

function attachToken(config: InternalAxiosRequestConfig, token: string) {
  config.headers = config.headers ?? {}
  config.headers.Authorization = `Bearer ${token}`
  return config
}

function redirectToLogin(message?: string) {
  clearAuth()

  if (message) {
    ElMessage.error(message)
  }

  if (!redirectingToLogin && router.currentRoute.value.path !== '/login') {
    redirectingToLogin = true
    void router.push('/login').finally(() => {
      redirectingToLogin = false
    })
  }
}

async function refreshAccessToken() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    throw new Error('No refresh token')
  }

  if (!refreshPromise) {
    refreshPromise = refreshClient
      .post<ApiResponse<AuthTokens>>(AUTH_REFRESH_PATH, null, {
        headers: {
          'X-Refresh-Token': refreshToken,
        },
      })
      .then(({ data }) => {
        if (data.code !== 200 || !data.data?.accessToken || !data.data?.refreshToken) {
          throw new Error(data.msg || 'Session refresh failed')
        }

        setAuthTokens(data.data)
        return data.data.accessToken
      })
      .finally(() => {
        refreshPromise = null
      })
  }

  return refreshPromise
}

service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      attachToken(config, token)
    }
    return config
  },
  (error) => Promise.reject(error)
)

service.interceptors.response.use(
  (async (response: AxiosResponse) => {
    const res = response.data as ApiResponse<unknown>

    if (res.code === 401) {
      const originalRequest = response.config as RetriableRequestConfig
      if (isRefreshRequest(originalRequest.url) || originalRequest._retry) {
        redirectToLogin(res.msg || 'Session expired')
        return Promise.reject(new Error(res.msg || 'Session expired'))
      }

      originalRequest._retry = true

      try {
        const nextAccessToken = await refreshAccessToken()
        attachToken(originalRequest, nextAccessToken)
        return service(originalRequest)
      } catch (error) {
        redirectToLogin('Session expired, please log in again')
        return Promise.reject(error)
      }
    }

    if (res.code !== 200) {
      ElMessage.error(res.msg || 'Request failed')
      return Promise.reject(new Error(res.msg || 'Request failed'))
    }

    return res
  }) as any,
  async (error: AxiosError) => {
    const originalRequest = error.config as RetriableRequestConfig | undefined
    const status = error.response?.status

    if (status === 401 && originalRequest && !originalRequest._retry && !isRefreshRequest(originalRequest.url)) {
      originalRequest._retry = true

      try {
        const nextAccessToken = await refreshAccessToken()
        attachToken(originalRequest, nextAccessToken)
        return service(originalRequest)
      } catch (refreshError) {
        redirectToLogin('Session expired, please log in again')
        return Promise.reject(refreshError)
      }
    }

    if (status === 401) {
      redirectToLogin('Session expired, please log in again')
      return Promise.reject(error)
    }

    ElMessage.error(error.message || 'Network error')
    return Promise.reject(error)
  }
)

export default service
