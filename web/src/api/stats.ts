import request from '@/utils/request'
import type { ApiResponse } from './lecture'

export interface StatsOverview {
  activeUsers: number
  maxStudyHours: number
  newAnnotations: number
  totalCourses: number
  totalStudents: number
  totalTeachers: number
}

export interface HomeworkStat {
  id: number
  title: string
  deadline: string
  submittedCount: number
  totalStudents: number
}

export interface PopularCourse {
  id: number
  name: string
  description: string
  studentCount: number
  homeworkCount: number
  teacherName: string
}

export interface StudentLearningStat {
  id: number
  name: string
  level: number
  enrolledCourses: number
  username: string
  averageScore: number
}

export interface PlatformStats {
  totalUsers: number
  totalLectures: number
  totalViews: number
  storageUsage: number
}

export interface SubjectStat {
  name: string
  lectures: number
  views: number
}

export interface UserStat {
  username: string
  role: string
  upload: number
  view: number
  download: number
}

export function getStatsOverview() {
  return request.get<ApiResponse<StatsOverview>>('/stats/overview')
}

export function getHomeworkStats(courseId: number) {
  return request.get<ApiResponse<HomeworkStat[]>>(`/stats/homework/${courseId}`)
}

export function getPopularCourses() {
  return request.get<ApiResponse<PopularCourse[]>>('/stats/courses/popular')
}

export function getStudentLearningStats() {
  return request.get<ApiResponse<StudentLearningStat[]>>('/stats/students/learning')
}

export function getPlatformStats() {
  return request.get<ApiResponse<PlatformStats>>('/stats/platform')
}

export function getSubjectStats() {
  return request.get<ApiResponse<SubjectStat[]>>('/stats/subjects')
}

export function getUserStats() {
  return request.get<ApiResponse<UserStat[]>>('/stats/users')
}

export function getOverallChartData() {
  return request.get<ApiResponse<{ dates: string[]; visits: number[]; downloads: number[]; uploads: number[] }>>('/stats/charts/overall')
}
