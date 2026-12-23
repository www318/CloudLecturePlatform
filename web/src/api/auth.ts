import request, { getToken, setToken, clearToken, setRole, getRole, setUser, getUser } from '../utils/request'
import type { ApiResponse } from './lecture'
import type { UserProfile } from './user'

export interface LoginResult {
  token: string;
  user: UserProfile;
}

interface LoginResponseData {
  token?: string
  user?: {
    id: number
    username: string
    name: string
    role: string
    avatar?: string
    level?: number
    createdAt?: string
  }
}

/**
 * 登录接口
 * @param data 登录信息
 */
export async function login(data: Record<string, string>) {
  try {
    const res = await request.post<LoginResponseData>('/auth/login', data)
    
    console.log('[Auth API] Raw response:', JSON.stringify(res).substring(0, 200))

    const responseData = res as unknown as LoginResponseData

    let token = responseData?.token
    let user = responseData?.user

    // 如果响应被包装成 {code: 200, data: {...}} 格式
    if (!token && (res as any)?.data?.token) {
      console.log('[Auth API] Token found in res.data')
      token = (res as any).data.token
      user = (res as any).data.user
    }

    // 登录成功后设置 token
    if (token) {
      console.log('[Auth API] Setting token, length:', token.length)
      setToken(token)
    } else {
      console.error('[Auth API] No token found in response!')
    }

    // 设置用户角色和信息
    if (user) {
      console.log('[Auth API] Setting user:', user.username, 'role:', user.role)
      setRole(user.role || '')
      setUser(user)
    }

    return { token, user }
  } catch (error: any) {
    console.error('Login API error:', error)
    throw error
  }
}

/**
 * 获取用户信息
 */
export function getInfo() {
  return request.get<UserProfile>('/auth/info')
}

/**
 * 注册接口
 * @param data 注册信息
 */
export function register(data: Record<string, string | number>) {
  return request.post<UserProfile>('/auth/register', data)
}

/**
 * 退出登录
 */
export async function logout() {
  await request.post<void>('/auth/logout')
  // 清除本地存储
  clearToken()
}

// 导出 token 相关函数
export { getToken, setToken, clearToken, getRole, setRole, getUser, setUser }
