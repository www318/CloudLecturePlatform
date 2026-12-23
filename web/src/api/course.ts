import request from '../utils/request'
import type { ApiResponse, Course, CourseStats, Student } from './lecture'

/**
 * 获取所有课程
 */
export function getCourses() {
  return request.get<ApiResponse<Course[]>>('/courses')
}

/**
 * 获取所有已发布课程（公开）
 */
export function getPublishedCourses() {
  return request.get<ApiResponse<Course[]>>('/courses/published')
}

/**
 * 获取课程详情
 */
export function getCourseById(id: number) {
  return request.get<ApiResponse<Course>>(`/courses/${id}`)
}

/**
 * 获取课程统计
 */
export function getCourseStats(id: number) {
  return request.get<ApiResponse<CourseStats>>(`/courses/${id}/stats`)
}

/**
 * 学生选课
 */
export function enrollCourse(id: number) {
  return request.post<ApiResponse<void>>(`/courses/${id}/enroll`)
}

/**
 * 学生退课
 */
export function dropCourse(id: number) {
  return request.delete<ApiResponse<void>>(`/courses/${id}/enroll`)
}

/**
 * 获取选课学生列表
 */
export function getCourseStudents(id: number) {
  return request.get<ApiResponse<Student[]>>(`/courses/${id}/students`)
}

/**
 * 创建课程（教师）
 */
export function createCourse(data: Partial<Course>) {
  return request.post<ApiResponse<Course>>('/courses', data)
}

/**
 * 更新课程（教师）
 */
export function updateCourse(id: number, data: Partial<Course>) {
  return request.put<ApiResponse<Course>>(`/courses/${id}`, data)
}

/**
 * 删除课程（教师）
 */
export function deleteCourse(id: number) {
  return request.delete<ApiResponse<void>>(`/courses/${id}`)
}
