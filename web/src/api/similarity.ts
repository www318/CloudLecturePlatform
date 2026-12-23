import request from '../utils/request'

export interface SimilarityResult {
  submission1: any
  submission2: any
  similarityScore: number
  status: string
}

export interface SubmissionSimilarity {
  submissionId: number
  maxSimilarity: number
  isSuspicious: boolean
}

/**
 * 检测作业相似度
 */
export function detectPlagiarism(homeworkId: number, threshold: number = 50) {
  return request.get<ApiResponse<SimilarityResult[]>>(`/similarity/homework/${homeworkId}`, {
    params: { threshold }
  })
}

/**
 * 检测单个提交相似度
 */
export function checkSubmissionSimilarity(submissionId: number) {
  return request.get<ApiResponse<SubmissionSimilarity>>(`/similarity/submission/${submissionId}`)
}
