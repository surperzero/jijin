import request from './request'

export function createFamilyApi(data: { name: string }) {
  return request.post('/family', data)
}

export function getFamilyDetailApi(id: number) {
  return request.get(`/family/${id}`)
}

export function getMyFamilyApi() {
  return request.get('/family/my')
}

export function getMembersApi(familyId: number) {
  return request.get(`/family/${familyId}/members`)
}

export function joinFamilyApi(inviteCode: string) {
  return request.post(`/family/join/${inviteCode}`)
}

export function setMemberRoleApi(familyId: number, userId: number, role: number) {
  return request.put(`/family/${familyId}/member/${userId}/role`, { role })
}

export function removeMemberApi(familyId: number, userId: number) {
  return request.delete(`/family/${familyId}/member/${userId}`)
}

export function createApprovalApi(familyId: number, data: any) {
  return request.post(`/family/${familyId}/approval`, data)
}

export function getApprovalListApi(familyId: number) {
  return request.get(`/family/${familyId}/approval/list`)
}

export function handleApprovalApi(approvalId: number, status: number) {
  return request.put(`/family/approval/${approvalId}`, { status })
}

export function getFamilyPortfoliosApi(familyId: number) {
  return request.get(`/family/${familyId}/portfolios`)
}

// ========== 家庭组合 CRUD ==========

export function createFamilyPortfolioApi(familyId: number, data: any) {
  return request.post(`/family/${familyId}/portfolio`, data)
}

export function updateFamilyPortfolioApi(familyId: number, portfolioId: number, data: any) {
  return request.put(`/family/${familyId}/portfolio/${portfolioId}`, data)
}

export function deleteFamilyPortfolioApi(familyId: number, portfolioId: number) {
  return request.delete(`/family/${familyId}/portfolio/${portfolioId}`)
}

// ========== 出资管理 ==========

export function contributeApi(familyId: number, amount: number) {
  return request.post(`/family/${familyId}/contribute`, { amount })
}

export function withdrawApi(familyId: number, amount: number) {
  return request.post(`/family/${familyId}/withdraw`, { amount })
}

export function getContributionsApi(familyId: number) {
  return request.get(`/family/${familyId}/contributions`)
}

// ========== 家庭交易 ==========

export function familyTradeApi(familyId: number, data: any) {
  return request.post(`/family/${familyId}/trade`, data)
}

// ========== 添加持仓 ==========

export function addFamilyPositionApi(familyId: number, data: any) {
  return request.post(`/family/${familyId}/position/add`, data)
}

// ========== 交易记录 ==========

export function getFamilyPortfolioOrdersApi(familyId: number, portfolioId: number, page: number, size: number) {
  return request.get(`/family/${familyId}/portfolio/${portfolioId}/orders`, { params: { page, size } })
}
