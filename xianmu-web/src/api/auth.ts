import request from './request'

export function loginApi(data: { username: string; password: string }) {
  return request.post('/auth/login', data)
}

export function registerApi(data: { username: string; password: string; nickname?: string; phone?: string }) {
  return request.post('/auth/register', data)
}

export function logoutApi() {
  return request.post('/auth/logout')
}

export function refreshTokenApi(refreshToken: string) {
  return request.post('/auth/refresh', null, { headers: { 'X-Refresh-Token': refreshToken } })
}

export function sendSmsCodeApi(phone: string) {
  return request.post('/auth/sms-code', null, { params: { phone } })
}
