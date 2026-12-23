<template>
  <div class="contacts-page">
    <!-- Header -->
    <div class="page-header">
      <div class="header-left">
        <h2 class="title">{{ isStudent ? '消息中心' : '联系人管理' }}</h2>
        <span class="subtitle">{{ isStudent ? '与老师和同学交流，及时获取学习通知' : `共 ${filteredContacts.length} 位联系人` }}</span>
      </div>
      <div class="header-stats" v-if="isStudent">
        <div class="stat-item">
          <span class="val">{{ friends.length }}</span>
          <span class="lab">好友</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="val">{{ unreadNotifications }}</span>
          <span class="lab">未读</span>
        </div>
      </div>
      <div class="header-actions" v-if="!isStudent">
        <el-button type="primary" :icon="Search" @click="showSearchDialog = true">搜索好友</el-button>
      </div>
    </div>

    <div class="main-layout">
      <!-- Left: Contacts / Chat List -->
      <div class="left-sidebar">
        <!-- Student: Tabs for Chat/Friends/Notifications -->
        <template v-if="isStudent">
          <div class="sidebar-tabs">
            <div class="tab-item" :class="{ active: leftTab === 'chat' }" @click="leftTab = 'chat'">
              <span class="tab-icon">💬</span>
              <span class="tab-label">聊天</span>
              <span v-if="chatContacts.length" class="tab-count">{{ chatContacts.length }}</span>
            </div>
            <div class="tab-item" :class="{ active: leftTab === 'friends' }" @click="leftTab = 'friends'">
              <span class="tab-icon">👥</span>
              <span class="tab-label">好友</span>
              <span v-if="friends.length" class="tab-count">{{ friends.length }}</span>
            </div>
            <div class="tab-item" :class="{ active: leftTab === 'notifications' }" @click="leftTab = 'notifications'">
              <span class="tab-icon">🔔</span>
              <span class="tab-label">通知</span>
              <span v-if="unreadNotifications > 0" class="tab-badge">{{ unreadNotifications }}</span>
            </div>
          </div>

          <!-- Chat List -->
          <div v-show="leftTab === 'chat'" class="list-content">
            <div class="search-bar">
              <el-input v-model="chatSearchQuery" placeholder="搜索聊天..." :prefix-icon="Search" clearable />
            </div>
            <div class="contacts-list">
              <div
                v-for="contact in filteredChatContacts"
                :key="contact.id"
                class="contact-item"
                :class="{ active: activeContactId === contact.id }"
              >
                <div class="contact-main" @click="selectChatContact(contact)">
                  <el-badge :value="contact.unreadCount" :hidden="!contact.unreadCount">
                    <el-avatar :size="44" :src="contact.avatar">{{ contact.name?.charAt(0) }}</el-avatar>
                  </el-badge>
                  <div class="contact-info">
                    <div class="name">{{ contact.name }}</div>
                    <div class="last-msg">{{ contact.lastMessage || '开始聊天吧...' }}</div>
                  </div>
                  <div class="contact-meta">
                    <div class="time">{{ formatTime(contact.lastTime) }}</div>
                  </div>
                </div>
                <div class="contact-actions">
                  <el-button :icon="Delete" circle size="small" @click.stop="deleteChatContact(contact)" title="删除聊天" class="delete-btn" />
                </div>
              </div>
              <el-empty v-if="chatContacts.length === 0" description="暂无聊天" :image-size="60" />
            </div>
          </div>

          <!-- Friends List -->
          <div v-show="leftTab === 'friends'" class="list-content">
            <div class="search-bar">
              <el-input v-model="friendSearchQuery" placeholder="搜索好友..." :prefix-icon="Search" clearable />
            </div>
            <div class="contacts-list">
              <div
                v-for="friend in filteredFriends"
                :key="friend.id"
                class="contact-item"
                :class="{ active: activeContactId === friend.id }"
                @click="startChat(friend)"
              >
                <el-avatar :size="44" :src="friend.avatar">{{ friend.name?.charAt(0) }}</el-avatar>
                <div class="contact-info">
                  <div class="name">{{ friend.name }}</div>
                  <div class="last-msg">{{ friend.role === 'teacher' ? '👨‍🏫 导师' : '👨‍🎓 学友' }}</div>
                </div>
                <div class="contact-actions">
                  <el-button type="primary" :icon="ChatDotRound" circle size="small" @click.stop="startChat(friend)" title="聊天" />
                </div>
              </div>
              <el-empty v-if="friends.length === 0" description="暂无好友，去添加吧" :image-size="60">
                <el-button type="primary" size="small" @click="showSearchDialog = true">去添加好友</el-button>
              </el-empty>
            </div>
          </div>

          <!-- Notifications List -->
          <div v-show="leftTab === 'notifications'" class="list-content">
            <div class="notification-tabs">
              <div class="mini-tab" :class="{ active: notificationTab === 'all' }" @click="notificationTab = 'all'">全部</div>
              <div class="mini-tab" :class="{ active: notificationTab === 'unread' }" @click="notificationTab = 'unread'">未读</div>
            </div>
            <div class="contacts-list">
              <div
                v-for="notif in filteredNotifications"
                :key="notif.id"
                class="contact-item"
                :class="{ unread: !notif.isRead, active: selectedNotification?.id === notif.id }"
                @click="selectNotification(notif)"
              >
                <div class="notif-icon" :class="notif.type">{{ getNotifIcon(notif.type) }}</div>
                <div class="contact-info">
                  <div class="name">{{ notif.title }}</div>
                  <div class="last-msg">{{ notif.summary }}</div>
                </div>
                <div class="contact-meta">
                  <div class="time">{{ formatTime(notif.createdAt) }}</div>
                  <div v-if="!notif.isRead" class="unread-dot"></div>
                </div>
              </div>
              <el-empty v-if="notifications.length === 0" description="暂无通知" :image-size="60" />
            </div>
          </div>
        </template>

        <!-- Teacher: Contact List -->
        <template v-else>
          <div class="search-bar">
            <el-input v-model="searchQuery" placeholder="搜索姓名、班级..." :prefix-icon="Search" clearable @input="handleSearch" />
          </div>
          <div class="sidebar-tabs">
            <div class="tab-item" :class="{ active: activeTab === 'all' }" @click="activeTab = 'all'">全部</div>
            <div class="tab-item" :class="{ active: activeTab === 'student' }" @click="activeTab = 'student'">学生</div>
            <div class="tab-item" :class="{ active: activeTab === 'teacher' }" @click="activeTab = 'teacher'">教师</div>
            <div class="tab-item" :class="{ active: activeTab === 'friends' }" @click="activeTab = 'friends'">
              好友
              <span v-if="friendCount" class="tab-count">{{ friendCount }}</span>
            </div>
          </div>
          <div class="contacts-list">
            <div
              v-for="contact in filteredContacts"
              :key="contact.id"
              class="contact-item"
              :class="{ active: selectedContact?.id === contact.id }"
              @click="selectContact(contact)"
            >
              <el-avatar :size="40" :src="contact.avatar">{{ contact.name?.charAt(0) }}</el-avatar>
              <div class="contact-info">
                <div class="name-row">
                  <span class="name">{{ contact.name }}</span>
                  <el-tag v-if="contact.isMyStudent" size="small" type="success" round>我的学生</el-tag>
                  <el-tag v-else-if="contact.isFriend" size="small" type="info" round>好友</el-tag>
                  <el-tag v-else-if="pendingRequests.has(Number(contact.userId))" size="small" type="warning" round>待验证</el-tag>
                </div>
                <div class="last-msg">{{ contact.group }}</div>
              </div>
            </div>
            <el-empty v-if="filteredContacts.length === 0" description="暂无联系人" :image-size="60" />
          </div>
        </template>
      </div>

      <!-- Right: Chat Area (Student) / Contact Detail (Teacher) -->
      <div class="right-panel">
        <!-- Student Chat Area -->
        <template v-if="isStudent">
          <template v-if="activeChatContact">
            <!-- Chat Header -->
            <div class="chat-header">
              <div class="header-left">
                <el-avatar :size="40" :src="activeChatContact.avatar">{{ activeChatContact.name?.charAt(0) }}</el-avatar>
                <div class="contact-detail">
                  <div class="name">{{ activeChatContact.name }}</div>
                  <div class="role">{{ activeChatContact.role === 'teacher' ? '👨‍🏫 导师' : '👨‍🎓 学友' }}</div>
                </div>
              </div>
              <div class="header-right">
                <el-button :icon="Phone" circle size="small" title="语音通话" />
                <el-button :icon="VideoCamera" circle size="small" title="视频通话" />
                <el-button :icon="More" circle size="small" />
              </div>
            </div>

            <!-- Messages -->
            <div class="messages-container" ref="messagesContainer">
              <div v-if="isLoading" class="loading-indicator">
                <el-icon class="is-loading"><Loading /></el-icon>
                <span>加载中...</span>
              </div>
              <div
                v-for="msg in chatMessages"
                :key="msg.id"
                class="message-item"
                :class="{ 'is-mine': msg.isMine }"
              >
                <el-avatar :size="32" :src="msg.isMine ? currentUserAvatar : activeChatContact.avatar">
                  {{ msg.isMine ? '我' : activeChatContact.name?.charAt(0) }}
                </el-avatar>
                <div class="message-content">
                  <div class="message-meta">
                    <span class="sender">{{ msg.isMine ? '我' : activeChatContact.name }}</span>
                    <span class="time">{{ formatMsgTime(msg.createdAt) }}</span>
                  </div>
                  <div class="message-bubble">{{ msg.content }}</div>
                </div>
              </div>
            </div>

            <!-- Input -->
            <div class="chat-input">
              <div class="input-toolbar">
                <el-button :icon="PictureRounded" text title="图片" />
                <el-button :icon="Paperclip" text title="文件" />
              </div>
              <div class="input-row">
                <el-input
                  v-model="inputMessage"
                  type="textarea"
                  :rows="2"
                  placeholder="输入消息..."
                  :maxlength="500"
                  show-word-limit
                  @keydown.enter.exact.prevent="sendMessage"
                />
                <el-button type="primary" :icon="Promotion" :loading="isSending" :disabled="!inputMessage.trim()" @click="sendMessage" />
              </div>
            </div>
          </template>

          <!-- Notification Detail -->
          <template v-else-if="selectedNotification">
            <div class="notification-detail">
              <div class="detail-header">
                <el-button :icon="ArrowLeft" circle size="small" @click="selectedNotification = null" />
                <span>消息详情</span>
              </div>
              <div class="detail-body">
                <div class="sender-info">
                  <div class="notif-icon large" :class="selectedNotification.type">{{ getNotifIcon(selectedNotification.type) }}</div>
                  <div class="sender-text">
                    <div class="sender-name">{{ selectedNotification.title }}</div>
                    <div class="sender-time">{{ formatTime(selectedNotification.createdAt) }}</div>
                  </div>
                </div>
                <div class="content-box">
                  <div class="content-text">{{ selectedNotification.content }}</div>
                </div>
                <!-- Action buttons based on notification type -->
                <div class="detail-actions">
                  <el-button v-if="selectedNotification.type === 'NEW_HOMEWORK'" type="primary" @click="goToHomework">去写作业</el-button>
                  <el-button v-if="selectedNotification.type === 'HOMEWORK_SUBMITTED'" type="primary" @click="goToGrade">查看成绩</el-button>
                  <el-button v-if="selectedNotification.type === 'ANNOUNCEMENT'" type="primary" @click="goToAnnouncement">查看公告</el-button>
                  <el-button v-if="selectedNotification.type === 'FRIEND_ACCEPTED'" type="success" @click="goToChat">开始聊天</el-button>
                </div>
              </div>
            </div>
          </template>

          <!-- Empty State -->
          <template v-else>
            <div class="empty-chat">
              <div class="empty-icon">💬</div>
              <div class="empty-text">选择聊天或查看通知</div>
            </div>
          </template>
        </template>

        <!-- Teacher Contact Detail -->
        <template v-else-if="selectedContact">
          <div class="profile-header">
            <div class="profile-bg"></div>
            <div class="profile-main">
              <el-avatar :size="80" :src="selectedContact.avatar" class="profile-avatar" />
              <div class="profile-info">
                <h1 class="name">{{ selectedContact.name }}</h1>
                <p class="group">{{ selectedContact.group }} · {{ selectedContact.role }}</p>
                <div class="tags">
                  <el-tag v-for="tag in selectedContact.tags" :key="tag" class="mr-8">{{ tag }}</el-tag>
                </div>
              </div>
              <div class="profile-actions">
                <template v-if="selectedContact.isFriend">
                  <el-button type="danger" :icon="Delete" :loading="deletingFriend" @click="confirmDeleteFriend">删除好友</el-button>
                </template>
                <template v-else-if="pendingRequests.has(Number(selectedContact.userId))">
                  <el-button type="info" :icon="Check" disabled>已发送请求</el-button>
                </template>
                <template v-else>
                  <el-button type="primary" :icon="Plus" :loading="sendingRequest" @click="sendFriendRequest">加为好友</el-button>
                </template>
                <el-button :icon="Share" @click="handleShare">分享讲义</el-button>
                <el-button :icon="More" circle />
              </div>
            </div>
          </div>
        </template>

        <!-- Empty Teacher State -->
        <template v-else>
          <div class="empty-profile">
            <div class="empty-icon">👤</div>
            <div class="empty-text">选择联系人查看详情</div>
          </div>
        </template>
      </div>
    </div>

    <!-- Search Dialog -->
    <el-dialog v-model="showSearchDialog" title="搜索联系人" width="500px" destroy-on-close>
      <el-input v-model="searchKeyword" placeholder="输入姓名搜索..." :prefix-icon="Search" @input="handleSearchDialog" class="mb-16" />
      <div v-if="searchResults.length > 0" class="search-results">
        <div v-for="person in searchResults" :key="person.id" class="search-item" @click="openAddFriendDialog(person)">
          <el-avatar :size="40" :src="person.avatar">{{ person.name?.charAt(0) }}</el-avatar>
          <div class="info">
            <div class="name">{{ person.name }}</div>
            <div class="meta">{{ person.role }} · {{ person.group || person.department }}</div>
          </div>
          <el-button type="primary" :icon="Plus" circle size="small" />
        </div>
      </div>
      <el-empty v-else-if="searchKeyword && !isSearching" description="未找到相关用户" :image-size="60" />
      <el-empty v-else-if="isSearching" description="搜索中..." :image-size="60" />
    </el-dialog>

    <!-- Add Friend Dialog -->
    <el-dialog v-model="showAddFriendDialog" title="发送好友申请" width="400px" destroy-on-close>
      <div v-if="selectedPersonForAdd" class="add-friend-info">
        <el-avatar :size="48" :src="selectedPersonForAdd.avatar">{{ selectedPersonForAdd.name?.charAt(0) }}</el-avatar>
        <div>
          <div class="name">{{ selectedPersonForAdd.name }}</div>
          <div class="meta">{{ selectedPersonForAdd.role }} · {{ selectedPersonForAdd.group || selectedPersonForAdd.department }}</div>
        </div>
      </div>
      <el-form label-position="top">
        <el-form-item v-if="isStudent" label="您的姓名">
          <el-input v-model="friendRequestForm.senderName" placeholder="请输入您的姓名" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item label="验证信息">
          <el-input v-model="friendRequestForm.remark" type="textarea" :rows="3" placeholder="请输入验证信息（选填）" maxlength="50" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddFriendDialog = false">取消</el-button>
        <el-button type="primary" :loading="isSending" @click="submitAddFriend">发送申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Search, ChatDotRound, Plus, Delete, Share, More, Check, Phone, VideoCamera, Promotion, PictureRounded, Paperclip, ArrowLeft, Loading } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as ContactsAPI from '@/api/contacts'
