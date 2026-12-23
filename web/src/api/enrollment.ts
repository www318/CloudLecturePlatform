import request from '../utils/request'

/**
 * 学生选课
 * @param courseId 课程ID
 */
export function enrollCourse(courseId: number) {
  return request({
    url: `/courses/${courseId}/enroll`,
    method: 'post'
  })
}

/**
 * 学生退课
 * @param courseId 课程ID
 */
export function dropCourse(courseId: number) {
  return request({
    url: `/courses/${courseId}/enroll`,
    method: 'delete'
  })
}

/**
 * 获取公开课程列表（用于选课）
 */
export function getPublishedCourses() {
  return request({
    url: '/courses/published',
    method: 'get'
  })
}
