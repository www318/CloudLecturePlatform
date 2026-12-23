import axios from 'axios'
import type { AxiosInstance, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import Cookies from 'js-cookie'

// Token 存储键名
const TOKEN_KEY = 'auth_token'
const ROLE_KEY = 'auth_role'
const USER_KEY = 'auth_user'

/**
 * 获取 token - 优先从 localStorage 获取，fallback 到 cookie
 */
export function getToken(): string | undefined {
  // 开发环境优先使用 localStorage
  if (import.meta.env.DEV) {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      return token
    }
  }
  return Cookies.get(TOKEN_KEY)
}

/**
 * 设置 token - 同时设置到 localStorage 和 cookie
 */
export function setToken(token: string): void {
  try {
    localStorage.setItem(TOKEN_KEY, token)
    console.log('[Token] setToken to localStorage, length:', token.length)
  } catch (e) {
    console.error('[Token] localStorage failed:', e)
  }
  try {
    Cookies.set(TOKEN_KEY, token, { expires: 7, sameSite: 'lax' })
  } catch (e) {
    console.error('[Token] Cookies.set failed:', e)
  }
}

/**
 * 清除 token
 */
export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
  Cookies.remove(TOKEN_KEY)
  Cookies.remove(ROLE_KEY)
  Cookies.remove(USER_KEY)
}

/**
 * 获取当前有效的 token，如果不存在则返回空字符串
 */
export function getCurrentToken(): string {
  const token = getToken()
  return token || ''
}

/**
 * 获取用户角色 - 优先从 localStorage 获取
 */
export function getRole(): string | undefined {
  if (import.meta.env.DEV) {
    const role = localStorage.getItem(ROLE_KEY)
    if (role) return role
  }
  return Cookies.get(ROLE_KEY)
}

/**
 * 设置用户角色
 */
export function setRole(role: string): void {
  if (import.meta.env.DEV) {
    localStorage.setItem(ROLE_KEY, role)
  }
  Cookies.set(ROLE_KEY, role, { expires: 7, sameSite: 'lax' })
}

/**
 * 获取用户信息 - 优先从 localStorage 获取
 */
export function getUser(): any {
  if (import.meta.env.DEV) {
    const userStr = localStorage.getItem(USER_KEY)
    if (userStr) return JSON.parse(userStr)
  }
  const userStr = Cookies.get(USER_KEY)
  return userStr ? JSON.parse(userStr) : null
}

/**
 * 设置用户信息
 */
export function setUser(user: any): void {
  const userStr = JSON.stringify(user)
  if (import.meta.env.DEV) {
    localStorage.setItem(USER_KEY, userStr)
  }
  Cookies.set(USER_KEY, userStr, { expires: 7, sameSite: 'lax' })
}

/**
 * 获取用户ID
 */
export function getUserId(): number | undefined {
  const user = getUser()
  return user?.id
}

// 创建 axios 实例
const service: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api', // 后端 API 地址
  timeout: 5000,
  headers: {
    'Content-Type': 'application/json'
  },
  withCredentials: true,
  paramsSerializer: (params) => {
    const searchParams = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null) {
        searchParams.append(key, String(value))
      }
    })
    return searchParams.toString()
  }
})

// 请求拦截器
service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    // 优先从 cookie 获取 token
    const token = getToken()
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`
      console.log('[Request] Token added to request, URL:', config.url, 'Token length:', token.length)
    } else {
      console.log('[Request] No token found for URL:', config.url)
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response: AxiosResponse) => {
    const res = response.data

    // 登录接口返回格式: { token, type, user }
    if (res.token && res.user) {
      return res
    }

    // 统一响应格式: { code: 200, message: "success", data: ... }
    if (res.code !== undefined) {
      if (res.code !== 200) {
        ElMessage.error(res.message || '系统异常')
        return Promise.reject(new Error(res.message || 'Error'))
      }
      // 处理双层包装：{code:200, data:{code:200, data:[...]}}
      let data = res.data
      if (data && typeof data === 'object' && data.code !== undefined) {
        // 如果 data 本身也是 Result 格式，继续解包
        if (data.code === 200) {
          return data.data
        }
      }
      return data
    }

    // 后端旧格式兼容: { data: [...], message: "获取成功" }
    if (res.data !== undefined && res.message !== undefined) {
      return res.data
    }

    // 其他情况直接返回
    return res
  },
  (error) => {
    // 处理 HTTP 错误状态码
    if (error.response) {
      const { status, data } = error.response
      switch (status) {
        case 401:
          ElMessage.error(data?.error || '未授权，请重新登录')
          clearToken()
          window.location.href = '/'
          break
        case 403:
          ElMessage.error(data?.error || '权限不足')
          break
        case 404:
          ElMessage.error('请求的资源不存在')
          break
        case 500:
          ElMessage.error('服务器错误')
          break
        default:
          ElMessage.error(data?.error || error.message || '网络请求失败')
      }
    } else {
      ElMessage.error(error.message || '网络请求失败')
    }
    return Promise.reject(error)
  }
)

export default service
