import request from '../utils/request'
import type { ApiResponse, Course, Student } from './lecture'

/**
 * 获取所有用户 (管理端)
 */
export function getAllUsers() {
  return request.get<ApiResponse<Student[]>>('/admin/users')
}

/**
 * 获取所有课程 (管理端)
 */
export function getAllCourses() {
  return request.get<ApiResponse<any[]>>('/admin/courses')
}

/**
 * 创建课程 (管理端)
 */
export function createCourse(data: Partial<Course>) {
  return request.post<ApiResponse<Course>>('/courses', data)
}

/**
 * 更新课程 (管理端)
 */
export function updateCourse(id: number, data: Partial<Course>) {
  return request.put<ApiResponse<Course>>(`/courses/${id}`, data)
}

/**
 * 删除课程 (管理端)
 */
export function deleteCourse(id: number) {
  return request.delete<ApiResponse<void>>(`/courses/${id}`)
}

/**
 * 获取待审核讲义列表
 */
export function getPendingLectures() {
  return request.get<ApiResponse<any[]>>('/admin/lectures/pending')
}

/**
 * 审核通过讲义
 */
export function approveLecture(id: number) {
  return request.post<ApiResponse<void>>(`/admin/lectures/${id}/approve`)
}

/**
 * 拒绝讲义
 */
export function rejectLecture(id: number, reason: string) {
  return request.post<ApiResponse<void>>(`/admin/lectures/${id}/reject`, { reason })
}

/**
 * 获取待审核课程列表
 */
export function getPendingCourses() {
  return request.get<ApiResponse<any[]>>('/admin/courses/pending')
}

/**
 * 审核通过课程
 */
export function approveCourse(id: number) {
  return request.post<ApiResponse<void>>(`/admin/courses/${id}/approve`)
}

/**
 * 拒绝课程
 */
export function rejectCourse(id: number, reason: string) {
  return request.post<ApiResponse<void>>(`/admin/courses/${id}/reject`, { reason })
}

/**
 * 获取所有教师列表
 */
export function getAllTeachers() {
  return request.get<ApiResponse<any[]>>('/contacts/teachers')
}

export interface SystemStats {
  userCount: number;
  courseCount: number;
  activeUserCount: number;
  storageUsed: number;
}

export interface SystemLog {
  id: number;
  operator: string;
  action: string;
  ip: string;
  time: string;
}

export interface SystemException {
  id: number;
  message: string;
  stack: string;
  time: string;
}

export interface CacheStats {
  hitRate: number;
  memoryUsed: number;
  keyCount: number;
}

/**
 * 获取系统统计数据
 */
export function getStats() {
  return request.get<ApiResponse<SystemStats>>('/admin/stats')
}

/**
 * 删除用户
 * @param id 用户ID
 */
export function deleteUser(id: number) {
  return request.delete<ApiResponse<void>>(`/admin/users/${id}`)
}

/**
 * 更新用户
 * @param id 用户ID
 * @param data 用户数据
 */
export function updateUser(id: number, data: { name?: string; role?: string }) {
  return request.put<ApiResponse<void>>(`/admin/users/${id}`, data)
}

/**
 * 获取系统日志
 */
export function getSystemLogs(params?: Record<string, unknown>) {
  return request.get<ApiResponse<SystemLog[]>>('/admin/logs', { params })
}

/**
 * 获取系统异常
 */
export function getSystemExceptions() {
  return request.get<ApiResponse<SystemException[]>>('/admin/exceptions')
}

/**
 * 获取缓存统计
 */
export function getCacheStats() {
  return request.get<ApiResponse<CacheStats>>('/admin/cache/stats')
}

/**
 * 清理全部缓存
 */
export function clearAllCache() {
  return request.post<ApiResponse<void>>('/admin/cache/clear')
}

/**
 * 清理过期缓存
 */
export function clearExpiredCache() {
  return request.post<ApiResponse<void>>('/admin/cache/clear-expired')
}

/**
 * 获取系统监控数据 - CPU、内存、线程数等
 */
export function getSystemMonitor() {
  return request.get<ApiResponse<any>>('/admin/monitor/system')
}

/**
 * 获取数据库连接池状态
 */
export function getDatabaseMonitor() {
  return request.get<ApiResponse<any>>('/admin/monitor/database')
}

/**
 * 获取Redis缓存状态
 */
export function getRedisMonitor() {
  return request.get<ApiResponse<any>>('/admin/monitor/redis')
}

/**
 * 获取系统健康状态
 */
export function getHealthStatus() {
  return request.get<ApiResponse<any>>('/admin/monitor/health')
}
