import request from '../utils/request'

export interface Faq {
  id: number
  question: string
  answer: string
  category: string
  keywords: string
  viewCount: number
  usefulCount: number
  notUsefulCount: number
  status: string
}

export interface FaqSearchResult {
  success: boolean
  message: string
  question: string
  keywords: string[]
  bestMatch?: Faq
  matchScore?: number
  matchType?: string
  recommendations: Faq[]
  canAskHuman: boolean
}

/**
 * 智能问答 - 提问
 * @param question 问题
 * @param role 用户角色 (student/teacher)
 */
export function askQuestion(question: string, role?: string) {
  return request.post<FaqSearchResult>('/faq/ask', { question, role })
}

/**
 * 获取热门FAQ
 */
export function getHotFaqs(limit: number = 10) {
  return request.get<ApiResponse<Faq[]>>('/faq/hot', { params: { limit } })
}

/**
 * 获取所有FAQ
 */
export function getAllFaqs() {
  return request.get<ApiResponse<Faq[]>>('/faq')
}

/**
 * 按分类获取FAQ
 */
export function getFaqsByCategory(category: string) {
  return request.get<ApiResponse<Faq[]>>(`/faq/category/${category}`)
}

/**
 * 获取分类列表
 */
export function getFaqCategories() {
  return request.get<ApiResponse<Array<{ name: string; count: number }>>>('/faq/categories')
}

/**
 * 获取FAQ详情
 */
export function getFaqById(id: number) {
  return request.get<ApiResponse<Faq>>(`/faq/${id}`)
}

/**
 * 反馈FAQ是否有帮助
 */
export function feedbackFaq(id: number, isUseful: boolean) {
  return request.post<ApiResponse<void>>(`/faq/${id}/feedback`, { isUseful })
}

/**
 * 创建FAQ（教师/管理员）
 */
export function createFaq(data: Partial<Faq>) {
  return request.post<ApiResponse<Faq>>('/faq', data)
}

/**
 * 更新FAQ（教师/管理员）
 */
export function updateFaq(id: number, data: Partial<Faq>) {
  return request.put<ApiResponse<Faq>>(`/faq/${id}`, data)
}

/**
 * 删除FAQ（教师/管理员）
 */
export function deleteFaq(id: number) {
  return request.delete<ApiResponse<void>>(`/faq/${id}`)
}
