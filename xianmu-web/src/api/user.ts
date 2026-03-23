import request from './request'

export function getProfileApi() {
  return request.get('/user/profile')
}

export function updateProfileApi(data: any) {
  return request.put('/user/profile', data)
}

export function getSettingsApi() {
  return request.get('/user/settings')
}

export function updateSettingsApi(data: any) {
  return request.put('/user/settings', data)
}
