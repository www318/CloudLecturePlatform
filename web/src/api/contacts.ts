import request from '../utils/request'
import { logApiStart, logApiSuccess, logApiError } from '@/utils/api-helper'

export interface Contact {
  id: number | string
  name: string
  role: string
  avatar?: string
  group?: string
  department?: string
  userId?: number
  isFriend?: boolean
  isMyStudent?: boolean
  canMessage?: boolean
  tags?: string[]
}

export async function getContacts(params?: { type?: string; q?: string }): Promise<Contact[]> {
  try {
    logApiStart('getContacts', params)
    const response = await request({
      url: '/contacts',
      method: 'get',
      params
    })
    logApiSuccess('getContacts', response)
    return response as Contact[]
  } catch (error) {
    logApiError('getContacts', error, '获取联系人')
    return []
  }
}

export async function getAllContacts(): Promise<Contact[]> {
  try {
    logApiStart('getAllContacts')
    const response = await request({
      url: '/contacts/all',
      method: 'get'
    })
    logApiSuccess('getAllContacts', response)
    return response as Contact[]
  } catch (error) {
    logApiError('getAllContacts', error, '获取所有联系人')
    return []
  }
}

export async function getStudents(): Promise<Contact[]> {
  try {
    logApiStart('getStudents')
    const response = await request({
      url: '/contacts/students',
      method: 'get'
    })
    logApiSuccess('getStudents', response)
    return response as Contact[]
  } catch (error) {
    logApiError('getStudents', error, '获取学生列表')
    return []
  }
}

export async function getTeachers(): Promise<Contact[]> {
  try {
    logApiStart('getTeachers')
    const response = await request({
      url: '/contacts/teachers',
      method: 'get'
    })
    logApiSuccess('getTeachers', response)
    return response as Contact[]
  } catch (error) {
    logApiError('getTeachers', error, '获取教师列表')
    return []
  }
}

export async function searchUsers(keyword: string): Promise<Contact[]> {
  try {
    logApiStart('searchUsers', { keyword })
    const response = await request({
      url: '/contacts/search',
      method: 'get',
      params: { q: keyword }
    })
    logApiSuccess('searchUsers', response)
    return response as Contact[]
  } catch (error) {
    logApiError('searchUsers', error, '搜索用户')
    return []
  }
}

export async function addFriend(userId: number | string, data: { message?: string } = {}): Promise<any> {
  try {
    logApiStart('addFriend', { userId, ...data })
    const response = await request({
      url: `/friendships`,
      method: 'post',
      data: { friendId: userId }
    })
    logApiSuccess('addFriend', response)
    return response
  } catch (error) {
    logApiError('addFriend', error, '添加好友')
    throw error
  }
}

export async function getFriends(): Promise<any> {
  try {
    logApiStart('getFriends')
    const response = await request({
      url: '/friendships',
      method: 'get'
    })
    logApiSuccess('getFriends', response)
    return response
  } catch (error) {
    logApiError('getFriends', error, '获取好友列表')
    return { list: [], total: 0 }
  }
}

export async function handleFriendRequest(requestId: number | string, status: 'accepted' | 'rejected'): Promise<any> {
  try {
    logApiStart('handleFriendRequest', { requestId, status })
    const response = await request({
      url: `/friendships/${requestId}/${status === 'accepted' ? 'accept' : 'reject'}`,
      method: 'put'
    })
    logApiSuccess('handleFriendRequest', response)
    return response
  } catch (error) {
    logApiError('handleFriendRequest', error, '处理好友申请')
    throw error
  }
}

export async function getReceivedRequests(): Promise<any> {
  try {
    logApiStart('getReceivedRequests')
    const response = await request({
      url: '/friendships/pending',
      method: 'get'
    })
    logApiSuccess('getReceivedRequests', response)
    return response
  } catch (error) {
    logApiError('getReceivedRequests', error, '获取收到的好友申请')
    return { list: [], total: 0 }
  }
}
