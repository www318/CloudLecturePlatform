import request from '@/utils/request'

export interface AdminType {
  key: string
  name: string
  permissions: string[]
}

export interface AdminInfo {
  id: number
  userId: number
  username: string
  name: string
  avatar: string | null
  level: number
  adminType: string
  adminTypeName: string
  isSuperAdmin: boolean
}

export interface UserSearchResult {
  userId: number
  username: string
  name: string
  role: string
}

export function getAdminList() {
  return request.get('/admin/permissions/list')
}

export function getAdminTypes() {
  return request.get('/admin/permissions/types')
}

export function assignAdmin(data: {
  userId: number
  adminType: string
  level?: number
  isSuperAdmin?: boolean
}) {
  return request.post('/admin/permissions/assign', data)
}

export function updateAdmin(adminId: number, data: {
  adminType?: string
  level?: number
  isSuperAdmin?: boolean
  permissions?: string
}) {
  return request.put(`/admin/permissions/update/${adminId}`, data)
}

export function revokeAdmin(adminId: number) {
  return request.delete(`/admin/permissions/revoke/${adminId}`)
}

export function getUserAdminStatus(userId: number) {
  return request.get(`/admin/permissions/user/${userId}`)
}

export function searchNonAdmins(keyword: string) {
  return request.get('/admin/permissions/search', { params: { keyword } })
}
