import request from '../utils/request'
import { getCourseStudents } from './course'
import { getCourseGrades } from './grade'

export interface Homework {
  id?: number
  courseId: number
  title: string
  description?: string
  deadline?: string
  maxScore?: number
  attachmentUrls?: string  // 多个附件URL，用逗号分隔
  attachmentOriginalNames?: string  // 多个附件原始文件名，用逗号分隔
  imageUrls?: string  // 多个图片URL，用逗号分隔
  courseName?: string
  submissionCount?: number
}

export interface Submission {
  id: number
  homeworkId: number
  studentId: number
  studentName?: string
  content?: string
  fileUrl?: string
  status: string
  submittedAt?: string
  score?: number
  comment?: string
}

/**
 * 获取我教授的课程
 */
export function getMyCourses() {
  return request({
    url: '/teacher/courses',
    method: 'get'
  })
}

/**
 * 创建课程
 */
export function createCourse(data: {
  name: string
  description?: string
  coverImage?: string
  maxStudents?: number
}) {
  return request({
    url: '/teacher/courses',
    method: 'post',
    data
  })
}

/**
 * 更新课程
 */
export function updateCourse(courseId: number, data: {
  name?: string
  description?: string
  coverImage?: string
  maxStudents?: number
  status?: string
}) {
  return request({
    url: `/teacher/courses/${courseId}`,
    method: 'put',
    data
  })
}

/**
 * 删除课程
 */
export function deleteCourse(courseId: number) {
  return request({
    url: `/teacher/courses/${courseId}`,
    method: 'delete'
  })
}

/**
 * 发布课程
 */
export function publishCourse(courseId: number) {
  return request({
    url: `/teacher/courses/${courseId}/publish`,
    method: 'post'
  })
}

/**
 * 下架课程
 */
export function unpublishCourse(courseId: number) {
  return request({
    url: `/teacher/courses/${courseId}/unpublish`,
    method: 'post'
  })
}

/**
 * 获取我的学生
 */
export function getMyStudents() {
  return request({
    url: '/teacher/students',
    method: 'get'
  })
}

/**
 * 布置作业
 * @param courseId 课程ID
 * @param data 作业信息
 */
export function assignHomework(courseId: number, data: Homework) {
  console.log('API call - assignHomework:', { courseId, data })
  return request({
    url: `/teacher/courses/${courseId}/homework`,
    method: 'post',
    data
  })
}

/**
 * 获取课程作业列表
 * @param courseId 课程ID
 */
export function getCourseHomework(courseId: number) {
  return request({
    url: `/teacher/courses/${courseId}/homework`,
    method: 'get'
  })
}

/**
 * 更新作业
 * @param homeworkId 作业ID
 * @param data 作业信息
 */
export function updateHomework(homeworkId: number, data: Partial<Homework>) {
  return request({
    url: `/homework/${homeworkId}`,
    method: 'put',
    data
  })
}

/**
 * 删除作业
 * @param homeworkId 作业ID
 */
export function deleteHomework(homeworkId: number) {
  return request({
    url: `/homework/${homeworkId}`,
    method: 'delete'
  })
}

/**
 * 获取成绩
 * @param courseId 课程ID
 */
export function getGrades(courseId: number) {
  return request({
    url: `/grades/courses/${courseId}`,
    method: 'get'
  })
}

/**
 * 获取作业提交列表
 */
export function getHomeworkSubmissionsList(homeworkId: number) {
  return request({
    url: `/homework/${homeworkId}/submissions`,
    method: 'get'
  })
}

/**
 * 获取待批改作业数量
 */
export function getPendingSubmissionsCount() {
  return request({
    url: '/teacher/pending-grading',
    method: 'get'
  })
}

/**
 * 获取最近的作业提交
 */
export function getRecentSubmissions() {
  return request({
    url: '/teacher/recent-submissions',
    method: 'get'
  })
}

/**
 * 获取待批改的提交列表
 */
export function getPendingGradingSubmissions() {
  return request({
    url: '/teacher/pending-grading',
    method: 'get'
  })
}

/**
 * 批改作业
 * @param submissionId 提交ID
 * @param data 包含 score 和 comment
 */
export function gradeSubmission(submissionId: number, data: {
  score: number
  comment?: string
}) {
  return request({
    url: `/grades/submissions/${submissionId}`,
    method: 'post',
    data
  })
}

/**
 * 获取作业的所有提交详情
 * @param homeworkId 作业ID
 */
export function getHomeworkAllSubmissions(homeworkId: number) {
  return request({
    url: `/homework/${homeworkId}/submissions`,
    method: 'get'
  })
}

/**
 * 获取课程学生列表
 * @param courseId 课程ID
 */
export function getCourseEnrollments(courseId: number) {
  return request({
    url: `/teacher/courses/${courseId}/enrollments`,
    method: 'get'
  })
}

/**
 * 获取课程统计数据
 * @param courseId 课程ID
 */
export function getCourseStats(courseId: number) {
  return request({
    url: `/teacher/courses/${courseId}/stats`,
    method: 'get'
  })
}

/**
 * 添加学生到课程
 * @param courseId 课程ID
 * @param studentId 学生ID
 */
export function addStudentToCourse(courseId: number, studentId: number) {
  return request({
    url: `/teacher/courses/${courseId}/students/${studentId}`,
    method: 'post'
  })
}

/**
 * 从课程移除学生
 * @param courseId 课程ID
 * @param studentId 学生ID
 */
export function removeStudentFromCourse(courseId: number, studentId: number) {
  return request({
    url: `/teacher/courses/${courseId}/students/${studentId}`,
    method: 'delete'
  })
}

/**
 * 导出从其他模块导入的 API
 */
export { getCourseStudents, getCourseGrades }
