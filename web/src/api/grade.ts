import request from '../utils/request'
import type { ApiResponse, Grade, GradeStats } from './lecture'

/**
 * 给作业评分（教师）
 */
export function gradeSubmission(submissionId: number, data: { score: number; comment?: string }) {
  return request.post<ApiResponse<Grade>>(`/grades/submissions/${submissionId}`, data)
}

/**
 * 更新成绩（教师）
 */
export function updateGrade(id: number, data: { score?: number; comment?: string }) {
  return request.put<ApiResponse<Grade>>(`/grades/${id}`, data)
}

/**
 * 获取课程成绩列表（教师）
 */
export function getCourseGrades(courseId: number) {
  return request.get<ApiResponse<Grade[]>>(`/grades/courses/${courseId}`)
}

/**
 * 获取课程成绩统计（教师）
 */
export function getCourseGradeStats(courseId: number) {
  return request.get<ApiResponse<GradeStats>>(`/grades/courses/${courseId}/stats`)
}

/**
 * 学生查看自己的成绩
 */
export function getMyGrades() {
  return request.get<ApiResponse<Grade[]>>('/grades/my')
}

/**
 * 学生查看自己的成绩统计
 */
export function getMyGradeStats() {
  return request.get<ApiResponse<GradeStats>>('/grades/my/stats')
}

/**
 * 删除成绩（教师）
 */
export function deleteGrade(id: number) {
  return request.delete<ApiResponse<void>>(`/grades/${id}`)
}
