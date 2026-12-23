import { ref, reactive } from 'vue'
import { Client, type IFrame } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { getToken } from './request'
import request from '@/utils/request'

interface WebSocketMessage {
  type: string
  title: string
  content: string
  data?: Record<string, any>
  timestamp: number
}

interface QueuedMessage {
  destination: string
  body: unknown
}

class WebSocketService {
  private client: Client | null = null
  private connected = ref(false)
  private messages = reactive<WebSocketMessage[]>([])
  private unreadCount = ref(0)
  private subscriptions: Map<string, unknown> = new Map()
  private messageQueue: QueuedMessage[] = [] // 消息队列，用于离线状态
  private reconnectAttempts = 0
  private maxReconnectAttempts = 10
  private reconnectDelay = 5000
  private autoConnect = false
  private token = ''
  private fetchingUnread = false // 防止重复拉取
  private recentMessageIds: Map<string, number> = new Map() // 记录最近接收的消息ID和时间戳，防止重复

/**
    * 连接 WebSocket
    * @param token JWT token
    * @param autoReconnect 是否自动重连
    */
  private disconnectPromise: Promise<void> | null = null

  connect(token: string, autoReconnect = true): void {
    console.log('[WebSocket] connect() called, token length:', token?.length)
    
    if (this.client?.connected) {
      console.log('[WebSocket] Existing connection found, disconnecting first...')
      this.disconnect()
      setTimeout(() => this.connect(token, autoReconnect), 100)
      return
    }

    this.token = token
    this.autoConnect = autoReconnect
    this.reconnectAttempts = 0

    const wsUrl = this.getWebSocketUrl()
    console.log('[WebSocket] Connecting to:', wsUrl)

    // 使用 SockJS 连接
    this.client = new Client({
      webSocketFactory: () => {
        console.log('[WebSocket] Creating SockJS connection...')
        return new SockJS(wsUrl)
      },
      reconnectDelay: 3000,
      heartbeatIncoming: 30000,
      heartbeatOutgoing: 30000,
      connectionTimeout: 10000,
      connectHeaders: {
        Authorization: `Bearer ${token}`
      },
      onConnect: () => {
        console.log('[WebSocket] Connected successfully')
        this.connected.value = true
        this.reconnectAttempts = 0
        this.subscribeToNotifications()
        this.flushMessageQueue()
        setTimeout(() => {
          this.fetchUnreadNotifications()
        }, 2000)
      },
      onStompError: (frame: IFrame) => {
        console.error('[WebSocket] STOMP error:', frame.headers['message'], frame.body)
      },
      onDisconnect: () => {
        console.log('[WebSocket] Disconnected')
        this.connected.value = false
      },
      onWebSocketClose: (event: CloseEvent) => {
        console.log('[WebSocket] SockJS closed:', event.code, event.reason)
        this.connected.value = false

        // 如果是认证失败，不自动重连
        if (event.code === 1008) {
          console.warn('[WebSocket] Authentication failed, disabling auto-reconnect')
          this.autoConnect = false
          window.location.href = '/'
          return
        }

        // 手动断开连接时，不自动重连
        if (!this.autoConnect) {
          console.log('[WebSocket] Manual disconnect, not reconnecting')
          return
        }

        // 自动重连（指数退避）
        if (this.reconnectAttempts < this.maxReconnectAttempts) {
          this.reconnectAttempts++
          const delay = Math.min(3000 * Math.pow(2, this.reconnectAttempts - 1), 30000)
          console.log(`[WebSocket] Reconnecting... Attempt ${this.reconnectAttempts}/${this.maxReconnectAttempts}, delay: ${delay}ms`)
          setTimeout(() => {
            const currentToken = getToken()
            if (currentToken) {
              this.connect(currentToken, true)
            }
          }, delay)
        } else {
          console.error('[WebSocket] Max reconnect attempts reached')
        }
      },
      onWebSocketError: (error: Event) => {
        console.error('[WebSocket] Error:', error)
      }
    })

    this.client.activate()
  }

  /**
   * 获取 WebSocket URL
   */
  private getWebSocketUrl(): string {
    // 优先使用环境变量配置的 WebSocket URL
    const envWsUrl = import.meta.env.VITE_WS_URL
    if (envWsUrl) {
      console.log('[WebSocket] Using configured WS URL:', envWsUrl)
      return envWsUrl
    }

    // 开发环境直接连接后端，绕过代理
    const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const wsUrl = `${wsProtocol}//localhost:8080/ws`
    console.log('[WebSocket] Using derived WS URL:', wsUrl)
    return wsUrl
  }

