import request from '../utils/request'
import type { ApiResponse } from '../types'

// 🏛️ 领域模型定义 (Domain Models)
export interface Course {
  id: number
  name: string
  description: string
  teacherName?: string
  teacherId?: number
  studentCount?: number
  maxStudents?: number
  published?: boolean
  status?: 'published' | 'draft' | 'archived'
  homeworkCount?: number
  coverUrl?: string
  categoryId?: number
  createdAt?: string
  updatedAt?: string
}

export interface Lecture {
  id: number
  courseId: number
  name: string
  title: string
  description: string
  content?: string
  fileUrl: string
  fileType: 'pdf' | 'video' | 'doc'
  duration?: string
  sort?: number
  published?: boolean
  totalPages?: number
  createdAt?: string
  updatedAt?: string
}

export interface Annotation {
  id: number
  lectureId: number
  page: number
  type: string
  content: string
  x: number
  y: number
  tags?: string[]
  userId?: number
  createdAt?: string
  updatedAt?: string
}

export interface CourseStats {
  enrollmentCount: number
  completionRate: number
  averageGrade: number
  activeStudentCount: number
  homeworkCount: number
}

export interface GradeStats {
  average: number
  max: number
  min: number
  rank: number
  passRate: number
  totalCount: number
}

export interface Student {
  id: number
  name: string
  avatar?: string
  email?: string
  class?: string
  level?: number
  enrolledAt?: string
}

export interface Homework {
  id: number
  courseId: number
  title: string
  description: string
  content: string
  deadline: string
  fileUrl?: string
  attachmentUrls?: string // 老师的多个参考附件URL，用逗号分隔
  attachmentOriginalNames?: string // 老师的多个参考附件原始文件名，用逗号分隔
  imageUrls?: string // 老师的多个参考图片URL，用逗号分隔
  status?: 'pending' | 'submitted' | 'graded'
  isActive?: boolean  // 是否激活（老师可重新激活已截止作业）
  createdAt?: string
  updatedAt?: string
}

export interface Submission {
  id: number
  homeworkId: number
  studentId: number
  studentName?: string
  content: string
  fileUrl?: string
  score?: number
  comment?: string
  submittedAt: string
  gradedAt?: string
}

export interface Grade {
  id: number
  courseId: number
  studentId: number
  studentName?: string
  homeworkId: number
  homeworkTitle?: string
  score: number
  comment?: string
  gradedBy: number
  gradedByName?: string
  createdAt: string
  updatedAt?: string
}

export interface Announcement {
  id: number
  courseId: number
  courseName?: string
  title: string
  content: string
  publisherName: string
  publisherId: number
  isPinned: boolean
  createdAt?: string
  updatedAt?: string
}

export interface VideoNote {
  id: number
  lectureId: number
  lectureTitle?: string
  timestamp: number
  content: string
  userId: number
  createdAt: string
  updatedAt?: string
}

// 导入 ApiResponse 类型以避免重复定义
export type { ApiResponse } from '../types'

// 📡 接口定义 (API Functions)
export function getLectures(params?: { courseId?: number; q?: string; sort?: string; page?: number; limit?: number }) {
  return request.get<ApiResponse<Course[]>>('/lectures', { params })
}

export function getLectureById(id: number) {
  return request.get<ApiResponse<Lecture>>(`/lectures/${id}`)
}

export function getCourseLectures(courseId: number) {
  return request.get<ApiResponse<Lecture[]>>('/lectures', { params: { courseId } })
}

export function getPublishedCourses() {
  return request.get<ApiResponse<Course[]>>('/courses/published')
}

export function getCourseById(id: number) {
  return request.get<ApiResponse<Course>>(`/courses/${id}`)
}

export function enrollCourse(id: number) {
  return request.post<ApiResponse<void>>(`/courses/${id}/enroll`)
}

export function dropCourse(id: number) {
  return request.delete<ApiResponse<void>>(`/courses/${id}/enroll`)
}

export function getCourseStudents(id: number) {
  return request.get<ApiResponse<Student[]>>(`/courses/${id}/students`)
}

