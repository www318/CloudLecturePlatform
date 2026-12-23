import request from '../utils/request'
import type { ApiResponse, Announcement } from './lecture'

/**
 * 获取公告详情
 */
export function getAnnouncementById(id: number) {
  return request.get<ApiResponse<Announcement>>(`/announcements/${id}`)
}

/**
 * 获取课程公告列表
 */
export function getCourseAnnouncements(courseId: number) {
  return request.get<ApiResponse<Announcement[]>>(`/announcements/courses/${courseId}`)
}

/**
 * 发布公告（教师）
 */
export function createAnnouncement(data: Partial<Announcement>) {
  return request.post<ApiResponse<Announcement>>('/announcements', data)
}

/**
 * 更新公告（教师）
 */
export function updateAnnouncement(id: number, data: Partial<Announcement>) {
  return request.put<ApiResponse<Announcement>>(`/announcements/${id}`, data)
}

/**
 * 删除公告（教师）
 */
export function deleteAnnouncement(id: number) {
  return request.delete<ApiResponse<void>>(`/announcements/${id}`)
}
