import request from './request'

export function diagnosePortfolioApi(portfolioId: number) {
  return request.post(`/ai/diagnose/portfolio/${portfolioId}`, null, { timeout: 120000 })
}

export function getReportApi(id: number) {
  return request.get(`/ai/diagnose/report/${id}`)
}

export function aiChatApi(data: { sessionId?: number; message: string }) {
  return request.post('/ai/chat', data, { timeout: 120000 })
}

export function getChatHistoryApi(sessionId: number) {
  return request.get(`/ai/chat/history/${sessionId}`)
}

export function getAiQuotaApi() {
  return request.get('/ai/quota')
}

export function getChatSessionsApi() {
  return request.get('/ai/chat/sessions')
}
