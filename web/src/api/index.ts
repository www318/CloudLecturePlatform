/**
 * 新增 API 导出 - 对接后端新功能
 */

// 课程管理
export {
  getCourseById,
  getPublishedCourses,
  createCourse,
  updateCourse,
  deleteCourse,
  enrollCourse,
  dropCourse,
  getCourseStudents,
  getCourseStats
} from './course'

// 作业管理
export {
  getCourseHomework,
  submitHomework,
  getHomeworkSubmissions
} from './homework'

// 成绩管理
export {
  getMyGrades,
  getMyGradeStats,
  getCourseGrades,
  gradeSubmission
} from './grade'

// 文件管理
export * from './file'

// 公告管理
export {
  createAnnouncement,
  getCourseAnnouncements
} from './announcement'

// 用户相关
export type { CourseStats, GradeStats } from './user'

// 讲义/课程相关
export * from './lecture'