import * as FriendshipAPI from '@/api/friendship'
import * as ChatAPI from '@/api/chat'
import { useMessageStore } from '@/stores/message'
import { getRole, getUser } from '@/utils/request'

interface Contact {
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

interface ChatContact {
  id: number | string
  userId: number
  name: string
  avatar?: string
  role?: string
  lastMessage?: string
  lastTime?: string
  unreadCount?: number
}

interface ChatMessage {
  id: number
  content: string
  createdAt?: string
  isMine?: boolean
}

interface Notification {
  id: number
  type: string
  title: string
  content: string
  summary?: string
  isRead?: boolean
  createdAt?: string
}

const router = useRouter()
const messageStore = useMessageStore()
const userRole = getRole()
const currentUser = getUser()
const currentUserAvatar = computed(() => currentUser?.avatar || '')
const isStudent = computed(() => userRole === 'student')

// Left panel state
const leftTab = ref('chat')
const chatSearchQuery = ref('')
const friendSearchQuery = ref('')
const notificationTab = ref('all')
const activeContactId = ref<number | null>(null)
const selectedNotification = ref<Notification | null>(null)

// Teacher state
const activeTab = ref('all')
const searchQuery = ref('')

// Chat state
const chatContacts = ref<ChatContact[]>([])
const chatMessages = ref<ChatMessage[]>([])
const inputMessage = ref('')
const isLoading = ref(false)
const isSending = ref(false)
const messagesContainer = ref<HTMLElement>()

// Contacts state
const contacts = ref<Contact[]>([])
const friends = ref<Contact[]>([])
const pendingRequests = ref<Map<number, string>>(new Map())
const selectedContact = ref<Contact | null>(null)
const sendingRequest = ref(false)
const deletingFriend = ref(false)

// Search state
const showSearchDialog = ref(false)
const searchKeyword = ref('')
const searchResults = ref<Contact[]>([])
const isSearching = ref(false)
const showAddFriendDialog = ref(false)
const selectedPersonForAdd = ref<Contact | null>(null)
const friendRequestForm = ref({ senderName: '', remark: '' })

// Notifications
const notifications = computed(() => messageStore.messages as Notification[])
const unreadNotifications = computed(() => messageStore.unreadCount)

// Computed
const activeChatContact = computed(() => {
  return chatContacts.value.find(c => c.id === activeContactId.value)
})

const filteredChatContacts = computed(() => {
  if (!chatSearchQuery.value) return chatContacts.value
  const q = chatSearchQuery.value.toLowerCase()
  return chatContacts.value.filter(c => (c.name || '').toLowerCase().includes(q))
})

const filteredFriends = computed(() => {
  if (!friendSearchQuery.value) return friends.value
  const q = friendSearchQuery.value.toLowerCase()
  return friends.value.filter(c => (c.name || '').toLowerCase().includes(q))
})

const filteredNotifications = computed(() => {
  let list = notifications.value
  if (notificationTab.value === 'unread') {
    list = list.filter(n => !n.isRead)
  }
  return list
})

const filteredContacts = computed(() => {
  let list = contacts.value
  if (activeTab.value === 'student') list = list.filter(c => c.role === '学生')
  else if (activeTab.value === 'teacher') list = list.filter(c => c.role === '教师')
  else if (activeTab.value === 'friends') list = list.filter(c => c.isFriend)
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    list = list.filter(c => (c.name || '').toLowerCase().includes(q) || (c.group || '').toLowerCase().includes(q))
  }
  return list
})

