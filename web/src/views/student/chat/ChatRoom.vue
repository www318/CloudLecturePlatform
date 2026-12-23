<template>
  <div class="chat-room-youth">
    <div class="chat-container">
      <!-- 左侧联系人列表 -->
      <div class="contacts-sidebar">
        <div class="sidebar-tabs">
          <div
            class="tab-item"
            :class="{ active: activeTab === 'chat' }"
            @click="activeTab = 'chat'"
          >
            💬 聊天
          </div>
          <div
            class="tab-item"
            :class="{ active: activeTab === 'notifications' }"
            @click="activeTab = 'notifications'"
          >
            🔔 通知
            <el-badge v-if="unreadNotifications > 0" :value="unreadNotifications" class="tab-badge" />
          </div>
        </div>

        <!-- 聊天列表 -->
        <div v-show="activeTab === 'chat'" class="tab-content">
          <div class="sidebar-header">
            <h2>💬 聊天列表</h2>
            <el-button :icon="Plus" circle size="small" @click="showContactSelector = true" title="新建会话" />
          </div>
          <div class="search-bar">
            <el-input
              v-model="contactSearchQuery"
              placeholder="搜索联系人..."
              :prefix-icon="Search"
              clearable
            />
          </div>
          <div class="contacts-list">
            <div
              v-for="contact in filteredChatContacts"
              :key="contact.id"
              class="contact-item"
              :class="{ active: activeContactId === contact.id }"
              @click="selectContact(contact)"
            >
              <el-badge :value="contact.unreadCount" :hidden="!contact.unreadCount">
                <el-avatar :size="48" :src="contact.avatar">
                  {{ contact.name?.charAt(0) }}
                </el-avatar>
              </el-badge>
              <div class="contact-info">
                <div class="contact-name">{{ contact.name }}</div>
                <div class="last-message">{{ contact.lastMessage || '开始聊天吧...' }}</div>
              </div>
              <div class="contact-meta">
                <div class="last-time">{{ formatTime(contact.lastTime) }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 通知列表 -->
        <div v-show="activeTab === 'notifications'" class="tab-content">
          <div class="sidebar-header">
            <h2>🔔 消息通知</h2>
            <el-button :icon="Check" circle size="small" @click="markAllAsRead" title="全部已读" />
          </div>
          <div class="search-bar">
            <el-input
              v-model="notificationSearchQuery"
              placeholder="搜索通知..."
              :prefix-icon="Search"
              clearable
            />
          </div>
          <div class="notification-tabs">
            <div
              v-for="tab in notificationTabs"
              :key="tab.id"
              class="mini-tab"
              :class="{ active: activeNotificationTab === tab.id }"
              @click="activeNotificationTab = tab.id"
            >
              {{ tab.label }}
            </div>
          </div>
          <div class="contacts-list">
            <div
              v-for="notification in filteredNotifications"
              :key="notification.id"
              class="notification-item"
              :class="{ unread: !notification.isRead, active: selectedNotificationId === notification.id }"
              @click="selectNotification(notification)"
            >
              <div class="notification-icon" :class="notification.type">
                {{ getNotificationIcon(notification.type) }}
              </div>
              <div class="contact-info">
                <div class="contact-name">{{ notification.title }}</div>
                <div class="last-message">{{ notification.summary }}</div>
              </div>
              <div class="contact-meta">
                <div class="last-time">{{ formatTime(notification.createdAt) }}</div>
                <div v-if="!notification.isRead" class="unread-dot"></div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧聊天区域 -->
      <div class="chat-main">
        <div v-if="activeContact" class="chat-wrapper">
          <!-- 聊天头部 -->
          <div class="chat-header">
            <div class="header-left">
              <el-avatar :size="40" :src="activeContact.avatar">
                {{ activeContact.name?.charAt(0) }}
              </el-avatar>
              <div class="contact-detail">
                <div class="name">{{ activeContact.name }}</div>
                <div class="role">{{ activeContact.role === 'teacher' ? '👨‍🏫 导师' : '👨‍🎓 学友' }}</div>
              </div>
            </div>
          </div>

          <!-- 消息列表 -->
          <div class="messages-container" ref="messagesContainer">
            <div
              v-for="msg in chatMessages"
              :key="msg.id"
              class="message-item"
              :class="{ 'is-mine': msg.isMine }"
            >
              <el-avatar :size="36" :src="msg.isMine ? currentUserAvatar : activeContact.avatar">
                {{ msg.isMine ? '我' : activeContact.name?.charAt(0) }}
              </el-avatar>
              <div class="message-content">
                <div class="message-meta">
                  <span class="sender-name">{{ msg.isMine ? '我' : activeContact.name }}</span>
                  <span class="send-time">{{ formatMessageTime(msg.createdAt) }}</span>
                </div>
                <div class="message-bubble">
                  {{ msg.content }}
                </div>
              </div>
            </div>
            <div v-if="isLoading" class="loading-indicator">
              <el-icon class="is-loading"><Loading /></el-icon>
              <span>加载中...</span>
            </div>
          </div>

          <!-- 输入框 -->
          <div class="chat-input-area">
            <div class="input-toolbar">
              <el-button :icon="PictureRounded" text title="发送图片" />
              <el-button :icon="Paperclip" text title="发送文件" />
              <el-button :icon="Microphone" text title="发送语音" />
            </div>
            <div class="input-wrapper">
              <el-input
                v-model="inputMessage"
                type="textarea"
                :rows="3"
                placeholder="输入消息内容，按 Enter 发送，Shift+Enter 换行..."
                @keydown.enter.exact.prevent="sendMessage"
              />
              <el-button
                type="primary"
                :icon="Promotion"
                :loading="isSending"
                @click="sendMessage"
                :disabled="!inputMessage.trim()"
                class="send-btn"
              >
                发送
              </el-button>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-else class="empty-chat">
          <div class="empty-icon">💬</div>
          <p>选择一个联系人开始聊天</p>
        </div>
      </div>
    </div>

    <!-- 联系人选择器 -->
    <el-dialog
      v-model="showContactSelector"
      title="🎯 选择联系人"
      width="500px"
      class="contact-selector-dialog"
    >
      <el-input
        v-model="selectorSearchQuery"
        placeholder="搜索联系人..."
        :prefix-icon="Search"
        clearable
        class="mb-16"
      />
      <div class="selector-list">
        <div
          v-for="contact in filteredSelectorContacts"
          :key="contact.id"
          class="selector-item"
          @click="startNewChat(contact)"
        >
          <el-avatar :size="40" :src="contact.avatar">
            {{ contact.name?.charAt(0) }}
          </el-avatar>
          <div class="info">
            <div class="name">{{ contact.name }}</div>
            <div class="meta">{{ contact.role === 'teacher' ? '👨‍🏫 导师' : '👨‍🎓 学友' }}</div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Search, Plus, Check,
  PictureRounded, Paperclip, Microphone, Promotion, Loading
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as ContactsAPI from '@/api/contacts'
import { useMessageStore } from '@/stores/message'

defineOptions({
  name: 'ChatRoom'
})

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()

interface Contact {
  id: string | number
  name: string
  avatar?: string
  role: 'teacher' | 'student'
  lastMessage?: string
  lastTime?: string
  unreadCount?: number
}

interface ChatMessage {
  id: string | number
  content: string
  isMine: boolean
  createdAt: string
}

interface Notification {
  id: string | number
  title: string
  content: string
  summary?: string
  type: 'system' | 'homework' | 'grade' | 'message' | 'reply'
  isRead: boolean
  createdAt: string
  link?: string
}

// Tab切换
const activeTab = ref('chat')

// 聊天相关
const chatContacts = ref<Contact[]>([])
const allContacts = ref<Contact[]>([])
const contactSearchQuery = ref('')
const selectorSearchQuery = ref('')
const activeContactId = ref<string | number | null>(null)
const showContactSelector = ref(false)
const currentUserAvatar = ref('/default-avatar.png')

const chatMessages = ref<ChatMessage[]>([])
const inputMessage = ref('')
const isSending = ref(false)
const isLoading = ref(false)
const messagesContainer = ref<HTMLElement>()

// 通知相关 - 使用 messageStore 的数据
const notificationSearchQuery = ref('')
const activeNotificationTab = ref('all')
const selectedNotificationId = ref<string | number | null>(null)

// 从 messageStore 获取通知数据
const notifications = computed(() => {
  return messageStore.notifications.map(n => ({
    id: n.id,
    title: n.title,
    content: n.content,
    summary: n.summary,
    type: n.type,
    isRead: n.isRead,
    createdAt: n.createdAt,
    link: n.link
  }))
})

const notificationTabs = [
  { id: 'all', label: '全部' },
  { id: 'system', label: '系统' },
  { id: 'homework', label: '作业' },
  { id: 'grade', label: '成绩' }
]

const activeContact = computed(() => {
  return chatContacts.value.find(c => c.id === activeContactId.value)
})

const unreadNotifications = computed(() => {
  return notifications.value.filter(n => !n.isRead).length
})

// 监听通知Tab切换，自动刷新数据
watch(activeTab, (newTab) => {
  if (newTab === 'notifications') {
    messageStore.fetchNotifications()
  }
})

const filteredChatContacts = computed(() => {
  if (!contactSearchQuery.value) return chatContacts.value
  const query = contactSearchQuery.value.toLowerCase()
  return chatContacts.value.filter(c =>
    c.name?.toLowerCase().includes(query)
  )
})

const filteredNotifications = computed(() => {
  let result = notifications.value

  // 类型筛选
  if (activeNotificationTab.value !== 'all') {
    result = result.filter(n => n.type === activeNotificationTab.value)
  }

  // 搜索筛选
  if (notificationSearchQuery.value) {
    const query = notificationSearchQuery.value.toLowerCase()
    result = result.filter(n =>
      n.title?.toLowerCase().includes(query) ||
      n.summary?.toLowerCase().includes(query)
    )
  }

  return result
})

const filteredSelectorContacts = computed(() => {
  if (!selectorSearchQuery.value) return allContacts.value
  const query = selectorSearchQuery.value.toLowerCase()
  return allContacts.value.filter(c =>
    c.name?.toLowerCase().includes(query)
  )
})

async function loadContacts() {
  try {
    const res = await ContactsAPI.getContacts()
    const resData = res as unknown as { data?: Contact[]; list?: Contact[] }
    const contacts = Array.isArray(res) ? res : (resData?.data || resData?.list || [])
    allContacts.value = contacts
    chatContacts.value = contacts.slice(0, 5).map((c: Contact) => ({
      ...c,
      lastMessage: '',
      lastTime: new Date().toISOString(),
      unreadCount: 0
    }))
  } catch (error) {
    console.error('Failed to load contacts:', error)
    ElMessage.error('加载联系人失败')
  }
}

function selectContact(contact: Contact) {
  activeContactId.value = contact.id
  activeTab.value = 'chat'
  loadChatMessages()
  contact.unreadCount = 0
}

function selectNotification(notification: Notification) {
  selectedNotificationId.value = notification.id
  // 调用 messageStore 标记为已读
  messageStore.markMessageAsRead(notification.id as number)
  // 跳转到相关页面
  if (notification.link) {
    router.push(notification.link)
  }
}

function markAllAsRead() {
  // 使用 messageStore 的方法
  messageStore.markAllMessagesAsRead()
  ElMessage.success('已全部标记为已读')
}

function getNotificationIcon(type: string) {
  const icons: Record<string, string> = {
    system: '📢',
    homework: '📝',
    grade: '📊',
    message: '💬',
    reply: '💭'
  }
  return icons[type] || '🔔'
}

async function loadChatMessages() {
  isLoading.value = true
  try {
    await new Promise(resolve => setTimeout(resolve, 500))
    chatMessages.value = [
      {
        id: 1,
        content: '你好！有什么问题吗？',
        isMine: false,
        createdAt: new Date(Date.now() - 3600000).toISOString()
      },
      {
        id: 2,
        content: '老师好，我想请教一下关于作业的问题',
        isMine: true,
        createdAt: new Date(Date.now() - 3000000).toISOString()
      }
    ]
    scrollToBottom()
  } catch (error) {
    console.error('Failed to load messages:', error)
  } finally {
    isLoading.value = false
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || !activeContactId.value) return

  isSending.value = true
  try {
    const newMessage: ChatMessage = {
      id: Date.now(),
      content: inputMessage.value.trim(),
      isMine: true,
      createdAt: new Date().toISOString()
    }

    chatMessages.value.push(newMessage)
    inputMessage.value = ''

    const contact = chatContacts.value.find(c => c.id === activeContactId.value)
    if (contact) {
      contact.lastMessage = newMessage.content
      contact.lastTime = newMessage.createdAt
    }

    scrollToBottom()
    ElMessage.success('发送成功')

    setTimeout(() => {
      chatMessages.value.push({
        id: Date.now() + 1,
        content: '收到！我稍后会详细回复你',
        isMine: false,
        createdAt: new Date().toISOString()
      })
      scrollToBottom()
    }, 2000)
  } catch (error) {
    console.error('Failed to send message:', error)
    ElMessage.error('发送失败')
  } finally {
    isSending.value = false
  }
}

function startNewChat(contact: Contact) {
  const exists = chatContacts.value.find(c => c.id === contact.id)
  if (!exists) {
    chatContacts.value.unshift({
      ...contact,
      lastMessage: '',
      lastTime: new Date().toISOString(),
      unreadCount: 0
    })
  }
  showContactSelector.value = false
  selectContact(contact)
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

function formatTime(timeStr?: string) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  return date.toLocaleDateString('zh-CN')
}

function formatMessageTime(timeStr: string) {
  const date = new Date(timeStr)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  loadContacts()
  // 加载通知数据
  messageStore.fetchNotifications()

  // 检查 query 参数，判断是否直接切换到通知Tab
  if (route.query.tab === 'notifications') {
    activeTab.value = 'notifications'
  }

  const toUserId = route.query.to
  if (toUserId) {
    setTimeout(() => {
      const contact = chatContacts.value.find(c => c.id === toUserId)
      if (contact) {
        selectContact(contact)
      }
    }, 500)
  }
})

