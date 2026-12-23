import request from '@/utils/request'

// 获取班级列表
export function getClasses() {
  return request({
    url: '/admin/classes',
    method: 'get'
  })
}

// 创建班级
export function createClass(data: {
  name: string
  description?: string
  status?: string
}) {
  return request({
    url: '/admin/classes',
    method: 'post',
    data
  })
}

// 更新班级
export function updateClass(classId: number, data: {
  name?: string
  description?: string
  status?: string
}) {
  return request({
    url: `/admin/classes/${classId}`,
    method: 'put',
    data
  })
}

// 删除班级
export function deleteClass(classId: number) {
  return request({
    url: `/admin/classes/${classId}`,
    method: 'delete'
  })
}

// 获取班级学生列表
export function getClassStudents(classId: number) {
  return request({
    url: `/admin/classes/${classId}/students`,
    method: 'get'
  })
}

// 添加学生到班级
export function addStudentToClass(classId: number, studentId: number) {
  return request({
    url: `/admin/classes/${classId}/students/${studentId}`,
    method: 'post'
  })
}

// 从班级移除学生
export function removeStudentFromClass(classId: number, studentId: number) {
  return request({
    url: `/admin/classes/${classId}/students/${studentId}`,
    method: 'delete'
  })
}

// 导入学生到班级
export function importStudentsToClass(classId: number, usernames: string[]) {
  return request({
    url: `/admin/classes/${classId}/students/import`,
    method: 'post',
    data: { usernames }
  })
}

// 批量添加学生到班级（通过studentId）
export function addStudentsBatch(classId: number, students: { studentId: number }[]) {
  return request({
    url: `/admin/classes/${classId}/students/batch`,
    method: 'post',
    data: { students }
  })
}

// 批量添加班级讲义
export function addClassLectures(classId: number, lectures: any[]) {
  return request({
    url: `/admin/classes/${classId}/lectures`,
    method: 'post',
    data: { lectures }
  })
}

// 删除班级讲义
export function deleteClassLecture(classId: number, lectureId: string) {
  return request({
    url: `/admin/classes/${classId}/lectures/${lectureId}`,
    method: 'delete'
  })
}

// 批量添加班级视频
export function addClassVideos(classId: number, videos: any[]) {
  return request({
    url: `/admin/classes/${classId}/videos`,
    method: 'post',
    data: { videos }
  })
}

// 删除班级视频
export function deleteClassVideo(classId: number, videoId: string) {
  return request({
    url: `/admin/classes/${classId}/videos/${videoId}`,
    method: 'delete'
  })
}

// 获取班级资料（讲义+视频）
export function getClassMaterials(classId: number) {
  return request({
    url: `/admin/classes/${classId}/materials`,
    method: 'get'
  })
}

// 绑定课程到班级
export function assignCourseToClass(classId: number, courseId: number) {
  return request({
    url: `/admin/classes/${classId}/course`,
    method: 'post',
    data: { courseId }
  })
}

// 解除班级课程绑定
export function removeCourseFromClass(classId: number) {
  return request({
    url: `/admin/classes/${classId}/course`,
    method: 'delete'
  })
}

// 获取班级绑定的课程
export function getClassCourse(classId: number) {
  return request({
    url: `/admin/classes/${classId}/course`,
    method: 'get'
  })
}
