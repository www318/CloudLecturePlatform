/**
 * 通用类型定义
 */

/**
 * API 响应格式
 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  list?: T // 兼容列表数据
  total?: number
}

/**
 * 分页参数
 */
export interface PaginationParams {
  page?: number
  limit?: number
  sort?: string
}

/**
 * 通用实体接口
 */
export interface BaseEntity {
  id: number
  createdAt?: string
  updatedAt?: string
}

/**
 * 用户信息
 */
export interface UserProfile {
  id: number
  username: string
  name: string
  role: 'admin' | 'teacher' | 'student'
  avatar?: string
  email?: string
  level?: number
  createdAt?: string
}

/**
 * 登录请求
 */
export interface LoginRequest {
  username: string
  password: string
  role: 'admin' | 'teacher' | 'student'
}

/**
 * 登录响应
 */
export interface LoginResponse {
  token: string
  type: string
  user: UserProfile
}

/**
 * 注册请求
 */
export interface RegisterRequest {
  username: string
  password: string
  name: string
  role: 'admin' | 'teacher' | 'student'
}

/**
 * API 错误响应
 */
export interface ApiError {
  code: number
  error: string
  data: null
}

/**
 * 统计数据
 */
export interface Statistics {
  count: number
  growth?: number
  percentage?: number
}

/**
 * 列表响应
 */
export interface ListResponse<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}

/**
 * 操作结果
 */
export interface OperationResult {
  success: boolean
  message?: string
  data?: any
}

/**
 * 分类
 */
export interface Category {
  id: number
  parentId?: number
  label: string
  sort?: number
  createdAt?: string
  updatedAt?: string
  children?: Category[]
}
