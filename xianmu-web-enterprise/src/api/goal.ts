import request from './request'

export function createGoalApi(data: any) {
  return request.post('/goal', data)
}

export function getGoalListApi() {
  return request.get('/goal/list')
}

export function getGoalDetailApi(id: number) {
  return request.get(`/goal/${id}`)
}

export function updateGoalApi(id: number, data: any) {
  return request.put(`/goal/${id}`, data)
}

export function deleteGoalApi(id: number) {
  return request.delete(`/goal/${id}`)
}

export function getGoalProgressApi(goalId: number) {
  return request.get(`/goal/${goalId}/progress`)
}

export function getGoalPortfoliosApi(goalId: number) {
  return request.get(`/goal/${goalId}/portfolios`)
}

export function getUnlinkedPortfoliosApi(goalId: number) {
  return request.get(`/goal/${goalId}/unlinked-portfolios`)
}

export function bindPortfolioApi(goalId: number, portfolioId: number) {
  return request.post(`/goal/${goalId}/bindPortfolio`, null, { params: { portfolioId } })
}

export function unbindPortfolioApi(goalId: number, portfolioId: number) {
  return request.post(`/goal/${goalId}/unbindPortfolio`, null, { params: { portfolioId } })
}
