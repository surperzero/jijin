import request from './request'

// ========== Portfolio ==========
export function createPortfolioApi(data: any) {
  return request.post('/trade/portfolio', data)
}

export function getPortfolioListApi() {
  return request.get('/trade/portfolio/list')
}

export function getPortfolioDetailApi(id: number) {
  return request.get(`/trade/portfolio/${id}`)
}

export function updatePortfolioApi(id: number, data: any) {
  return request.put(`/trade/portfolio/${id}`, data)
}

export function deletePortfolioApi(id: number) {
  return request.delete(`/trade/portfolio/${id}`)
}

export function refreshPortfolioApi(id: number) {
  return request.post(`/trade/portfolio/${id}/refresh`)
}

// ========== Position ==========
export function getPositionsApi(portfolioId: number, type?: number) {
  return request.get(`/trade/position/${portfolioId}`, { params: type != null ? { type } : {} })
}

// ========== 组合交易记录 ==========
export function getPortfolioOrdersApi(portfolioId: number, page: number, size: number) {
  return request.get(`/trade/order/portfolio/${portfolioId}`, { params: { page, size } })
}

// ========== Stock Trade ==========
export function placeStockOrderApi(data: any) {
  return request.post('/trade/stock/order', data)
}

export function getStockOrdersApi(params: { page: number; size: number }) {
  return request.get('/trade/stock/orders', { params })
}

// ========== Fund Trade ==========
export function buyFundApi(data: any) {
  return request.post('/trade/fund/buy', data)
}

export function sellFundApi(data: any) {
  return request.post('/trade/fund/sell', data)
}

export function getFundOrdersApi(params: { page: number; size: number }) {
  return request.get('/trade/fund/orders', { params })
}

// ========== Fund DCA (定投) ==========
export function createFundDcaPlanApi(data: any) {
  return request.post('/trade/fund/dca', data)
}

export function getFundDcaPlansApi() {
  return request.get('/trade/fund/dca/list')
}

export function cancelFundDcaPlanApi(id: number) {
  return request.delete(`/trade/fund/dca/${id}`)
}

// ========== 自持基金 ==========
export function addSelfHeldPositionApi(data: any) {
  return request.post('/trade/fund/self-held/add', data)
}

// ========== 撤单 ==========
export function cancelFundOrderApi(id: number) {
  return request.post(`/trade/fund/order/${id}/cancel`)
}

// ========== 投资足迹 ==========
export function getMyFootprintsApi() {
  return request.get('/trade/footprint/list')
}

export function toggleFootprintVisibilityApi(id: number) {
  return request.put(`/trade/footprint/${id}/visibility`)
}

export function getUserFootprintsApi(userId: number) {
  return request.get(`/trade/footprint/user/${userId}`)
}

// ========== Legacy (deprecated) ==========
export function placeOrderApi(data: any) {
  return request.post('/trade/order', data)
}

export function getOrderListApi(params: { page: number; size: number }) {
  return request.get('/trade/order/list', { params })
}

// ========== 自选 ==========
export function getWatchlistGroupsApi() {
  return request.get('/trade/watchlist/group')
}

export function createWatchlistGroupApi(name: string) {
  return request.post('/trade/watchlist/group', { name })
}

export function renameWatchlistGroupApi(id: number, name: string) {
  return request.put(`/trade/watchlist/group/${id}`, { name })
}

export function deleteWatchlistGroupApi(id: number) {
  return request.delete(`/trade/watchlist/group/${id}`)
}

export function getWatchlistStocksApi(groupId?: number) {
  return request.get('/trade/watchlist/stocks', { params: groupId != null ? { groupId } : {} })
}

export function addWatchlistStockApi(data: { groupId: number; code: string; name: string; type: number }) {
  return request.post('/trade/watchlist/stock', data)
}

export function removeWatchlistStockApi(id: number) {
  return request.delete(`/trade/watchlist/stock/${id}`)
}

export function checkWatchlistApi(code: string) {
  return request.get(`/trade/watchlist/check/${code}`)
}
