export interface AuthUser {
  userId: number
  username: string
  nickname?: string
  role: number
}

export interface AuthTokens {
  accessToken: string
  refreshToken: string
}

export interface LoginResponse extends AuthTokens, AuthUser {}

export interface ApiResponse<T> {
  code: number
  msg: string
  data: T
}
