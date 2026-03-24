import request from './request'

export function getNewsListApi(params: { page: number; size: number; category?: number }) {
  return request.get('/news/list', { params })
}

export function getNewsDetailApi(id: number) {
  return request.get(`/news/${id}`)
}

export function getRelatedNewsApi(stockCode: string) {
  return request.get(`/news/related/${stockCode}`)
}

export function getFlashNewsApi() {
  return request.get('/news/flash')
}
