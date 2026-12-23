import request from '../utils/request'
import type { ApiResponse, Course } from './lecture'

export interface FavoriteFolder {
  id: number;
  name: string;
  description?: string;
  count: number;
  createdAt: string;
}

export function getFavorites(params?: { q?: string; page?: number; limit?: number }) {
  return request.get<ApiResponse<FavoriteFolder[]>>('/favorites', { params })
}

export function createFavorite(data: { name: string; description?: string }) {
  return request.post<ApiResponse<FavoriteFolder>>('/favorites', data)
}

export function collectLecture(lectureId: number) {
  return request.post<ApiResponse<void>>(`/favorites/lectures/${lectureId}`)
}

export function uncollectLecture(lectureId: number) {
  return request.delete<ApiResponse<void>>(`/favorites/lectures/${lectureId}`)
}

export function getMyHistory() {
  return request.get<ApiResponse<Course[]>>('/student/courses')
}