  private subscribeToNotifications(): void {
    if (!this.client) return

    const userId = this.getUserIdFromToken()
    if (!userId) {
      console.warn('[WebSocket] No user ID found, cannot subscribe to notifications')
      return
    }

    // 订阅用户私有消息 - 使用 /user/{username}/queue/notifications 格式
    const destination = `/user/${userId}/queue/notifications`
    const subscription = this.client.subscribe(
      destination,
      (message) => {
        console.log('[WebSocket] Message received on', destination, ':', message)
        console.log('[WebSocket] Message body:', message.body, 'typeof:', typeof message.body)
        try {
          const data = JSON.parse(message.body) as WebSocketMessage
          console.log('[WebSocket] Parsed data:', data)
          this.handleNotification(data)
        } catch (e) {
          console.error('[WebSocket] Failed to parse notification:', e)
        }
      }
    )
    this.subscriptions.set('notifications', subscription)

    // 订阅公共消息
    const publicSub = this.client.subscribe('/topic/public', (message) => {
      try {
        const data = JSON.parse(message.body) as WebSocketMessage
        this.handleNotification(data)
      } catch (e) {
        console.error('[WebSocket] Failed to parse public message:', e)
      }
    })
    this.subscriptions.set('public', publicSub)

    console.log(`[WebSocket] Subscribed to notifications for user ${userId}`)
  }

  /**
   * 从 token 中提取用户 ID
   */
  private getUserIdFromToken(): string | null {
    const token = getToken()
    if (!token) return null
    try {
      const parts = token.split('.')
      if (parts.length < 2) return null
      const payloadStr = parts[1]
      if (!payloadStr) return null
      const payload = JSON.parse(atob(payloadStr))
      const username = payload.username || payload.sub || payload.userId
      console.log('[WebSocket] Token payload:', payload)
      console.log('[WebSocket] Extracted username:', username)
      return username ? String(username) : null
    } catch {
      return null
    }
  }

  private handleNotification(message: WebSocketMessage): void {
    // 生成消息唯一标识（使用类型+标题+内容）
    const messageKey = `${message.type}:${message.title}:${message.content}`
    const now = Date.now()
    
    // 检查是否是重复消息（30秒内收到的相同消息）
    if (this.recentMessageIds.has(messageKey)) {
      const lastReceived = this.recentMessageIds.get(messageKey)!
      if (now - lastReceived < 30000) { // 30秒内不重复处理
        console.log('[WebSocket] Duplicate notification ignored:', message.title)
        return
      }
    }
    
    // 记录消息接收时间
    this.recentMessageIds.set(messageKey, now)
    
    // 清理过期的记录（保留最近100条，避免内存泄漏）
    if (this.recentMessageIds.size > 100) {
      const entries = Array.from(this.recentMessageIds.entries())
      entries.sort((a, b) => a[1] - b[1])
      const toDelete = entries.slice(0, entries.length - 100)
      toDelete.forEach(([key]) => this.recentMessageIds.delete(key))
    }
    
    this.messages.unshift(message)
    this.unreadCount.value++
    console.log('[WebSocket] Notification received:', message.title)

    // 区分通知类型并派发不同事件
    if (message.type === 'CHAT_MESSAGE') {
      // 聊天消息
      console.log('[WebSocket] Chat message received:', message.content)
      window.dispatchEvent(new CustomEvent('ws-chat-message', { detail: message }))
    } else if (message.type === 'POST_APPROVED' || message.type === 'POST_REJECTED') {
      // 帖子审核通知
      console.log('[WebSocket] Post moderation notification:', message.title)
      window.dispatchEvent(new CustomEvent('ws-notification', { detail: message }))
    } else {
      // 系统通知（好友申请、作业等）
      window.dispatchEvent(new CustomEvent('ws-notification', { detail: message }))
    }
  }

  /**
   * 主动拉取未读通知（补偿离线期间错过的消息）
   */
  private async fetchUnreadNotifications(): Promise<void> {
    // 避免重复拉取
    if (this.fetchingUnread) {
      console.log('[WebSocket] Already fetching unread notifications, skipping...')
      return
    }
    this.fetchingUnread = true

    try {
      console.log('[WebSocket] Fetching unread notifications from API...')
      const response = await request.get('/messages', {
        params: { isRead: false, limit: 100 }
      })

      const data = response.data || response
      if (data.list && Array.isArray(data.list)) {
        const unreadMessages = data.list

        // 过滤出好友申请类型的消息
        const friendRequests = unreadMessages.filter((msg: any) =>
          msg.type === 'friend' ||
          msg.type === 'FRIEND_REQUEST'
        )

        console.log(`[WebSocket] Fetched ${unreadMessages.length} unread messages, ${friendRequests.length} friend requests`)

        for (const msg of unreadMessages) {
          // 转换 API 消息格式为 WebSocketMessage 格式
          const wsMessage: WebSocketMessage = {
            type: this.convertToWsType(msg.type),
            title: msg.title || this.getDefaultTitle(msg.type),
            content: msg.content || '',
            data: msg.data,
            timestamp: new Date(msg.createdAt).getTime()
          }

          // 派发事件给 MessageStore 处理
          if (wsMessage.type === 'FRIEND_REQUEST') {
            window.dispatchEvent(new CustomEvent('ws-notification', { detail: wsMessage }))
            console.log('[WebSocket] Synced friend request:', wsMessage.title)
          } else {
            window.dispatchEvent(new CustomEvent('ws-notification', { detail: wsMessage }))
          }
        }
      }
    } catch (error) {
      console.error('[WebSocket] Failed to fetch unread notifications:', error)
    } finally {
      this.fetchingUnread = false
    }
  }

