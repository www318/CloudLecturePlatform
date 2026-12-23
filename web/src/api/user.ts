import request from '../utils/request'
import type { ApiResponse, Course, Grade, Homework } from './lecture'

// 👤 领域模型定义 (User Domain Models)
export interface UserProfile {
  id: number;
  username: string;
  name: string;
  avatar: string;
  role: 'student' | 'teacher' | 'admin';
  email?: string;
  phone?: string;
  bio?: string;
  studentId?: string;
  teacherId?: string;
}

export interface HomeOverview {
  courseCount: number;
  learningTime: number;
  homeworkPending: number;
  unreadMessages: number;
  trends: number[];
}

export interface StudentLearningStats {
  date: string;
  count: number;
  duration: number;
}

export interface RankItem {
  id: number;
  name: string;
  avatar: string;
  value: number;
  rank: number;
}

export interface Medal {
  id: number
  name: string
  icon: string
  description: string
  earned: boolean
  achievedAt?: string
}

export interface LoginDevice {
  id: number;
  deviceName: string;
  location: string;
  lastLogin: string;
  isCurrent: boolean;
}

export interface CourseStats {
  enrollmentCount: number;
  completionRate: number;
  averageGrade: number;
  activeStudentCount: number;
}

export interface GradeStats {
  average: number;
  max: number;
  min: number;
  rank: number;
}

export interface StudentProgress {
  totalCourses: number;
  completedCourses: number;
  overallProgress: number;
}

export interface TodayTask {
  id: number;
  title: string;
  type: 'homework' | 'lecture' | 'exam';
  dueTime: string;
  isCompleted: boolean;
}

export interface FavoriteFolder {
  name: string;
  lectures: FavoriteLecture[];
  count: number;
}

export interface FavoriteLecture {
  id: number;
  lectureId: number;
  title: string;
  type: string;
  coverImage?: string;
  createdAt: string;
}

export interface HistoryItem {
  id: number;
  lectureId: number;
  title: string;
  type: string;
  coverImage?: string;
  viewedAt: string;
  watchDuration?: number;
}

// 📡 接口定义 (API Functions)
export function getUserProfile() {
  return request.get<ApiResponse<UserProfile>>('/user/profile')
}

export function updateUserProfile(data: Partial<UserProfile>) {
  return request.put<ApiResponse<UserProfile>>('/user/profile', data)
}

export function getHomeOverview() {
  return request.get<ApiResponse<HomeOverview>>('/stats/overview')
}

export function getStudentStats() {
  return request.get<ApiResponse<StudentLearningStats[]>>('/stats/students/learning')
}

export function getPopularCourses() {
  return request.get<ApiResponse<Course[]>>('/stats/courses/popular')
}

export function getCourseStats(courseId: number) {
  return request.get<ApiResponse<CourseStats>>(`/courses/${courseId}/stats`)
}

export function getMyCourses() {
  return request.get<ApiResponse<Course[]>>('/student/courses')
}

export function getMyGrades() {
  return request.get<ApiResponse<Grade[]>>('/grades/my')
}

export function getMyGradeStats() {
  return request.get<ApiResponse<GradeStats>>('/grades/my/stats')
}

export function getStudentProgress() {
  return request.get<ApiResponse<StudentProgress>>('/student/progress')
}

export function getMyHomework() {
  return request.get<ApiResponse<Homework[]>>('/student/homework')
}

export function getLoginDevices() {
  return request.get<ApiResponse<LoginDevice[]>>('/user/devices')
}

export function getStorageInfo() {
  return request.get<ApiResponse<{ used: number; total: number }>>('/user/storage')
}

export function getMedals() {
  return request.get<ApiResponse<Medal[]>>('/user/medals')
}

export function getAnnoRank() {
  return request.get<ApiResponse<RankItem[]>>('/rank/anno')
}

export function getStudyRank() {
  return request.get<ApiResponse<RankItem[]>>('/rank/study')
}

export function getLectureRank() {
  return request.get<ApiResponse<RankItem[]>>('/rank/lectures')
}

export function getHomeTodayTask() {
  return request.get<ApiResponse<TodayTask[]>>('/user/home/today-task')
}

// ========== 收藏夹 API ==========
export function getFavorites() {
  return request.get<ApiResponse<FavoriteFolder[]>>('/user/favorites')
}

export function addFavorite(data: { lectureId: number; folderName?: string }) {
  return request.post<ApiResponse<{ id: number }>>('/user/favorites', data)
}

export function removeFavorite(id: number) {
  return request.delete<ApiResponse<void>>(`/user/favorites/${id}`)
}

// ========== 浏览历史 API ==========
export function getHistory(params?: { limit?: number }) {
  return request.get<ApiResponse<HistoryItem[]>>('/user/history', { params })
}

export function addHistory(data: { lectureId: number; watchDuration?: number }) {
  return request.post<ApiResponse<{ id: number }>>('/user/history', data)
}

export function deleteHistory(id: number) {
  return request.delete<ApiResponse<void>>(`/user/history/${id}`)
}

export function clearHistory() {
  return request.delete<ApiResponse<void>>('/user/history')
}

// ========== 修改密码 API ==========
export interface ChangePasswordData {
  currentPassword: string
  newPassword: string
}

export function changePassword(data: ChangePasswordData) {
  return request.put<ApiResponse<void>>('/user/password', data)
}
