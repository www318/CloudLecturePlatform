import request from '../utils/request'

export interface LearningOverview {
  totalCourses: number
  completedCourses: number
  totalHomework: number
  completedHomework: number
  completionRate: number
  averageScore: number
  totalGrades: number
}

export interface LearningTrend {
  trend: string
  change: number
  averageChange: number
  firstScore: number
  lastScore: number
  totalGrades: number
  message: string
}

export interface LearningBehavior {
  totalLearningSessions: number
  thisWeekDays: number
  peakHour: number
  onTimeSubmission: number
  lateSubmission: number
  punctualityRate: number
}

export interface LearningReport {
  overview: LearningOverview
  trend: LearningTrend
  behavior: LearningBehavior
  suggestions: string[]
  generatedAt: string
}

/**
 * 获取学习概览
 */
export function getLearningOverview() {
  return request.get<ApiResponse<LearningOverview>>('/learning/overview')
}

/**
 * 获取学习趋势
 */
export function getLearningTrend() {
  return request.get<ApiResponse<LearningTrend>>('/learning/trend')
}

/**
 * 获取学习行为分析
 */
export function getLearningBehavior() {
  return request.get<ApiResponse<LearningBehavior>>('/learning/behavior')
}

/**
 * 生成学情分析报告
 */
export function generateLearningReport() {
  return request.get<ApiResponse<LearningReport>>('/learning/report')
}

/**
 * 获取班级学情统计
 */
export function getCourseStats(courseId: number) {
  return request.get<ApiResponse<any>>(`/learning/course/${courseId}/stats`)
}
