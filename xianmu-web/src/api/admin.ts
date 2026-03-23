import request from './request'

// ========== User Management ==========
export function getAdminUsersApi(params: { page: number; size: number; keyword?: string }) {
  return request.get('/user/admin/users', { params })
}

export function updateUserStatusApi(id: number, status: number) {
  return request.put(`/user/admin/users/${id}/status`, { status })
}

export function updateUserRoleApi(id: number, role: number) {
  return request.put(`/user/admin/users/${id}/role`, { role })
}

// ========== AI Quota Management ==========
export function getAdminQuotasApi(params: { page: number; size: number }) {
  return request.get('/ai/admin/quotas', { params })
}

export function updateQuotaApi(userId: number, data: { totalQuota?: number; usedQuota?: number }) {
  return request.put(`/ai/admin/quotas/${userId}`, data)
}

export function resetQuotaApi(userId: number) {
  return request.post(`/ai/admin/quotas/${userId}/reset`)
}
