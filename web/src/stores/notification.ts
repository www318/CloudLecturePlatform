import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import wsService from '@/utils/websocket'

export interface Notification {
  id: number
  type: string
  title: string
  content: string
  data?: Record<string, any>
  createdAt: string
  isRead: boolean
}

export const useNotificationStore = defineStore('notifications', () => {
  const notifications = ref<Notification[]>([])
  const unreadCount = ref(0)

  const sortedNotifications = computed(() => {
    return [...notifications.value].sort((a, b) => 
      new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    )
  })

  function handleNotification(event: CustomEvent) {
    const message = event.detail
    const notification: Notification = {
      id: Date.now(),
      type: message.type || 'system',
      title: message.title,
      content: message.content,
      data: message.data,
      createdAt: new Date().toISOString(),
      isRead: false
    }
    
    notifications.value.unshift(notification)
    unreadCount.value++
    
    ElMessage.info({
      message: message.title,
      description: message.content,
      duration: 5000
    })
  }

  function handleMessage(event: CustomEvent) {
    const message = event.detail
    console.log('New message:', message)
  }

  function markAsRead(notificationId: number) {
    const notification = notifications.value.find(n => n.id === notificationId)
    if (notification && !notification.isRead) {
      notification.isRead = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    }
  }

  function markAllAsRead() {
    notifications.value.forEach(n => {
      n.isRead = true
    })
    unreadCount.value = 0
  }

  function addNotification(notification: Omit<Notification, 'id' | 'isRead'>) {
    const newNotification: Notification = {
      ...notification,
      id: Date.now(),
      isRead: false
    }
    notifications.value.unshift(newNotification)
    unreadCount.value++
  }

  function removeNotification(notificationId: number) {
    const index = notifications.value.findIndex(n => n.id === notificationId)
    if (index !== -1) {
      if (!notifications.value[index].isRead) {
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
      notifications.value.splice(index, 1)
    }
  }

  function clearAll() {
    notifications.value = []
    unreadCount.value = 0
  }

  function disconnect() {
    window.removeEventListener('ws-notification', handleNotification as EventListener)
    window.removeEventListener('ws-message', handleMessage as EventListener)
    wsService.disconnect()
  }

  return {
    notifications,
    unreadCount,
    sortedNotifications,
    handleNotification,
    handleMessage,
    markAsRead,
    markAllAsRead,
    addNotification,
    removeNotification,
    clearAll,
    disconnect
  }
})
