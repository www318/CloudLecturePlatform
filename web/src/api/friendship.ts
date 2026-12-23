import request from '@/utils/request'
import type { ApiResponse } from '../types'
import { handleListResponse, handleSingleResponse, logApiStart, logApiSuccess, logApiError } from '@/utils/api-helper'

export interface Friendship {
  id: number
  userId: number
  friendId: number
  status: 'pending' | 'accepted' | 'rejected'
  createdAt?: string
}

export interface FriendRequestParams {
  friendId: number
  senderName?: string
  remark?: string
}

export async function sendFriendRequest(data: FriendRequestParams): Promise<{ id: number; message: string }> {
  try {
    logApiStart('sendFriendRequest', data)
    const response = await request.post<ApiResponse<{ id: number; message: string }>>('/friendships', data)
    const result = handleSingleResponse<{ id: number; message: string }>(response)
    logApiSuccess('sendFriendRequest', result)
    return result as { id: number; message: string }
  } catch (error) {
    logApiError('sendFriendRequest', error, '发送好友申请')
    throw error
  }
}

export async function acceptFriendRequest(requestId: number): Promise<{ message: string }> {
  try {
    logApiStart('acceptFriendRequest', { requestId })
    const response = await request.put<ApiResponse<{ message: string }>>(`/friendships/${requestId}/accept`)
    const result = handleSingleResponse<{ message: string }>(response)
    logApiSuccess('acceptFriendRequest', result)
    return result as { message: string }
  } catch (error) {
    logApiError('acceptFriendRequest', error, '接受好友申请')
    throw error
  }
}

export async function rejectFriendRequest(requestId: number): Promise<{ message: string }> {
  try {
    logApiStart('rejectFriendRequest', { requestId })
    const response = await request.put<ApiResponse<{ message: string }>>(`/friendships/${requestId}/reject`)
    const result = handleSingleResponse<{ message: string }>(response)
    logApiSuccess('rejectFriendRequest', result)
    return result as { message: string }
  } catch (error) {
    logApiError('rejectFriendRequest', error, '拒绝好友申请')
    throw error
  }
}

export async function getPendingRequests(): Promise<{ list: Friendship[]; total: number }> {
  try {
    logApiStart('getPendingRequests')
    console.log('[FriendshipAPI] Calling /friendships/pending')
    const response = await request.get<ApiResponse<{ list: Friendship[]; total: number }>>('/friendships/pending')
    console.log('[FriendshipAPI] Raw response:', response)
    const result = handleListResponse<Friendship>(response)
    console.log('[FriendshipAPI] Parsed result:', result)
    logApiSuccess('getPendingRequests', result)
    return result
  } catch (error) {
    console.error('[FriendshipAPI] Error fetching pending requests:', error)
    logApiError('getPendingRequests', error, '获取待处理申请')
    return { list: [], total: 0 }
  }
}

export async function getSentRequests(): Promise<{ list: Friendship[]; total: number }> {
  try {
    logApiStart('getSentRequests')
    console.log('[FriendshipAPI] Calling /friendships/sent')
    const response = await request.get<ApiResponse<{ list: Friendship[]; total: number }>>('/friendships/sent')
    console.log('[FriendshipAPI] Raw sent response type:', typeof response)
    console.log('[FriendshipAPI] Raw sent response keys:', Object.keys(response || {}))
    console.log('[FriendshipAPI] Raw sent response:', JSON.stringify(response).substring(0, 500))
    const result = handleListResponse<Friendship>(response)
    console.log('[FriendshipAPI] Parsed sent result:', result)
    logApiSuccess('getSentRequests', result)
    return result
  } catch (error) {
    console.error('[FriendshipAPI] Error fetching sent requests:', error)
    logApiError('getSentRequests', error, '获取已发送申请')
    return { list: [], total: 0 }
  }
}

export async function getFriends(): Promise<{ list: number[]; total: number }> {
  try {
    logApiStart('getFriends')
    const response = await request.get<ApiResponse<{ list: number[]; total: number }>>('/friendships')
    const result = handleListResponse<number>(response)
    logApiSuccess('getFriends', result)
    return result
  } catch (error) {
    logApiError('getFriends', error, '获取好友列表')
    return { list: [], total: 0 }
  }
}

export async function getAllContacts(): Promise<{ 
  list: Array<{
    id: string
    name: string
    role: string
    group: string
    avatar?: string
    userId: number
  }>
  total: number
}> {
  try {
    logApiStart('getAllContacts')
    const response = await request.get<ApiResponse<{
      list: Array<{
        id: string
        name: string
        role: string
        group: string
        avatar?: string
        userId: number
      }>
      total: number
    }>>('/contacts/all')
    const result = handleListResponse(response)
    logApiSuccess('getAllContacts', result)
    return result
  } catch (error) {
    logApiError('getAllContacts', error, '获取所有联系人')
    return { list: [], total: 0 }
  }
}

export async function deleteFriendship(friendId: number): Promise<{ message: string }> {
  try {
    logApiStart('deleteFriendship', { friendId })
    const response = await request.delete<ApiResponse<{ message: string }>>(`/friendships/${friendId}`)
    const result = handleSingleResponse<{ message: string }>(response)
    logApiSuccess('deleteFriendship', result)
    return result as { message: string }
  } catch (error) {
    logApiError('deleteFriendship', error, '删除好友')
    throw error
  }
}