const friendCount = computed(() => contacts.value.filter(c => c.isFriend).length)

// Lifecycle
onMounted(() => {
  if (isStudent.value) {
    loadChatContacts()
    messageStore.fetchNotifications()
  } else {
    fetchContacts()
  }
  fetchPendingRequests()

  // Listen for events
  window.addEventListener('friend-deleted', handleFriendDeleted as EventListener)
  window.addEventListener('friend-accepted', handleFriendAccepted as EventListener)
  window.addEventListener('friend-rejected', handleFriendRejected as EventListener)
  window.addEventListener('ws-notification', handleWsNotification as EventListener)
})

onUnmounted(() => {
  window.removeEventListener('friend-deleted', handleFriendDeleted as EventListener)
  window.removeEventListener('friend-accepted', handleFriendAccepted as EventListener)
  window.removeEventListener('friend-rejected', handleFriendRejected as EventListener)
  window.removeEventListener('ws-notification', handleWsNotification as EventListener)
})

function handleFriendDeleted(event: CustomEvent) {
  const { friendId } = event.detail
  contacts.value = contacts.value.filter(c => c.userId !== friendId)
  friends.value = friends.value.filter(c => c.userId !== friendId)
  chatContacts.value = chatContacts.value.filter(c => c.userId !== friendId)
  if (selectedContact.value?.userId === friendId) {
    selectedContact.value = null
    activeContactId.value = null
  }
}

