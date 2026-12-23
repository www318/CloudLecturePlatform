import request from '../utils/request'

export function getHistory(params?: { q?: string; page?: number; limit?: number }) {
  return request({
    url: '/history',
    method: 'get',
    params
  })
}

export function getRecentHistory(limit?: number) {
  return request({
    url: '/history/recent',
    method: 'get',
    params: { limit }
  })
}

export function clearHistory() {
  return request({
    url: '/history',
    method: 'delete'
  })
}

export function addHistory(lectureId: number | string) {
  return request({
    url: '/history',
    method: 'post',
    data: { lectureId }
  })
}

export function deleteHistoryItem(id: string | number) {
  return request({
    url: `/history/${id}`,
    method: 'delete'
  })
}
