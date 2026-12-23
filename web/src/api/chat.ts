import request from '@/utils/request'
import type { ApiResponse } from '../types'
import { handleListResponse, handleSingleResponse, logApiStart, logApiSuccess, logApiError } from '@/utils/api-helper'

export interface ChatMessage {
  id: number
  senderId: number
  receiverId: number
  content: string
  messageType?: string
  isRead: boolean
  createdAt: string
  conversationId?: string
  partnerName?: string
}

export interface SendMessageParams {
  receiverId: number
  receiverUsername: string
  content: string
}

export interface ChatConversation {
  id: number
  senderId: number
  receiverId: number
  content: string
  messageType?: string
  isRead: boolean
  createdAt: string
  conversationId?: string
  partnerId?: number
  partnerName?: string
  partnerAvatar?: string
  unreadCount?: number
}

export async function sendMessage(data: SendMessageParams): Promise<ChatMessage> {
  try {
    logApiStart('sendMessage', data)
    const response = await request.post<ApiResponse<ChatMessage>>('/chat/messages', data)
    const result = handleSingleResponse<ChatMessage>(response)
    logApiSuccess('sendMessage', result)
    return result as ChatMessage
  } catch (error) {
    logApiError('sendMessage', error, '发送消息')
    throw error
  }
}

export async function getChatMessages(partnerId: number): Promise<{ list: ChatMessage[]; total: number }> {
  try {
    logApiStart('getChatMessages', { partnerId })
    const response = await request.get<ApiResponse<{ list: ChatMessage[]; total: number }>>('/chat/messages', { 
      params: { partnerId } 
    })
    const result = handleListResponse<ChatMessage>(response)
    logApiSuccess('getChatMessages', result)
    return result
  } catch (error) {
    logApiError('getChatMessages', error, '获取聊天记录')
    return { list: [], total: 0 }
  }
}

export async function getConversations(): Promise<{ list: ChatConversation[]; total: number }> {
  try {
    logApiStart('getConversations')
    const response = await request.get<ApiResponse<{ list: ChatConversation[]; total: number }>>('/chat/conversations')
    const result = handleListResponse<ChatConversation>(response)
    logApiSuccess('getConversations', result)
    return result
  } catch (error) {
    logApiError('getConversations', error, '获取会话列表')
    return { list: [], total: 0 }
  }
}

export async function getUnreadCount(): Promise<{ count: number }> {
  try {
    logApiStart('getUnreadCount')
    const response = await request.get<ApiResponse<{ count: number }>>('/chat/unread-count')
    const result = handleSingleResponse<{ count: number }>(response, { count: 0 })
    logApiSuccess('getUnreadCount', result)
    return result as { count: number }
  } catch (error) {
    logApiError('getUnreadCount', error, '获取未读消息数')
    return { count: 0 }
  }
}

export async function markAsRead(messageId: number): Promise<void> {
  try {
    logApiStart('markAsRead', { messageId })
    await request.put<ApiResponse<void>>(`/chat/messages/${messageId}/read`)
    logApiSuccess('markAsRead')
  } catch (error) {
    logApiError('markAsRead', error, '标记消息已读')
    throw error
  }
}

export async function markConversationAsRead(partnerId: number): Promise<void> {
  try {
    logApiStart('markConversationAsRead', { partnerId })
    await request.post<ApiResponse<void>>(`/chat/conversations/${partnerId}/read`)
    logApiSuccess('markConversationAsRead')
  } catch (error) {
    logApiError('markConversationAsRead', error, '标记会话已读')
    throw error
  }
}

export async function deleteChatMessage(messageId: number): Promise<void> {
  try {
    logApiStart('deleteChatMessage', { messageId })
    await request.delete<ApiResponse<void>>(`/chat/messages/${messageId}`)
    logApiSuccess('deleteChatMessage')
  } catch (error) {
    logApiError('deleteChatMessage', error, '删除消息')
    throw error
  }
}
