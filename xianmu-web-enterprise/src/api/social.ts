import request from './request'

export function publishPostApi(data: any) {
  return request.post('/social/post', data)
}

export function getPostListApi(params: { page: number; size: number }) {
  return request.get('/social/post/list', { params })
}

export function getPostDetailApi(id: number) {
  return request.get(`/social/post/${id}`)
}

export function deletePostApi(id: number) {
  return request.delete(`/social/post/${id}`)
}

export function addCommentApi(postId: number, data: any) {
  return request.post(`/social/post/${postId}/comment`, data)
}

export function followApi(userId: number) {
  return request.post(`/social/follow/${userId}`)
}

export function unfollowApi(userId: number) {
  return request.delete(`/social/follow/${userId}`)
}

export function getFollowListApi() {
  return request.get('/social/follow/list')
}

export function getFansListApi() {
  return request.get('/social/fans/list')
}

export function getCommentsApi(postId: number) {
  return request.get(`/social/post/${postId}/comments`)
}

export function likePostApi(postId: number) {
  return request.post(`/social/post/${postId}/like`)
}

export function unlikePostApi(postId: number) {
  return request.delete(`/social/post/${postId}/like`)
}

export function likeCommentApi(commentId: number) {
  return request.post(`/social/comment/${commentId}/like`)
}

export function unlikeCommentApi(commentId: number) {
  return request.delete(`/social/comment/${commentId}/like`)
}