function handleFriendAccepted(event: CustomEvent) {
  const { friendId } = event.detail

  console.log('[Contacts] Friend accepted:', friendId)
  // Refresh contacts and friends list
  if (isStudent.value) {
    loadChatContacts()
  } else {
    fetchContacts()
  }
  fetchPendingRequests()
}

function handleFriendRejected(event: CustomEvent) {
  const { friendId } = event.detail
  console.log('[Contacts] Friend rejected:', friendId)
  // Remove from friends list and refresh contacts
  friends.value = friends.value.filter(c => c.userId !== friendId)
  if (selectedContact.value?.userId === friendId) {
    selectedContact.value = null
    activeContactId.value = null
  }
  // Refresh contacts list
  if (isStudent.value) {
    loadChatContacts()
  } else {
    fetchContacts()
  }
}

function handleWsNotification(event: CustomEvent) {
  const notification = event.detail
  console.log('[Contacts] WS notification received:', notification.type)

  if (notification.type === 'CHAT_MESSAGE') {
    // Update chat list when new message arrives
    if (notification.senderId && notification.senderId !== currentUser?.id) {
      loadChatContacts()
      // If chatting with this person, reload messages
      if (activeContactId.value === notification.senderId) {
        loadMessages()
      }
    }
  } else if (notification.type === 'FRIEND_REQUEST' || notification.type === 'FRIEND_ACCEPTED') {
    // Refresh notifications and contacts
    messageStore.fetchNotifications()
    fetchContacts()
    fetchPendingRequests()
  }
}

