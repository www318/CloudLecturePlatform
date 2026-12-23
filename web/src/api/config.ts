import request from '@/utils/request'

export interface ConfigValue {
  key: string
  value: string
  description: string
  category: string
}

export interface PermissionConfig {
  module: string
  admin: string[]
  teacher: string[]
  student: string[]
}

export interface StorageRequest {
  id: number
  userId: number
  username: string
  currentCapacity: number
  targetCapacity: number
  status: 'pending' | 'approved' | 'rejected'
  createdAt: string
}

export function getConfig(key: string) {
  return request.get<ConfigValue>(`/admin/config/${key}`)
}

export function setConfig(key: string, value: string) {
  return request.put(`/admin/config/${key}`, { value })
}

export function getAllConfigs() {
  return request.get<ConfigValue[]>('/admin/config')
}

export function getPermissionConfig() {
  return request.get<PermissionConfig[]>('/admin/config/permissions')
}

export function savePermissionConfig(data: PermissionConfig[]) {
  return request.put('/admin/config/permissions', data)
}

export function getStorageRequests() {
  return request.get<StorageRequest[]>('/admin/config/storage-requests')
}

export function approveStorageRequest(id: number) {
  return request.post(`/admin/config/storage-requests/${id}/approve`)
}

export function rejectStorageRequest(id: number) {
  return request.post(`/admin/config/storage-requests/${id}/reject`)
}
