import request from '../utils/request'
import type { ApiResponse, Homework, Submission } from './lecture'

/**
 * 获取作业详情
 */
export function getHomeworkById(id: number) {
  return request.get<ApiResponse<Homework>>(`/homework/${id}`)
}

/**
 * 获取课程作业列表
 */
export function getCourseHomework(courseId: number) {
  return request.get<ApiResponse<Homework[]>>(`/homework/course/${courseId}`)
}

/**
 * 提交作业
 */
export function submitHomework(homeworkId: number, data: { content?: string; fileUrl?: string }) {
  return request.post<ApiResponse<Submission>>(`/homework/${homeworkId}/submit`, data)
}

/**
 * 获取作业提交列表
 */
export function getHomeworkSubmissions(homeworkId: number) {
  return request.get<ApiResponse<Submission[]>>(`/homework/${homeworkId}/submissions`)
}

/**
 * 布置作业（教师）
 */
export function createHomework(data: Partial<Homework>) {
  return request.post<ApiResponse<Homework>>('/homework', data)
}

/**
 * 更新作业（教师）
 */
export function updateHomework(id: number, data: Partial<Homework>) {
  return request.put<ApiResponse<Homework>>(`/homework/${id}`, data)
}

/**
 * 删除作业（教师）
 */
export function deleteHomework(id: number) {
  return request.delete<ApiResponse<void>>(`/homework/${id}`)
}

/**
 * 获取学生的作业列表
 */
export function getStudentHomeworkList(params?: { status?: 'pending' | 'submitted' | 'graded'; page?: number; limit?: number }) {
  return request.get<ApiResponse<Homework[]>>('/student/homework', { params })
}

/**
 * 获取作业统计信息
 */
export function getHomeworkStats(homeworkId: number) {
  return request.get<ApiResponse<{
    totalSubmissions: number
    gradedSubmissions: number
    averageScore: number
    submissionRate: number
  }>>(`/homework/${homeworkId}/stats`)
}

/**
 * 激活作业（教师）
 */
export function activateHomework(id: number) {
  return request.put<ApiResponse<Homework>>(`/homework/${id}/activate`)
}

/**
 * 停用作业（教师）
 */
export function deactivateHomework(id: number) {
  return request.put<ApiResponse<Homework>>(`/homework/${id}/deactivate`)
}

/**
 * 获取作业成绩分布
 */
export function getHomeworkGradeDistribution(homeworkId: number) {
  return request.get<ApiResponse<{
    gradeRanges: Array<{
      range: string
      count: number
      percentage: number
    }>
    averageScore: number
    medianScore: number
    highestScore: number
    lowestScore: number
  }>>(`/homework/${homeworkId}/grade-distribution`)
}

/**
 * 导出作业提交列表（教师）
 */
export function exportHomeworkSubmissions(homeworkId: number, format: 'excel' | 'csv') {
  return request.get<Blob>(`/homework/${homeworkId}/export`, {
    params: { format },
    responseType: 'blob'
  })
}

/**
 * 批量批改作业（教师）
 */
export function batchGradeHomework(homeworkId: number, data: Array<{
  submissionId: number
  score: number
  comment?: string
}>) {
  return request.post<ApiResponse<void>>(`/homework/${homeworkId}/batch-grade`, data)
}

/**
 * 获取作业历史版本
 */
export function getHomeworkHistory(id: number) {
  return request.get<ApiResponse<Array<{
    id: number
    title: string
    description: string
    deadline: string
    updatedAt: string
    updatedBy: string
  }>>> (`/homework/${id}/history`)
}

/**
 * 恢复作业历史版本（教师）
 */
export function restoreHomeworkVersion(id: number, versionId: number) {
  return request.put<ApiResponse<Homework>>(`/homework/${id}/restore/${versionId}`)
}