// 监听路由变化，支持外部切换Tab
watch(() => route.query.tab, (newTab) => {
  if (newTab === 'notifications') {
    activeTab.value = 'notifications'
    messageStore.fetchNotifications()
  } else if (newTab === 'chat') {
    activeTab.value = 'chat'
  }
})

onUnmounted(() => {
  // 组件销毁时不需要特殊处理，messageStore 会在其他地方管理
})
</script>

<style scoped lang="scss">
.chat-room-youth {
  height: calc(100vh - 60px);
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 16px;
}

.chat-container {
  display: flex;
  height: 100%;
  background: #fff;
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 24px 72px rgba(102, 126, 234, 0.25);
}

.contacts-sidebar {
  width: 340px;
  border-right: 1px solid #e8e9ec;
  display: flex;
  flex-direction: column;
  background: #f7f8fa;

  .sidebar-tabs {
    display: flex;
    background: #fff;
    border-bottom: 1px solid #e8e9ec;

    .tab-item {
      flex: 1;
      padding: 16px 20px;
      text-align: center;
      font-size: 14px;
      font-weight: 600;
      color: #6b7280;
      cursor: pointer;
      transition: all 0.25s;
      position: relative;
      border-bottom: 3px solid transparent;

      &:hover {
        color: #667eea;
        background: #f9fafb;
      }

      &.active {
        color: #667eea;
        border-bottom-color: #667eea;
        background: #fff;
      }

      .tab-badge {
        position: absolute;
        top: 8px;
        right: 12px;
      }
    }
  }

  .tab-content {
    display: flex;
    flex-direction: column;
    flex: 1;
    overflow: hidden;
  }

  .sidebar-header {
    padding: 24px 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    border-bottom: 1px solid #e8e9ec;
    background: #fff;

    h2 {
      margin: 0;
      font-size: 20px;
      font-weight: 700;
      color: #1f2937;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
    }
  }

  .search-bar {
    padding: 16px 20px;
    background: #fff;
    border-bottom: 1px solid #e8e9ec;

    :deep(.el-input__wrapper) {
      border-radius: 12px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
    }
  }

  .notification-tabs {
    display: flex;
    gap: 8px;
    padding: 12px 20px;
    background: #fff;
    border-bottom: 1px solid #e8e9ec;
    overflow-x: auto;

    &::-webkit-scrollbar {
      height: 4px;
    }

    &::-webkit-scrollbar-thumb {
      background: #d1d5db;
      border-radius: 2px;
    }

    .mini-tab {
      padding: 6px 16px;
      font-size: 13px;
      font-weight: 500;
      color: #6b7280;
      background: #f3f4f6;
      border-radius: 20px;
      cursor: pointer;
      transition: all 0.25s;
      white-space: nowrap;

      &:hover {
        background: #e5e7eb;
        color: #4b5563;
      }

      &.active {
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        color: #fff;
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
      }
    }
  }

  .contacts-list {
    flex: 1;
    overflow-y: auto;
    padding: 8px 0;

    &::-webkit-scrollbar {
      width: 6px;
    }

    &::-webkit-scrollbar-thumb {
      background: #d1d5db;
      border-radius: 3px;

      &:hover {
        background: #9ca3af;
      }
    }

    .contact-item {
      display: flex;
      align-items: center;
      padding: 14px 20px;
      cursor: pointer;
      transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
      gap: 12px;
      margin: 0 12px 6px;
      border-radius: 14px;

      &:hover {
        background: #fff;
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
        transform: translateX(4px);
      }

      &.active {
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        box-shadow: 0 8px 24px rgba(102, 126, 234, 0.3);
        transform: translateX(4px);

        .contact-name, .last-message, .last-time {
          color: #fff;
        }
      }

      .contact-info {
        flex: 1;
        min-width: 0;

        .contact-name {
          font-size: 15px;
          font-weight: 600;
          color: #1f2937;
          margin-bottom: 4px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .last-message {
          font-size: 13px;
          color: #6b7280;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }

      .contact-meta {
        .last-time {
          font-size: 11px;
          color: #9ca3af;
        }
      }
    }

    .notification-item {
      display: flex;
      align-items: center;
      padding: 14px 20px;
      cursor: pointer;
      transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
      gap: 12px;
      margin: 0 12px 6px;
      border-radius: 14px;

      &:hover {
        background: #fff;
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
        transform: translateX(4px);
      }

      &.active {
        background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
        box-shadow: 0 4px 16px rgba(102, 126, 234, 0.15);
      }

      &.unread {
        background: #fff;

        .contact-name {
          font-weight: 700;
        }
      }

      .notification-icon {
        width: 48px;
        height: 48px;
        display: flex;
        align-items: center;
        justify-content: center;
        border-radius: 12px;
        font-size: 20px;
        flex-shrink: 0;

        &.system {
          background: linear-gradient(135deg, #f59e0b 0%, #f97316 100%);
        }

        &.homework {
          background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
        }

        &.grade {
          background: linear-gradient(135deg, #10b981 0%, #059669 100%);
        }

        &.message {
          background: linear-gradient(135deg, #8b5cf6 0%, #7c3aed 100%);
        }

        &.reply {
          background: linear-gradient(135deg, #ec4899 0%, #db2777 100%);
        }
      }

      .contact-meta {
        display: flex;
        flex-direction: column;
        align-items: flex-end;
        gap: 4px;

        .unread-dot {
          width: 8px;
          height: 8px;
          background: #ef4444;
          border-radius: 50%;
          box-shadow: 0 0 0 2px rgba(239, 68, 68, 0.2);
        }
      }
    }
  }
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.chat-wrapper {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.chat-header {
  padding: 20px 28px;
  border-bottom: 1px solid #e8e9ec;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.02);

  .header-left {
    display: flex;
    align-items: center;
    gap: 14px;

    .contact-detail {
      .name {
        font-size: 17px;
        font-weight: 700;
        color: #1f2937;
        margin-bottom: 2px;
      }

      .role {
        font-size: 13px;
        color: #6b7280;
        font-weight: 500;
      }
    }
  }
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 28px;
  background: linear-gradient(180deg, #fafbfc 0%, #f3f4f6 100%);

  &::-webkit-scrollbar {
    width: 8px;
  }

  &::-webkit-scrollbar-thumb {
    background: #d1d5db;
    border-radius: 4px;

    &:hover {
      background: #9ca3af;
    }
  }

  .message-item {
    display: flex;
    gap: 12px;
    margin-bottom: 28px;
    animation: fadeSlideIn 0.3s ease-out;

    &.is-mine {
      flex-direction: row-reverse;

      .message-content {
        align-items: flex-end;

        .message-meta {
          flex-direction: row-reverse;
        }

        .message-bubble {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          color: #fff;
          border-radius: 18px 18px 4px 18px;
          box-shadow: 0 8px 24px rgba(102, 126, 234, 0.25);
        }
      }
    }

    .message-content {
      display: flex;
      flex-direction: column;
      gap: 6px;
      max-width: 55%;

      .message-meta {
        display: flex;
        gap: 10px;
        align-items: center;

        .sender-name {
          font-size: 13px;
          font-weight: 600;
          color: #4b5563;
        }

        .send-time {
          font-size: 12px;
          color: #9ca3af;
        }
      }

      .message-bubble {
        padding: 14px 18px;
        border-radius: 18px 18px 18px 4px;
        background: #fff;
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
        word-wrap: break-word;
        font-size: 15px;
        line-height: 1.6;
        transition: all 0.25s;

        &:hover {
          box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12);
          transform: translateY(-1px);
        }
      }
    }
  }

  .loading-indicator {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    color: #9ca3af;
    font-size: 14px;
    padding: 24px;
  }
}

@keyframes fadeSlideIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.chat-input-area {
  border-top: 1px solid #e8e9ec;
  background: #fff;
  padding: 20px 28px;
  box-shadow: 0 -4px 16px rgba(0, 0, 0, 0.02);

  .input-toolbar {
    display: flex;
    gap: 10px;
    margin-bottom: 14px;

    .el-button {
      border-radius: 10px;
      color: #6b7280;

      &:hover {
        color: #667eea;
        background: #f3f4f6;
      }
    }
  }

  .input-wrapper {
    display: flex;
    gap: 14px;
    align-items: flex-end;

    :deep(.el-textarea__inner) {
      resize: none;
      border-radius: 14px;
      padding: 14px;
      border: 2px solid #e5e7eb;
      transition: all 0.25s;

      &:focus {
        border-color: #667eea;
        box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
      }
    }

    .send-btn {
      height: 44px;
      border-radius: 14px;
      padding: 0 28px;
      font-weight: 600;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border: none;
      transition: all 0.25s;

      &:hover:not(:disabled) {
        transform: translateY(-2px);
        box-shadow: 0 8px 24px rgba(102, 126, 234, 0.3);
      }

      &:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    }
  }
}

.empty-chat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  background: linear-gradient(180deg, #fafbfc 0%, #f3f4f6 100%);

  .empty-icon {
    font-size: 72px;
    margin-bottom: 20px;
    opacity: 0.6;
    animation: float 3s ease-in-out infinite;
  }

  p {
    font-size: 16px;
    font-weight: 500;
  }
}

@keyframes float {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-12px);
  }
}

.contact-selector-dialog {
  :deep(.el-dialog) {
    border-radius: 20px;
    box-shadow: 0 24px 64px rgba(0, 0, 0, 0.15);
  }

  :deep(.el-dialog__header) {
    border-bottom: 1px solid #e8e9ec;
    padding: 24px;
  }

  :deep(.el-dialog__title) {
    font-size: 18px;
    font-weight: 700;
  }

  :deep(.el-dialog__body) {
    padding: 24px;
  }

  .selector-list {
    max-height: 420px;
    overflow-y: auto;
    padding: 4px;

    &::-webkit-scrollbar {
      width: 6px;
    }

    &::-webkit-scrollbar-thumb {
      background: #d1d5db;
      border-radius: 3px;
    }

    .selector-item {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 14px;
      border-radius: 12px;
      cursor: pointer;
      transition: all 0.25s;

      &:hover {
        background: linear-gradient(135deg, rgba(102, 126, 234, 0.08) 0%, rgba(118, 75, 162, 0.08) 100%);
        transform: translateX(4px);
      }

      .info {
        flex: 1;

        .name {
          font-size: 15px;
          font-weight: 600;
          color: #1f2937;
          margin-bottom: 2px;
        }

        .meta {
          font-size: 13px;
          color: #6b7280;
        }
      }
    }
  }
}

.mb-16 {
  margin-bottom: 16px;
}
</style>
