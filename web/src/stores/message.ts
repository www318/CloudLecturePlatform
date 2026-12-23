import { defineStore } from 'pinia'
import { ref, onMounted, onUnmounted } from 'vue'
import type { Message } from '@/api/messages'
import * as MessageAPI from '@/api/messages'
import wsService from '@/utils/websocket'
import { getToken } from '@/utils/request'

export interface WebSocketNotification {
  type: string
  title: string
  content: string
  data?: Record<string, unknown>
  timestamp: number
}

export const useMessageStore = defineStore('message', () => {
  const unreadCount = ref(0)
  const notifications = ref<Message[]>([])
  const messages = ref<Message[]>([])
  const total = ref(0)
  const loading = ref(false)
  const websocketConnected = ref(false)

  // WebSocket 消息处理
  const handleWebSocketNotification = (event: Event) => {
    const customEvent = event as CustomEvent
    const notification = customEvent.detail
    console.log('[MessageStore] Received WebSocket notification:', notification)
    addNotification(notification)
  }

  onMounted(() => {
    window.addEventListener('ws-notification', handleWebSocketNotification)
    console.log('[MessageStore] Listening for ws-notification events')
  })

  onUnmounted(() => {
    window.removeEventListener('ws-notification', handleWebSocketNotification)
  })

  const fetchUnreadCount = async () => {
    try {
      const res = await MessageAPI.getMessages({ limit: 100, isRead: false }) as any
      const data = res?.data?.list || res?.list || []
      unreadCount.value = data.filter((m: any) => !m.isRead).length
    } catch (e) {
      console.error('Failed to fetch unread count:', e)
    }
  }

  const fetchNotifications = async () => {
    try {
      const res = await MessageAPI.getMessages({ limit: 100 }) as any
      const data = res?.list || res || []
      console.log('[MessageStore] fetchNotifications - API response data:', data)
      
      // 直接使用 API 返回的消息，不合并 WebSocket 通知
      notifications.value = data.map(transformMessage)
      
      // 从 API 获取真正的未读数量
      await fetchUnreadCountFromAPI()
      
      console.log('[MessageStore] fetchNotifications complete:', 
        'API messages:', notifications.value.length, 'Unread:', unreadCount.value)
    } catch (e) {
      console.error('Failed to fetch notifications:', e)
    }
  }

  const fetchUnreadCountFromAPI = async () => {
    try {
      const res = await MessageAPI.getMessages({ limit: 100, isRead: false }) as any
      const data = res?.list || res || []
      unreadCount.value = data.filter((m: any) => !m.isRead).length
    } catch (e) {
      console.error('Failed to fetch unread count:', e)
    }
  }

  const fetchMessages = async (params: MessageAPI.MessageQuery) => {
    try {
      loading.value = true
      console.log('[MessageStore] fetchMessages called with params:', params)
      const res = await MessageAPI.getMessages(params)
      console.log('[MessageStore] API response:', res)
      const data = res.list || []
      console.log('[MessageStore] data from response:', data)
      messages.value = data.map(transformMessage)
      console.log('[MessageStore] messages after transform:', messages.value)
      total.value = res.total || messages.value.length
    } catch (e) {
      console.error('Failed to fetch messages:', e)
    } finally {
      loading.value = false
    }
  }

  interface RawMessage {
    id: number | string;
    title: string;
    content: string;
    type?: string;
    isRead?: boolean;
    createdAt?: string;
    time?: string;
    summary?: string;
    link?: string;
    data?: Record<string, unknown>;
  }

  const transformMessage = (m: RawMessage): Message => {
    const content = m.content || ''
    console.log('[MessageStore] transformMessage - m.data:', m.data, 'type:', m.type)
    return {
      id: m.id,
      title: m.title || '',
      content: content,
      type: (m.type === 'course' ? 'system' : m.type) as Message['type'] || 'system',
      isRead: m.isRead || false,
      createdAt: m.createdAt || m.time || '',
      summary: m.summary || content.substring(0, 50),
      link: m.link,
      data: m.data
    }
  }

  const markMessageAsRead = async (id: number | string) => {
    try {
      console.log('markMessageAsRead called, id:', id, 'type:', typeof id)

      // 查找消息（支持数字 ID 和字符串 ID）
      const msgInNotes = notifications.value.find(n => String(n.id) === String(id))
      const msgInMessages = messages.value.find(m => String(m.id) === String(id))
      const wasUnread = (msgInNotes && !msgInNotes.isRead) || (msgInMessages && !msgInMessages.isRead)

      console.log('Found in notifications:', msgInNotes, 'Found in messages:', msgInMessages)

      // 调用 API
      await MessageAPI.markAsRead(id)

      // 只标记为已读，不从列表移除
      if (msgInNotes) {
        msgInNotes.isRead = true
      }
      if (msgInMessages) {
        msgInMessages.isRead = true
      }

      // 减少未读计数
      if (wasUnread) {
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
    } catch (e) {
      console.error('Failed to mark message as read:', e)
    }
  }

  const acceptMessage = async (id: number | string) => {
    try {
      console.log('acceptMessage called, id:', id, 'type:', typeof id)

      // 查找消息（支持数字 ID 和字符串 ID）
      const msgInNotes = notifications.value.find(n => String(n.id) === String(id))
      const msgInMessages = messages.value.find(m => String(m.id) === String(id))

      console.log('Found in notifications:', msgInNotes, 'Found in messages:', msgInMessages)

      // 调用 API
      await MessageAPI.acceptMessage(id)

      // 标记为已接受
      if (msgInNotes) {
        msgInNotes.isAccepted = true
        msgInNotes.isRead = true
      }
      if (msgInMessages) {
        msgInMessages.isAccepted = true
        msgInMessages.isRead = true
      }

      // 减少未读计数
      if ((msgInNotes && !msgInNotes.isRead) || (msgInMessages && !msgInMessages.isRead)) {
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
    } catch (e) {
      console.error('Failed to accept message:', e)
      throw e
    }
  }

  const markAllMessagesAsRead = async () => {
    try {
      await MessageAPI.markAllAsRead()
      // 只标记为已读，不从列表移除
      notifications.value.forEach(n => n.isRead = true)
      unreadCount.value = 0
      messages.value.forEach(m => m.isRead = true)
    } catch (e) {
      console.error('Failed to mark all as read:', e)
    }
  }

  const deleteMessage = async (id: number) => {
    try {
      await MessageAPI.deleteMessage(id)
      messages.value = messages.value.filter(m => m.id !== id)
      notifications.value = notifications.value.filter(n => n.id !== id)
      await fetchUnreadCount()
    } catch (e) {
      console.error('Failed to delete message:', e)
    }
  }

  const addNotification = (notification: WebSocketNotification) => {
    // 检查是否已存在相同的通知（通过内容 + 类型判断）
    const exists = notifications.value.some(
      n => n.title === notification.title && 
           n.content === notification.content && 
           n.type === convertWsTypeToMessageType(notification.type)
    )
    if (exists) {
      console.log('[MessageStore] Notification already exists, skipping duplicate')
      return
    }

    const newMessage: Message = {
      id: String(Date.now()),  // 临时 ID，时间戳格式
      title: notification.title,
      content: notification.content,
      type: convertWsTypeToMessageType(notification.type),
      isRead: false,
      createdAt: new Date().toISOString(),
      summary: notification.content?.substring(0, 50),
      data: notification.data,
      link: notification.type === 'NEW_HOMEWORK' ? '/student/homework' :
            notification.type === 'HOMEWORK_SUBMITTED' ? '/teacher/homework' :
            notification.type === 'GRADE_PUBLISHED' ? '/student/homework' :
            notification.type === 'CHAT_MESSAGE' ? '/student/messages' :
            notification.type === 'FRIEND_REQUEST' ? '/student/messages' :
            notification.type === 'FRIEND_ACCEPTED' ? '/student/contacts' :
            notification.type === 'LECTURE_APPROVED' ? '/teacher/lectures' :
            notification.type === 'LECTURE_REJECTED' ? '/teacher/lectures' :
            undefined
    }
    console.log('[MessageStore] Adding notification:', newMessage.title, 'id:', newMessage.id)
    notifications.value.unshift(newMessage)
    unreadCount.value++
  }

  const convertWsTypeToMessageType = (wsType: string): Message['type'] => {
    return (wsType === 'HOMEWORK_SUBMITTED' || wsType === 'NEW_HOMEWORK') ? 'homework' :
           wsType === 'GRADE_PUBLISHED' ? 'grade' :
           wsType === 'CHAT_MESSAGE' ? 'message' :
           wsType === 'ANNOUNCEMENT' ? 'system' :
           wsType === 'FRIEND_REQUEST' ? 'friend' :
           wsType === 'FRIEND_ACCEPTED' ? 'friend_accepted' :
           wsType === 'FRIEND_REJECTED' ? 'friend_rejected' :
           wsType === 'LECTURE_APPROVED' ? 'lecture_approved' :
           wsType === 'LECTURE_REJECTED' ? 'lecture_rejected' : 'system'
  }

  // WebSocket 连接管理
  const connectWebSocket = () => {
    const token = getToken()
    if (token) {
      wsService.connect(token, true)
      websocketConnected.value = true
    }
  }

  const disconnectWebSocket = () => {
    wsService.disconnect()
    websocketConnected.value = false
  }

  // 不再使用轮询，完全依赖 WebSocket 实时通知
  const startPolling = () => {
    // 留空，轮询已停用
  }

  const stopPolling = () => {
    // 留空，轮询已停用
  }

  return {
    unreadCount,
    notifications,
    messages,
    total,
    loading,
    websocketConnected,
    fetchUnreadCount,
    fetchNotifications,
    fetchMessages,
    markMessageAsRead,
    markAllMessagesAsRead,
    acceptMessage,
    deleteMessage,
    addNotification,
    connectWebSocket,
    disconnectWebSocket,
    startPolling,
    stopPolling
  }
})