export function createCourse(data: Partial<Course>) {
  return request.post<ApiResponse<Course>>('/courses', data)
}

export function updateCourse(id: number, data: Partial<Course>) {
  return request.put<ApiResponse<Course>>(`/courses/${id}`, data)
}

export function deleteCourse(id: number) {
  return request.delete<ApiResponse<void>>(`/courses/${id}`)
}

export function getCourseHomework(courseId: number) {
  return request.get<ApiResponse<Homework[]>>(`/homework/course/${courseId}`)
}

export function submitHomework(homeworkId: number, data: { content?: string; fileUrl?: string }) {
  return request.post<ApiResponse<Submission>>(`/homework/${homeworkId}/submit`, data)
}

export function getHomeworkSubmissions(homeworkId: number) {
  return request.get<ApiResponse<Submission[]>>(`/homework/${homeworkId}/submissions`)
}

export function getCourseGrades(courseId: number) {
  return request.get<ApiResponse<Grade[]>>(`/grades/courses/${courseId}`)
}

export function gradeSubmission(submissionId: number, data: { score: number; comment?: string }) {
  return request.post<ApiResponse<Grade>>(`/grades/submissions/${submissionId}`, data)
}

export function getCourseAnnouncements(courseId: number) {
  return request.get<ApiResponse<Announcement[]>>(`/announcements/courses/${courseId}`)
}

export function createAnnouncement(data: Partial<Announcement>) {
  return request.post<ApiResponse<Announcement>>('/announcements', data)
}

export function createLecture(data: Partial<Lecture>) {
  return request.post<ApiResponse<Lecture>>('/lectures', data)
}

export function deleteLecture(id: number) {
  return request.delete<ApiResponse<void>>(`/lectures/${id}`)
}

export function updateLecture(id: number, data: Partial<Lecture>) {
  return request.put<ApiResponse<Lecture>>(`/lectures/${id}`, data)
}

export function getLectureAnnotations(lectureId: string | number) {
  return request.get<ApiResponse<Annotation[]>>(`/lectures/${lectureId}/annotations`)
}

export function saveAnnotation(lectureId: string | number, data: Partial<Annotation>) {
  return request.post<ApiResponse<Annotation>>(`/lectures/${lectureId}/annotations`, data)
}

export function deleteAnnotation(id: string | number) {
  return request.delete<ApiResponse<void>>(`/annotations/${id}`)
}

export function addComment(lectureId: string | number, data: { content: string; rating: number }) {
  return request.post<ApiResponse<{ id: number }>>(`/lectures/${lectureId}/comments`, data)
}

export function getLectureVideo(lectureId: string | number) {
  return request.get<ApiResponse<{ videoUrl: string }>>(`/lectures/${lectureId}/video`)
}

export function getLectureVideoNotes(lectureId: string | number) {
  return request.get<ApiResponse<VideoNote[]>>(`/lectures/${lectureId}/video-notes`)
}

export function saveVideoNote(lectureId: string | number, data: Partial<VideoNote>) {
  return request.post<ApiResponse<VideoNote>>(`/lectures/${lectureId}/video-notes`, data)
}

export function searchLecturesES(params: {
  q: string;
  search_in_content?: boolean;
  fuzzy?: boolean;
  page?: number;
  limit?: number;
  sort?: string;
}) {
  return request.get<ApiResponse<Course[]>>('/search/lectures', { params })
}

export function getStudentCourseLectures(courseId: number) {
  return request.get<ApiResponse<Lecture[]>>('/lectures', { params: { courseId } })
}

export function getStudentMyLectures() {
  return request.get<ApiResponse<Lecture[]>>('/student/lectures')
}

export function getStudentLectureProgress(lectureId: number) {
  return request.get<ApiResponse<{ progress: number }>>(`/student/lectures/${lectureId}/progress`)
}

export function markLectureRead(lectureId: number) {
  return request.post<ApiResponse<void>>(`/student/lectures/${lectureId}/read`)
}