// Chat functions
async function loadChatContacts() {
  try {
    const res = await ChatAPI.getConversations() as any
    const conversations = res.list || []
    chatContacts.value = conversations.map((c: any) => ({
      id: c.partnerId || c.senderId || c.receiverId,
      userId: c.partnerId || c.senderId || c.receiverId,
      name: c.partnerName || '未知',
      avatar: c.partnerAvatar || '',
      lastMessage: c.content,
      lastTime: c.createdAt,
      unreadCount: c.unreadCount || 0
    }))
  } catch (error) {
    console.error('加载聊天列表失败:', error)
  }
}

function selectChatContact(contact: ChatContact) {
  activeContactId.value = contact.id as number
  selectedNotification.value = null
  // Mark messages as read
  markChatAsRead(contact.id as number)
  loadMessages()
}

async function markChatAsRead(contactId: number) {
  try {
    await ChatAPI.markConversationAsRead(contactId)
    // Update local unread count
    const contact = chatContacts.value.find(c => c.id === contactId)
    if (contact) {
      contact.unreadCount = 0
    }
  } catch (error) {
    console.error('标记已读失败:', error)
  }
}

async function deleteChatContact(contact: ChatContact) {
  try {
    await ElMessageBox.confirm(`确定要删除与 ${contact.name} 的聊天记录吗？`, '删除确认', { type: 'warning' })
    // Clear messages and remove from list
    chatMessages.value = []
    chatContacts.value = chatContacts.value.filter(c => c.id !== contact.id)
    if (activeContactId.value === contact.id) {
      activeContactId.value = null
    }
    ElMessage.success('聊天记录已删除')
  } catch {}
}

