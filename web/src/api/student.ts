import request from '../utils/request'
import { getCourseStudents } from './course'
import { getCourseHomework } from './homework'

/**
 * 获取我选修的课程
 */
export function getMyCourses() {
  return request({
    url: '/student/courses',
    method: 'get'
  })
}

/**
 * 获取我的班级
 */
export function getMyClasses() {
  return request({
    url: '/student/classes',
    method: 'get'
  })
}

/**
 * 获取学习进度
 */
export function getLearningProgress() {
  return request({
    url: '/student/progress',
    method: 'get'
  })
}

/**
  * 获取我的作业
  */
export function getMyHomework(params?: { q?: string; status?: string; page?: number; limit?: number }) {
  return request({
    url: '/student/homework',
    method: 'get',
    params
  })
}

/**
  * 获取我的待提交作业
  */
export function getMyPendingHomework() {
  return request({
    url: '/student/homework/pending',
    method: 'get'
  })
}

/**
 * 获取我已提交的作业详情（包括提交的内容）
 */
export function getMySubmittedHomework() {
  return request({
    url: '/student/homework/submitted',
    method: 'get'
  })
}

/**
 * 提交作业
 * @param homeworkId 作业ID
 * @param data 提交内容
 */
export function submitHomework(homeworkId: number, data: {
  content?: string
  imageUrls?: string
  attachmentUrls?: string
  originalAttachmentNames?: string
}) {
  return request({
    url: `/student/homework/${homeworkId}/submit`,
    method: 'post',
    data
  })
}

/**
 * 获取我的成绩
 */
export function getMyGrades() {
  return request({
    url: '/student/grades',
    method: 'get'
  })
}

/**
 * 获取学习进度
 */
export function getMyProgress() {
  return request({
    url: '/student/progress',
    method: 'get'
  })
}

// 导出新增的 API
export { getCourseStudents, getCourseHomework }

// ==================== 课程评价/评分 ====================

/**
 * 获取课程评价列表
 */
export function getCourseRatings(courseId: number) {
  return request({
    url: `/student/courses/${courseId}/ratings`,
    method: 'get'
  })
}

/**
 * 提交课程评价
 */
export function addCourseRating(courseId: number, data: { rating: number; review?: string }) {
  return request({
    url: `/student/courses/${courseId}/ratings`,
    method: 'post',
    data
  })
}

// ==================== 课程收藏 ====================

/**
 * 获取收藏的课程列表
 */
export function getFavoriteCourses() {
  return request({
    url: '/student/favorites',
    method: 'get'
  })
}

/**
 * 收藏课程
 */
export function addFavorite(courseId: number) {
  return request({
    url: `/student/courses/${courseId}/favorite`,
    method: 'post'
  })
}

/**
 * 取消收藏
 */
export function removeFavorite(courseId: number) {
  return request({
    url: `/student/courses/${courseId}/favorite`,
    method: 'delete'
  })
}

// ==================== 学习计划 ====================

/**
 * 获取学习计划列表
 */
export function getLearningPlans() {
  return request({
    url: '/student/plans',
    method: 'get'
  })
}

/**
 * 创建学习计划
 */
export function createLearningPlan(data: {
  title: string
  description?: string
  targetDate?: string
  status?: string
}) {
  return request({
    url: '/student/plans',
    method: 'post',
    data
  })
}

/**
 * 更新学习计划
 */
export function updateLearningPlan(planId: number, data: {
  title?: string
  description?: string
  targetDate?: string
  status?: string
}) {
  return request({
    url: `/student/plans/${planId}`,
    method: 'put',
    data
  })
}

/**
 * 删除学习计划
 */
export function deleteLearningPlan(planId: number) {
  return request({
    url: `/student/plans/${planId}`,
    method: 'delete'
  })
}

// ==================== 下载记录 ====================

/**
 * 获取下载历史
 */
export function getDownloadHistory(limit?: number) {
  return request({
    url: '/student/downloads',
    method: 'get',
    params: { limit }
  })
}

/**
 * 记录下载
 */
export function recordDownload(data: {
  fileType: string
  fileId: number
  fileName?: string
  fileUrl?: string
}) {
  return request({
    url: '/student/downloads',
    method: 'post',
    data
  })
}
