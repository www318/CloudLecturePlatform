import { ElMessage } from 'element-plus'

export interface ListResponse<T> {
  list: T[]
  total: number
}

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  list?: T
  total?: number
}

export function handleListResponse<T>(response: any, defaultValue: T[] = []): ListResponse<T> {
  console.log('[handleListResponse] Input response:', response)
  
  if (!response) {
    console.log('[handleListResponse] Response is null/undefined, returning default')
    return { list: defaultValue, total: 0 }
  }

  if (Array.isArray(response)) {
    console.log('[handleListResponse] Response is array, length:', response.length)
    return { list: response as T[], total: response.length }
  }

  if (response.list !== undefined) {
    const list = Array.isArray(response.list) ? response.list : defaultValue
    const total = response.total ?? (Array.isArray(response.list) ? response.list.length : 0)
    console.log('[handleListResponse] Found response.list, count:', list.length, 'total:', total)
    return { list, total }
  }

  if (response.data !== undefined) {
    console.log('[handleListResponse] Found response.data:', response.data)
    if (Array.isArray(response.data)) {
      console.log('[handleListResponse] response.data is array, length:', response.data.length)
      return { list: response.data as T[], total: response.data.length }
    }
    if (response.data.list !== undefined) {
      const list = Array.isArray(response.data.list) ? response.data.list : defaultValue
      const total = response.data.total ?? (Array.isArray(response.data.list) ? response.data.list.length : 0)
      console.log('[handleListResponse] Found response.data.list, count:', list.length, 'total:', total)
      return { list, total }
    }
  }

  console.log('[handleListResponse] No matching format found, returning default')
  return { list: defaultValue, total: 0 }
}

export function handleSingleResponse<T>(response: any, defaultValue: T | null = null): T | null {
  if (!response) {
    return defaultValue
  }

  if (response.data !== undefined) {
    return response.data as T
  }

  return response as T
}

export function logApiError(apiName: string, error: any, context?: string) {
  const errorInfo = {
    api: apiName,
    context: context || 'unknown',
    message: error?.message || 'Unknown error',
    status: error?.response?.status,
    data: error?.response?.data
  }
  console.error(`[API Error] ${apiName}:`, errorInfo)
  
  if (error?.response?.status === 401) {
    ElMessage.error('登录已过期，请重新登录')
  } else if (error?.response?.status === 403) {
    ElMessage.error('权限不足')
  } else if (error?.response?.status === 404) {
    ElMessage.error('请求的资源不存在')
  } else if (error?.response?.status === 500) {
    const errorMsg = error?.response?.data?.message || error?.response?.data?.error || '服务器错误'
    console.error('[API Error 500 Details]', error?.response?.data)
    ElMessage.error(errorMsg)
  }
}

export function logApiSuccess(apiName: string, data?: any) {
  console.log(`[API Success] ${apiName}:`, data)
}

export function logApiStart(apiName: string, params?: any) {
  console.log(`[API Start] ${apiName}:`, params)
}
