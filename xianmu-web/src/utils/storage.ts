import type { AuthTokens, AuthUser } from '@/types/auth'

const TOKEN_KEY = 'xm_token'
const REFRESH_KEY = 'xm_refresh_token'
const USER_KEY = 'xm_user'

function readStorage(key: string): string | null {
  return localStorage.getItem(key)
}

function writeStorage(key: string, value: string) {
  localStorage.setItem(key, value)
}

export function getToken(): string | null {
  return readStorage(TOKEN_KEY)
}

export function setToken(token: string) {
  writeStorage(TOKEN_KEY, token)
}

export function getRefreshToken(): string | null {
  return readStorage(REFRESH_KEY)
}

export function setRefreshToken(token: string) {
  writeStorage(REFRESH_KEY, token)
}

export function setAuthTokens(tokens: AuthTokens) {
  setToken(tokens.accessToken)
  setRefreshToken(tokens.refreshToken)
}

export function getUser(): AuthUser | null {
  const raw = readStorage(USER_KEY)
  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw) as AuthUser
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export function setUser(user: AuthUser) {
  writeStorage(USER_KEY, JSON.stringify(user))
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem(USER_KEY)
}
