import request from './request'

export function searchPortfoliosApi(keyword: string, page: number, size: number) {
  return request.get('/trade/discover/portfolios', { params: { keyword, page, size } })
}

export function searchFootprintsApi(keyword: string, page: number, size: number) {
  return request.get('/trade/discover/footprints', { params: { keyword, page, size } })
}

export function getUserPortfoliosApi(userId: number) {
  return request.get(`/trade/discover/user/${userId}/portfolios`)
}

export function getUserFootprintsApi(userId: number) {
  return request.get(`/trade/discover/user/${userId}/footprints`)
}