  private convertToWsType(type: string): string {
    const typeMap: Record<string, string> = {
      'friend': 'FRIEND_REQUEST',
      'friend_accepted': 'FRIEND_ACCEPTED',
      'friend_rejected': 'FRIEND_REJECTED',
      'homework': 'NEW_HOMEWORK',
      'grade': 'GRADE_PUBLISHED',
      'system': 'ANNOUNCEMENT',
      'message': 'CHAT_MESSAGE'
    }
    return typeMap[type] || type.toUpperCase()
  }

  private getDefaultTitle(type: string): string {
    const titleMap: Record<string, string> = {
      'friend': '新好友申请',
      'friend_accepted': '好友申请已通过',
      'friend_rejected': '好友申请已拒绝',
      'homework': '新作业',
      'grade': '成绩已发布',
      'system': '系统通知',
      'message': '新消息'
    }
    return titleMap[type] || '通知'
  }

  /**
    * 断开连接
    */
  disconnect(): void {
    console.log('[WebSocket] Disconnecting...')
    this.autoConnect = false
    this.subscriptions.forEach(sub => {
      try {
        sub && (sub as { unsubscribe(): void }).unsubscribe()
      } catch (_) {
      }
    })
    this.subscriptions.clear()
    if (this.client) {
      try {
        this.client.deactivate()
      } catch (e) {
        console.warn('[WebSocket] Deactivate error:', e)
      }
      this.client = null
    }
    this.connected.value = false
    this.messageQueue = []
    this.disconnectPromise = null
    console.log('[WebSocket] Disconnected completely')
  }

  /**
   * 发送消息
   */
  send(destination: string, body: unknown): void {
    const message = { destination, body }
    if (!this.client?.connected) {
      console.warn('[WebSocket] Not connected, queuing message')
      // 连接断开时，将消息加入队列
      this.messageQueue.push(message)
      if (this.messageQueue.length > 50) {
        console.warn('[WebSocket] Message queue full, dropping oldest messages')
        this.messageQueue.shift() // 移除最旧的消息
      }
      return
    }
    this.client.publish({
      destination,
      body: JSON.stringify(body)
    })
  }

  /**
   * 刷新消息队列：发送所有待发送的消息
   */
  private flushMessageQueue(): void {
    if (this.messageQueue.length === 0) {
      return
    }
    console.log(`[WebSocket] Flushing ${this.messageQueue.length} queued messages`)

    while (this.messageQueue.length > 0) {
      const message = this.messageQueue.shift()
      if (message && this.client?.connected) {
        this.client.publish({
          destination: message.destination,
          body: JSON.stringify(message.body)
        })
      }
    }
  }

  /**
   * 获取队列中的消息数量
   */
  getQueueSize(): number {
    return this.messageQueue.length
  }

  getMessages(): WebSocketMessage[] {
    return this.messages
  }

  getUnreadCount(): number {
    return this.unreadCount.value
  }

  clearUnread(): void {
    this.unreadCount.value = 0
  }

  isConnected(): boolean {
    return this.connected.value
  }

  /**
   * 清空消息队列
   */
  clearQueue(): void {
    this.messageQueue = []
  }

  /**
    * 自动连接（使用当前 cookie 中的 token）
    */
  autoConnectIfNeeded(): void {
    const token = getToken()
    console.log('[WebSocket] Auto-connect check - token exists:', !!token)
    console.log('[WebSocket] client exists:', !!this.client)
    console.log('[WebSocket] connected:', this.connected.value)
    
    if (token && !this.connected.value && !this.client) {
      console.log('[WebSocket] Auto-connecting...')
      this.connect(token, true)
    } else if (this.client?.connected) {
      console.log('[WebSocket] Already connected, skipping auto-connect')
    } else if (!token) {
      console.log('[WebSocket] No token, cannot connect')
    }
  }
}

export const wsService = new WebSocketService()
export default wsService
