import request from '@/utils/request'

export interface Share {
  id: number
  lectureId: number
  studentId?: number
  shareType: string
  shareCode?: string
  remark?: string
  createdAt: string
  expiresAt: string
  isActive: boolean
}

export function getShares() {
  return request.get<Share[]>('/shares')
}

export function getSharesByLecture(lectureId: number) {
  return request.get<Share[]>(`/shares/lecture/${lectureId}`)
}

export function getSharesByStudent(studentId: number) {
  return request.get<Share[]>(`/shares/student/${studentId}`)
}

export function createShare(data: { lectureId: number; studentId?: number; shareType: string; remark?: string }) {
  return request.post('/shares', data)
}

export function deleteShare(id: number) {
  return request.delete(`/shares/${id}`)
}
