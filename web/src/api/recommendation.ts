import request from '../utils/request'

export interface CourseRecommendation {
  course: any
  score: number
  reason: string
}

export interface LectureRecommendation {
  lecture: any
  reason: string
}

export interface HomeworkRecommendation {
  homework: any
  status: string
  reason: string
}

export interface DailyRecommendation {
  pendingHomework: HomeworkRecommendation[]
  recommendedCourses: CourseRecommendation[]
  recommendedLectures: LectureRecommendation[]
  date: string
}

/**
 * 获取课程推荐
 */
export function recommendCourses(limit: number = 5) {
  return request.get<ApiResponse<CourseRecommendation[]>>('/recommend/courses', {
    params: { limit }
  })
}

/**
 * 获取讲义推荐
 */
export function recommendLectures(limit: number = 5) {
  return request.get<ApiResponse<LectureRecommendation[]>>('/recommend/lectures', {
    params: { limit }
  })
}

/**
 * 获取待完成作业
 */
export function recommendHomework() {
  return request.get<ApiResponse<HomeworkRecommendation[]>>('/recommend/homework')
}

/**
 * 获取每日推荐
 */
export function getDailyRecommendation() {
  return request.get<ApiResponse<DailyRecommendation>>('/recommend/daily')
}