async function loadMessages() {
  if (!activeContactId.value) return
  isLoading.value = true
  try {
    const res = await ChatAPI.getChatMessages(activeContactId.value)
    const data = res as { list: any[] }
    chatMessages.value = (data.list || []).map((m: any) => ({
      ...m,
      isMine: m.senderId === currentUser?.id
    }))
    scrollToBottom()
  } catch (error) {
    console.error('加载消息失败:', error)
  } finally {
    isLoading.value = false
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || !activeContactId.value) return
  const content = inputMessage.value.trim()
  const receiverId = activeContactId.value
  const receiverName = activeChatContact.value?.name || ''
  isSending.value = true
  try {
    await ChatAPI.sendMessage({
      receiverId,
      receiverUsername: receiverName,
      content
    })
    inputMessage.value = ''

    // Immediately add message to local list
    const newMessage: ChatMessage = {
      id: Date.now(),
      content,
      createdAt: new Date().toISOString(),
      isMine: true
    }
    chatMessages.value.push(newMessage)
    scrollToBottom()

    // Update chat list
    const contact = chatContacts.value.find(c => c.id === receiverId)
    if (contact) {
      contact.lastMessage = content
      contact.lastTime = new Date().toISOString()
      // Move to top
      chatContacts.value = chatContacts.value.filter(c => c.id !== receiverId)
      chatContacts.value.unshift(contact)
    }
  } catch (error) {
    console.error('发送失败:', error)
    ElMessage.error('发送失败')
  } finally {
    isSending.value = false
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

function startChat(friend: Contact) {
  if (!friend.userId) return
  activeContactId.value = friend.userId
  leftTab.value = 'chat'
  selectedNotification.value = null
  loadMessages()
}

// Notification functions
function selectNotification(notif: Notification) {
  selectedNotification.value = notif
  activeContactId.value = null
  if (!notif.isRead) {
    messageStore.markMessageAsRead(notif.id)
  }
}

function getNotifIcon(type: string): string {
  const icons: Record<string, string> = {
    'HOMEWORK_SUBMITTED': '📝',
    'GRADE_PUBLISHED': '✅',
    'NEW_HOMEWORK': '📋',
    'ANNOUNCEMENT': '📢',
    'FRIEND_REQUEST': '👋',
    'FRIEND_ACCEPTED': '🤝',
    'CHAT_MESSAGE': '💬'
  }
  return icons[type] || '📌'
}

function goToHomework() {
  router.push('/student/homework')
}

function goToGrade() {
  router.push('/student/homework')
}

function goToAnnouncement() {
  ElMessage.info('查看公告功能开发中')
}

function goToChat() {
  leftTab.value = 'chat'
  selectedNotification.value = null
}

// Contact functions
async function fetchContacts() {
  try {
    const res = await ContactsAPI.getContacts()
    contacts.value = (res as unknown as Contact[]) || []
    friends.value = contacts.value.filter(c => c.isFriend)
  } catch (error) {
    console.error('获取联系人失败:', error)
  }
}

async function fetchPendingRequests() {
  try {
    const res = await FriendshipAPI.getPendingRequests()
    const data = res as { list: { userId: number }[] }
    if (data.list) {
      pendingRequests.value = new Map(data.list.map((r: any) => [r.userId, 'pending']))
    }
  } catch (error) {
    console.error('获取待处理请求失败:', error)
  }
}

function selectContact(contact: Contact) {
  selectedContact.value = contact
}

function handleShare() {
  router.push('/share')
}

// Search functions
let searchTimer: ReturnType<typeof setTimeout> | null = null

function handleSearchDialog() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    if (searchKeyword.value.trim()) {
      performSearch(searchKeyword.value)
    } else {
      searchResults.value = []
    }
  }, 300)
}

function handleSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    if (searchQuery.value.trim()) {
      performSearch(searchQuery.value)
    } else {
      searchResults.value = []
    }
  }, 300)
}

