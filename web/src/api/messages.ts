import request from '@/utils/request'
import type { ApiResponse } from './lecture'
import { handleListResponse, handleSingleResponse, logApiStart, logApiSuccess, logApiError } from '@/utils/api-helper'

export interface Message {
  id: number | string
  title: string
  content: string
  type: 'system' | 'homework' | 'grade' | 'reply' | 'message' | 'friend' | 'friend_accepted' | 'friend_rejected' | 'lecture_approved' | 'lecture_rejected'
  isRead: boolean
  isAccepted?: boolean
  createdAt: string
  summary?: string
  link?: string
  data?: Record<string, any>
  avatar?: string
}

export interface MessageQuery {
  type?: string
  q?: string
  isRead?: boolean
  page?: number
  limit?: number
}

export interface UnreadCount {
  count: number
}

export async function getMessages(params?: MessageQuery): Promise<{ list: Message[]; total: number }> {
  try {
    logApiStart('getMessages', params)
    const response = await request.get<ApiResponse<{ list: Message[]; total: number }>>('/messages', { params })
    const result = handleListResponse<Message>(response)
    logApiSuccess('getMessages', { count: result.list.length, total: result.total })
    return result
  } catch (error) {
    logApiError('getMessages', error, '获取消息列表')
    return { list: [], total: 0 }
  }
}

export async function getUnreadCount(): Promise<UnreadCount> {
  try {
    logApiStart('getUnreadCount')
    const response = await request.get<ApiResponse<UnreadCount>>('/messages/unread-count')
    const result = handleSingleResponse<UnreadCount>(response, { count: 0 })
    logApiSuccess('getUnreadCount', result)
    return result as UnreadCount
  } catch (error) {
    logApiError('getUnreadCount', error, '获取未读消息数')
    return { count: 0 }
  }
}

export async function markAsRead(id: number | string): Promise<void> {
  try {
    const numId = Number(id)
    logApiStart('markAsRead', { id: numId })
    await request.put<ApiResponse<void>>(`/messages/${numId}/read`)
    logApiSuccess('markAsRead')
  } catch (error) {
    logApiError('markAsRead', error, '标记消息已读')
    throw error
  }
}

export async function deleteMessage(id: number | string): Promise<void> {
  try {
    const numId = Number(id)
    logApiStart('deleteMessage', { id: numId })
    await request.delete<ApiResponse<void>>(`/messages/${numId}`)
    logApiSuccess('deleteMessage')
  } catch (error) {
    logApiError('deleteMessage', error, '删除消息')
    throw error
  }
}

export async function createMessage(data: Partial<Message>): Promise<Message> {
  try {
    logApiStart('createMessage', data)
    const response = await request.post<ApiResponse<Message>>('/messages', data)
    const result = handleSingleResponse<Message>(response)
    logApiSuccess('createMessage', result)
    return result as Message
  } catch (error) {
    logApiError('createMessage', error, '创建消息')
    throw error
  }
}

export async function markAllAsRead(): Promise<void> {
  try {
    logApiStart('markAllAsRead')
    await request.post<ApiResponse<void>>('/messages/read-all')
    logApiSuccess('markAllAsRead')
  } catch (error) {
    logApiError('markAllAsRead', error, '全部标记已读')
    throw error
  }
}

export async function acceptMessage(id: number | string): Promise<void> {
  try {
    const numId = Number(id)
    logApiStart('acceptMessage', { id: numId })
    await request.put<ApiResponse<void>>(`/messages/${numId}/accept`)
    logApiSuccess('acceptMessage')
  } catch (error) {
    logApiError('acceptMessage', error, '接受消息')
    throw error
  }
}
