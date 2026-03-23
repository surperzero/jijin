import request from './request'

export function getFundListApi(params: { page: number; size: number; type?: string }) {
  return request.get('/market/fund/list', { params })
}

export function getFundDetailApi(code: string) {
  return request.get(`/market/fund/${code}`)
}

export function getFundNavApi(code: string, limit?: number) {
  return request.get(`/market/fund/${code}/nav`, { params: { limit } })
}

export function getStockListApi(params: { page: number; size: number; sector?: string }) {
  return request.get('/market/stock/list', { params })
}

export function getStockDetailApi(code: string) {
  return request.get(`/market/stock/${code}`)
}

export function getStockKlineApi(code: string, klt?: number) {
  return request.get(`/market/stock/${code}/kline`, { params: { klt } })
}

export function getStockTrendsApi(code: string) {
  return request.get(`/market/stock/${code}/trends`)
}

export function searchMarketApi(keyword: string) {
  return request.get('/market/search', { params: { keyword } })
}