async function performSearch(keyword: string) {
  isSearching.value = true
  try {
    const res = await ContactsAPI.getAllContacts()
    const data = res as any
    const allContacts = Array.isArray(res) ? res : (data?.data || data?.list || [])
    const q = keyword.toLowerCase()
    searchResults.value = allContacts.filter((c: any) => 
      (c.name || '').toLowerCase().includes(q) || 
      (c.group || '').toLowerCase().includes(q)
    )
  } catch (error) {
    console.error('搜索失败:', error)
    searchResults.value = []
  } finally {
    isSearching.value = false
  }
}

function openAddFriendDialog(person: Contact) {
  selectedPersonForAdd.value = person
  friendRequestForm.value.senderName = ''
  friendRequestForm.value.remark = ''
  showAddFriendDialog.value = true
  showSearchDialog.value = false
}

async function submitAddFriend() {
  if (!selectedPersonForAdd.value?.userId) return
  isSending.value = true
  try {
    await FriendshipAPI.sendFriendRequest({
      friendId: selectedPersonForAdd.value.userId,
      senderName: isStudent.value ? (friendRequestForm.value.senderName || undefined) : undefined,
      remark: friendRequestForm.value.remark || undefined
    })
    ElMessage.success('好友申请已发送')
    pendingRequests.value.set(selectedPersonForAdd.value.userId, 'pending')
    showAddFriendDialog.value = false
  } catch (error: any) {
    ElMessage.error(error?.message || '发送失败')
  } finally {
    isSending.value = false
  }
}

async function sendFriendRequest() {
  if (!selectedContact.value?.userId) return
  sendingRequest.value = true
  try {
    await FriendshipAPI.sendFriendRequest({ friendId: selectedContact.value.userId })
    ElMessage.success('好友申请已发送')
    pendingRequests.value.set(selectedContact.value.userId, 'pending')
  } catch (error: any) {
    ElMessage.error(error?.message || '发送失败')
  } finally {
    sendingRequest.value = false
  }
}

async function confirmDeleteFriend() {
  if (!selectedContact.value?.userId) return
  try {
    await ElMessageBox.confirm(`确定要删除好友 ${selectedContact.value.name} 吗？`, '删除确认', { type: 'warning' })
    await deleteFriend(selectedContact.value.userId)
  } catch {}
}

async function deleteFriend(friendId?: number) {
  if (!friendId) return
  deletingFriend.value = true
  try {
    const token = localStorage.getItem('auth_token') || ''
    await fetch(`/api/friendships/${friendId}`, {
      method: 'DELETE',
      headers: { 'Authorization': `Bearer ${token}` }
    })
    ElMessage.success('已删除好友')
    contacts.value = contacts.value.filter(c => c.userId !== friendId)
    friends.value = friends.value.filter(c => c.userId !== friendId)
    if (selectedContact.value?.userId === friendId) {
      selectedContact.value = null
    }
    window.dispatchEvent(new CustomEvent('friend-deleted', { detail: { friendId } }))
  } catch (error: any) {
    ElMessage.error(error?.message || '删除失败')
  } finally {
    deletingFriend.value = false
  }
}

