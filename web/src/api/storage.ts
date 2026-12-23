import request from '@/utils/request'

// 存储空间申请API

export function getMyStorageRequests() {
  return request({
    url: '/api/storage-requests/my',
    method: 'get'
  })
}

export function createStorageRequest(data: any) {
  return request({
    url: '/api/storage-requests',
    method: 'post',
    data
  })
}

// 管理员API
export function getAllStorageRequests() {
  return request({
    url: '/api/storage-requests',
    method: 'get'
  })
}

export function getPendingStorageRequests() {
  return request({
    url: '/api/storage-requests/pending',
    method: 'get'
  })
}

export function getStorageRequestsByStatus(status: string) {
  return request({
    url: `/api/storage-requests/status/${status}`,
    method: 'get'
  })
}

export function getStorageStats() {
  return request({
    url: '/api/storage-requests/stats',
    method: 'get'
  })
}

export function approveStorageRequest(requestId: number) {
  return request({
    url: `/api/storage-requests/${requestId}/approve`,
    method: 'post'
  })
}

export function rejectStorageRequest(requestId: number, reason: string) {
  return request({
    url: `/api/storage-requests/${requestId}/reject`,
    method: 'post',
    data: { reason }
  })
}

export function deleteStorageRequest(requestId: number) {
  return request({
    url: `/api/storage-requests/${requestId}`,
    method: 'delete'
  })
}