// Time formatting
function formatTime(time?: string): string {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const isToday = date.toDateString() === now.toDateString()
  if (isToday) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

function formatMsgTime(time?: string): string {
  if (!time) return ''
  return new Date(time).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped lang="scss">
.contacts-page {
  min-height: calc(100vh - 120px);
  background: #fff;
  border-radius: 12px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #f0f0f0;

  .header-left {
    .title { margin: 0; font-size: 20px; font-weight: 600; }
    .subtitle { font-size: 14px; color: #909399; margin-left: 12px; }
  }

  .header-stats {
    display: flex;
    align-items: center;
    gap: 24px;

    .stat-item {
      text-align: center;
      .val { font-size: 24px; font-weight: 600; display: block; }
      .lab { font-size: 12px; color: #909399; }
    }

    .stat-divider { width: 1px; height: 40px; background: #e4e7ed; }
  }
}

.main-layout {
  display: flex;
  min-height: calc(100vh - 200px);
}

.left-sidebar {
  width: 320px;
  border-right: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
}

.sidebar-tabs {
  display: flex;
  padding: 12px;
  gap: 8px;
  border-bottom: 1px solid #f0f0f0;

  .tab-item {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 8px 16px;
    border-radius: 20px;
    cursor: pointer;
    font-size: 14px;
    transition: all 0.2s;

    &:hover { background: #f5f7fa; }
    &.active { background: #409eff; color: #fff; }

    .tab-icon { font-size: 16px; }
    .tab-count { background: #f56c6c; color: #fff; padding: 2px 6px; border-radius: 10px; font-size: 11px; }
    .tab-badge { background: #f56c6c; color: #fff; padding: 2px 6px; border-radius: 10px; font-size: 11px; }
  }
}

.notification-tabs {
  display: flex;
  padding: 8px 12px;
  gap: 8px;

  .mini-tab {
    padding: 4px 12px;
    border-radius: 12px;
    font-size: 12px;
    cursor: pointer;

    &.active { background: #409eff; color: #fff; }
  }
}

.list-content { flex: 1; display: flex; flex-direction: column; overflow: hidden; }

.search-bar { padding: 12px; }

.contacts-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 8px 12px;
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;
  margin-bottom: 4px;
  transition: background 0.2s;

  &:hover { background: #f5f7fa; }
  &.active { background: #ecf5ff; }

  .contact-info {
    flex: 1;
    min-width: 0;

    .name-row { display: flex; align-items: center; gap: 6px; }
    .name { font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .last-msg { font-size: 12px; color: #909399; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  }

  .contact-meta {
    text-align: right;
    .time { font-size: 11px; color: #909399; }
  }

  &.unread { background: #f0f9eb; }
  .unread-dot { width: 8px; height: 8px; background: #f56c6c; border-radius: 50%; margin-top: 4px; }
}

.notif-icon {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  font-size: 18px;

  &.large { width: 48px; height: 48px; font-size: 24px; }
  &.HOMEWORK_SUBMITTED { background: #e3f2fd; }
  &.GRADE_PUBLISHED { background: #e8f5e9; }
  &.NEW_HOMEWORK { background: #fff3e0; }
  &.ANNOUNCEMENT { background: #fce4ec; }
  &.FRIEND_REQUEST { background: #e3f2fd; }
  &.FRIEND_ACCEPTED { background: #e8f5e9; }
  &.CHAT_MESSAGE { background: #e3f2fd; }
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  border-bottom: 1px solid #f0f0f0;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;

    .contact-detail {
      .name { font-weight: 600; }
      .role { font-size: 12px; color: #909399; }
    }
  }

  .header-right { display: flex; gap: 8px; }
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;

  &.is-mine { flex-direction: row-reverse; }

  .message-content {
    max-width: 70%;

    .message-meta {
      margin-bottom: 4px;
      font-size: 12px;
      color: #909399;

      .sender { margin-right: 8px; }
    }

    .message-bubble {
      padding: 12px 16px;
      background: #f5f7fa;
      border-radius: 12px;
      line-height: 1.5;
    }
  }

  &.is-mine .message-bubble { background: #409eff; color: #fff; }
}

.chat-input {
  padding: 16px;
  border-top: 1px solid #f0f0f0;

  .input-toolbar { margin-bottom: 8px; }

  .input-row {
    display: flex;
    gap: 12px;

    .el-input { flex: 1; }
  }
}

.notification-detail {
  .detail-header {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px 24px;
    border-bottom: 1px solid #f0f0f0;
  }

  .detail-body { padding: 24px; }

  .sender-info {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-bottom: 20px;

    .sender-text {
      .sender-name { font-weight: 600; font-size: 16px; }
      .sender-time { font-size: 12px; color: #909399; }
    }
  }

  .content-box {
    padding: 20px;
    background: #fafafa;
    border-radius: 12px;
    .content-text { line-height: 1.6; }
  }
}

.profile-header {
  .profile-bg {
    height: 100px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  }

  .profile-main {
    padding: 0 24px 24px;
    background: #fff;
    margin: -50px 24px 0;
    border-radius: 12px;
    box-shadow: 0 2px 12px rgba(0,0,0,0.1);
  }

  .profile-avatar { margin-top: -50px; border: 4px solid #fff; }

  .profile-info {
    padding: 16px 0;
    border-bottom: 1px solid #f0f0f0;

    .name { margin: 0; font-size: 24px; font-weight: 600; }
    .group { color: #909399; margin: 8px 0; }
  }

  .profile-actions {
    display: flex;
    gap: 12px;
    padding-top: 16px;
  }
}

.search-results {
  max-height: 300px;
  overflow-y: auto;
}

.search-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;

  &:hover { background: #f5f7fa; }

  .info {
    flex: 1;
    .name { font-weight: 500; }
    .meta { font-size: 12px; color: #909399; }
  }
}

.add-friend-info {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 16px;

  .name { font-weight: 600; }
  .meta { font-size: 13px; color: #909399; }
}

.empty-chat, .empty-profile {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;

  .empty-icon { font-size: 64px; margin-bottom: 16px; }
}

.loading-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  color: #909399;
}

.mb-16 { margin-bottom: 16px; }
.mr-8 { margin-right: 8px; }
</style>
