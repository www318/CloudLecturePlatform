<template>
  <div class="message-center-formal">
    <!-- Header -->
    <div class="page-header-formal">
      <div class="header-left">
        <h1 class="page-title">
          <el-icon size="24"><Bell /></el-icon>
          消息中心
        </h1>
        <span class="header-divider">|</span>
        <span class="unread-info">
          未读消息 <strong>{{ unreadCount }}</strong> 条
        </span>
      </div>
      <div class="header-actions">
        <el-button type="primary" plain @click="showAddFriendDialog = true">
          <el-icon><UserFilled /></el-icon>
          <span>添加好友</span>
        </el-button>
        <el-button type="primary" :disabled="unreadCount === 0" @click="markAllAsRead">
          <el-icon><Check /></el-icon>
          <span>全部已读</span>
        </el-button>
      </div>
    </div>

    <div class="content-layout">
      <!-- 左侧：消息列表 -->
      <div class="list-panel">
        <div class="search-box">
          <el-input
            v-model="searchQuery"
            placeholder="搜索消息..."
            :prefix-icon="Search"
            clearable
          />
        </div>

        <div class="tab-nav">
          <div
            v-for="tab in tabs"
            :key="tab.key"
            class="tab-item"
            :class="{ active: activeTab === tab.key }"
            @click="activeTab = tab.key"
          >
            {{ tab.label }}
          </div>
        </div>

        <el-scrollbar class="list-content">
          <!-- 联系人列表 -->
          <template v-if="activeTab === 'contacts'">
            <div
              v-for="friend in filteredFriends"
              :key="friend.userId"
              class="list-item"
              :class="{ active: selectedFriend?.userId === friend.userId }"
              @click="selectFriend(friend)"
            >
              <el-avatar :size="44" :src="friend.avatar">{{ friend.name?.charAt(0) }}</el-avatar>
              <div class="item-info">
                <div class="item-name">{{ friend.name }}</div>
                <div class="item-desc">{{ friend.group }}</div>
              </div>
            </div>
            <el-empty v-if="filteredFriends.length === 0" description="暂无联系人" :image-size="60" />
          </template>

          <!-- 消息列表 -->
          <template v-else>
            <div
              v-for="msg in filteredMessages"
              :key="msg.id"
              class="list-item"
              :class="{ active: selectedMsg?.id === msg.id, unread: !msg.isRead }"
              @click="selectMessage(msg)"
            >
              <div class="unread-indicator" v-if="!msg.isRead"></div>
              <el-avatar :size="44" :src="getMessageAvatar(msg)">{{ getMessageAvatar(msg) ? '' : getTypeEmoji(msg.type) }}</el-avatar>
              <div class="item-info">
                <div class="item-header">
                  <span class="item-name">{{ msg.type === 'message' ? msg.data?.senderName || '新消息' : (msg.type === 'friend' ? msg.data?.fromUserName || '好友申请' : msg.title) }}</span>
                  <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                </div>
                <div class="item-desc">{{ msg.type === 'friend' ? '请求添加您为好友' : msg.summary }}</div>
              </div>
            </div>
            <el-empty v-if="filteredMessages.length === 0" description="暂无消息" :image-size="60" />
          </template>
        </el-scrollbar>
      </div>

      <!-- 右侧：详情区域 -->
      <div class="detail-panel">
        <!-- 联系人详情 -->
        <template v-if="activeTab === 'contacts' && selectedFriend">
          <div class="detail-header">
            <el-avatar :size="64" :src="selectedFriend.avatar">{{ selectedFriend.name?.charAt(0) }}</el-avatar>
            <div class="user-info">
              <h2 class="detail-name">{{ selectedFriend.name }}</h2>
              <div class="user-tags">
                <el-tag :type="selectedFriend.role === '教师' ? 'info' : 'success'" size="small">
                  {{ selectedFriend.role === '教师' ? '导师' : '学友' }}
                </el-tag>
                <span class="user-group">{{ selectedFriend.group }}</span>
              </div>
            </div>
          </div>
          <div class="detail-actions">
            <el-button type="primary" @click="startChatWithFriend(selectedFriend)">
              <el-icon><ChatDotRound /></el-icon>
              发起聊天
            </el-button>
            <el-button type="danger" plain @click="handleDeleteFriend(selectedFriend)">
              <el-icon><Delete /></el-icon>
              删除好友
            </el-button>
          </div>
        </template>

        <!-- 消息详情 -->
        <template v-else-if="selectedMsg">
          <!-- 头部：显示发送人信息 -->
          <div class="detail-header">
            <template v-if="selectedMsg.type === 'friend'">
              <el-avatar :size="48" :src="selectedMsg.data?.fromUserAvatar">{{ selectedMsg.data?.fromUserName?.charAt(0) }}</el-avatar>
              <div class="sender-info">
                <h2 class="detail-name">{{ selectedMsg.data?.fromUserName || '好友申请' }}</h2>
                <div class="send-time">{{ formatFullTime(selectedMsg.createdAt) }}</div>
              </div>
            </template>
            <template v-else-if="selectedMsg.type === 'friend_accepted'">
              <el-avatar :size="48" :src="selectedMsg.data?.fromUserAvatar">{{ selectedMsg.data?.fromUserName?.charAt(0) }}</el-avatar>
              <div class="sender-info">
                <h2 class="detail-name">{{ selectedMsg.data?.fromUserName || '系统通知' }}</h2>
                <div class="send-time">{{ formatFullTime(selectedMsg.createdAt) }}</div>
              </div>
            </template>
            <template v-else-if="selectedMsg.type === 'friend_rejected'">
              <el-avatar :size="48" :src="selectedMsg.data?.fromUserAvatar">{{ selectedMsg.data?.fromUserName?.charAt(0) }}</el-avatar>
              <div class="sender-info">
                <h2 class="detail-name">{{ selectedMsg.data?.fromUserName || '系统通知' }}</h2>
                <div class="send-time">{{ formatFullTime(selectedMsg.createdAt) }}</div>
              </div>
            </template>
            <template v-else>
              <el-avatar :size="48" :src="getMessageAvatar(selectedMsg)">{{ getSenderName(selectedMsg).charAt(0) }}</el-avatar>
              <div class="sender-info">
                <h2 class="detail-name">{{ getSenderName(selectedMsg) }}</h2>
                <div class="send-time">{{ formatFullTime(selectedMsg.createdAt) }}</div>
              </div>
            </template>
            <div class="detail-actions">
              <el-button type="danger" size="small" @click="confirmDeleteMsg">
                <el-icon><Delete /></el-icon>
                删除
              </el-button>
            </div>
          </div>

          <!-- 消息内容 -->
          <div class="message-body">
            <!-- 待处理的好友申请 -->
            <div v-if="selectedMsg.type === 'friend'" class="message-card friend-card">
              <div class="request-info">
                <div class="request-item">
                  <span class="request-label">申请内容：</span>
                  <span class="request-value">{{ selectedMsg.content || '请求添加您为好友' }}</span>
                </div>
                <div v-if="selectedMsg.data?.courseName" class="request-item">
                  <span class="request-label">所属班级：</span>
                  <span class="request-value">{{ selectedMsg.data.courseName }}</span>
                </div>
              </div>
              <div class="request-buttons">
                <el-button type="success" @click="handleAcceptFriend">
                  <el-icon><Check /></el-icon>
                  接受
                </el-button>
                <el-button type="info" plain @click="handleRejectFriend">
                  <el-icon><Close /></el-icon>
                  拒绝
                </el-button>
              </div>
            </div>

            <!-- 已接受的好友申请 -->
            <div v-if="selectedMsg.type === 'friend_accepted'" class="message-card friend-result-card">
              <div class="result-status accepted">
                <el-icon :size="20"><Select /></el-icon>
                <span>{{ selectedMsg.content || '好友申请已通过' }}</span>
              </div>
              <div class="result-tip">你们已经成为好友，可以开始聊天了</div>
            </div>

            <!-- 已拒绝的好友申请 -->
            <div v-if="selectedMsg.type === 'friend_rejected'" class="message-card friend-result-card">
              <div class="result-status rejected">
                <el-icon :size="20"><CircleClose /></el-icon>
                <span>{{ selectedMsg.content || '好友申请已拒绝' }}</span>
              </div>
              <div class="result-tip">对方拒绝了您的好友申请</div>
            </div>

            <!-- 聊天消息 -->
            <div v-if="selectedMsg.type === 'message'" class="message-card chat-card" @click="selectMessage(selectedMsg)">
              <div class="card-content">{{ selectedMsg.content }}</div>
            </div>

            <!-- 系统通知 -->
            <div v-if="selectedMsg.type === 'system'" class="message-card system-card">
              <div class="card-content">{{ selectedMsg.content }}</div>
            </div>

            <!-- 作业消息 -->
            <div v-if="selectedMsg.type === 'homework'" class="message-card homework-card">
              <div class="card-header">
                <el-icon><EditPen /></el-icon>
                <span>{{ selectedMsg.title }}</span>
              </div>
              <div class="card-content">{{ selectedMsg.content }}</div>
              <el-button v-if="selectedMsg.link" type="primary" size="small" class="card-action" @click="handleJump(selectedMsg.link)">
                查看作业
              </el-button>
            </div>

            <!-- 成绩消息 -->
            <div v-if="selectedMsg.type === 'grade'" class="message-card grade-card">
              <div class="card-header">
                <el-icon><Trophy /></el-icon>
                <span>{{ selectedMsg.title }}</span>
              </div>
              <div class="card-content">{{ selectedMsg.content }}</div>
            </div>
          </div>
        </template>

        <!-- 空状态 -->
        <template v-else>
          <div class="empty-detail">
            <el-icon size="64" color="#DCDFE6"><Message /></el-icon>
            <p>选择一条消息查看详情</p>
          </div>
        </template>
      </div>
    </div>

    <!-- 加好友弹窗 -->
    <el-dialog
      v-model="showAddFriendDialog"
      title="添加好友"
      width="500px"
    >
      <div class="add-friend-content">
        <el-input
          v-model="addFriendQuery"
          placeholder="输入用户名搜索（如：teacher001、student002）"
          :prefix-icon="Search"
          clearable
          @change="handleSearchUsers"
          class="mb-16"
        />

        <div v-if="isSearching" class="search-loading">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>搜索中...</span>
        </div>

        <el-scrollbar v-else-if="searchResults.length > 0" max-height="300px" class="search-results">
          <div
            v-for="user in searchResults"
            :key="user.id"
            class="search-result-item"
          >
            <el-avatar :size="40" :src="user.avatar">{{ user.name?.charAt(0) }}</el-avatar>
            <div class="result-info">
              <span class="result-name">{{ user.name }}</span>
              <el-tag :type="user.role === 'teacher' ? 'info' : 'success'" size="small">
                {{ user.role === 'teacher' ? '导师' : '学友' }}
              </el-tag>
            </div>
            <el-button
              type="primary"
              size="small"
              :icon="UserFilled"
              @click="openRemarkDialog(user)"
              :disabled="user.isAdding"
            >
              {{ user.isAdding ? '发送中...' : '添加' }}
            </el-button>
          </div>
        </el-scrollbar>

        <div v-else-if="addFriendQuery && !isSearching" class="empty-search">
          <el-empty description="未找到匹配的用户" :image-size="60" />
        </div>
      </div>
    </el-dialog>

    <!-- 添加好友确认弹窗 -->
    <el-dialog
      v-model="showRemarkDialog"
      title="确认添加好友"
      width="400px"
    >
      <div class="remark-content">
        <div class="user-info-row">
          <el-avatar :size="50" :src="selectedUserForRequest?.avatar">
            {{ selectedUserForRequest?.name?.charAt(0) }}
          </el-avatar>
          <div class="user-detail">
            <span class="user-name">{{ selectedUserForRequest?.name }}</span>
            <el-tag :type="selectedUserForRequest?.role === 'teacher' ? 'info' : 'success'" size="small">
              {{ selectedUserForRequest?.role === 'teacher' ? '导师' : '学友' }}
            </el-tag>
          </div>
        </div>

        <el-input
          v-model="addFriendRemark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注信息（可选）"
          maxlength="100"
          show-word-limit
          class="mt-16"
        />
      </div>
      <template #footer>
        <el-button @click="showRemarkDialog = false">取消</el-button>
        <el-button type="primary" :loading="selectedUserForRequest?.isAdding" @click="confirmSendFriendRequest">
          发送申请
        </el-button>
      </template>
    </el-dialog>

    <!-- 删除消息确认对话框 -->
    <el-dialog v-model="showDeleteDialog" title="删除消息" width="400" center>
      <div class="delete-dialog-content">
        <el-icon><Warning /></el-icon>
        <span>确定要删除这条消息吗？此操作不可恢复。</span>
      </div>
      <template #footer>
        <el-button @click="showDeleteDialog = false">取消</el-button>
        <el-button type="danger" :loading="deleting" @click="handleDeleteMsg">
          删除
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Search, Delete, UserFilled, Loading, Check, Close, ChatDotRound, Bell, Message, EditPen, Trophy, Warning, Select, CircleClose } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { type Message as MessageType } from '@/api/messages'
import * as ContactsAPI from '@/api/contacts'
import * as FriendshipAPI from '@/api/friendship'
import { useMessageStore } from '@/stores/message'
import { getUser } from '@/utils/request'

const router = useRouter()
const route = useRoute()
const messageStore = useMessageStore()
const currentUser = getUser()

const activeTab = ref('all')
const searchQuery = ref('')
const selectedMsg = ref<MessageType | null>(null)
const currentPage = ref(1)
const pageSize = ref(12)
const messages = computed(() => messageStore.messages)

// 好友列表
interface FriendItem {
  id: number
  userId: number
  name: string
  avatar?: string
  role: string
  group: string
}
const friends = ref<FriendItem[]>([])

interface SearchUserItem {
  userId: number
  name: string
  avatar?: string
  role: string
}
const searchResults = ref<SearchUserItem[]>([])
const selectedUserForRequest = ref<SearchUserItem | null>(null)
const selectedFriend = ref<FriendItem | null>(null)

// 加好友相关
const showAddFriendDialog = ref(false)
const isSearching = ref(false)
const addFriendQuery = ref('')
const addFriendRemark = ref('')
const showRemarkDialog = ref(false)
const showDeleteDialog = ref(false)
const deleting = ref(false)
const pendingDeleteMsg = ref<MessageType | null>(null)

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'system', label: '系统' },
  { key: 'homework', label: '作业' },
  { key: 'grade', label: '结算' },
  { key: 'friend', label: '好友' },
  { key: 'contacts', label: '联系人' }
]

const filteredMessages = computed(() => {
  let list = messages.value
  if (activeTab.value !== 'all') {
    const typeMap: Record<string, string | undefined> = { system: 'system', homework: 'homework', grade: 'grade', friend: 'friend' }
    const filterType = typeMap[activeTab.value]
    if (filterType) {
      list = list.filter(m => m.type === filterType)
    }
  }
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    list = list.filter(m => m.title?.toLowerCase().includes(q) || m.content?.toLowerCase().includes(q))
  }
  return list
})

const filteredFriends = computed(() => {
  let list = friends.value
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    list = list.filter((f: FriendItem) => f.name?.toLowerCase().includes(q) || f.group?.toLowerCase().includes(q))
  }
  return list
})

const unreadCount = computed(() => messageStore.unreadCount)

// 注意：好友申请处理状态现在由后端管理
// 后端会在接受/拒绝好友申请时自动更新消息类型

const loadMessages = async () => {
  try {
    const typeMap: Record<string, string | undefined> = { all: undefined, system: 'system', homework: 'homework', grade: 'grade', friend: 'friend' }
    await messageStore.fetchMessages({
      type: typeMap[activeTab.value],
      q: searchQuery.value || undefined,
      page: currentPage.value,
      limit: pageSize.value
    })

    // 注意：好友申请状态由后端管理，前端不再使用 localStorage
    // 后端会在接受/拒绝好友申请时自动更新消息类型

    if (messageStore.messages.length > 0 && !selectedMsg.value) {
      selectedMsg.value = messageStore.messages[0] || null
    }
  } catch (e) {
    console.error('Failed to load messages:', e)
  }
}

const loadFriends = async () => {
  try {
    const friendRes = await FriendshipAPI.getFriends()
    if (!friendRes.list || friendRes.list.length === 0) {
      friends.value = []
      return
    }
    friends.value = friendRes.list.map((f: { userId: number; name: string; avatar?: string; role: string; group: string }) => ({
      id: f.userId,
      userId: f.userId,
      name: f.name,
      avatar: f.avatar,
      role: f.role,
      group: f.group
    }))
  } catch (error) {
    console.error('Failed to load friends:', error)
    friends.value = []
  }
}

const selectMessage = async (msg: MessageType) => {
  if (msg.type === 'message') {
    if (msg.data?.senderId) {
      // 先标记为已读
      if (!msg.isRead) {
        await messageStore.markMessageAsRead(Number(msg.id))
      }
      router.push({
        path: `/student/chat/${msg.data.senderId}`,
        query: { name: msg.data.senderName || '未知用户' }
      })
    }
    return
  }

  // 好友申请消息的状态由后端管理，直接显示即可
  // 后端会在用户点击接受/拒绝后自动更新消息类型为 friend_accepted 或 friend_rejected

  selectedMsg.value = msg
  if (!msg.isRead) {
    await messageStore.markMessageAsRead(Number(msg.id))
  }
}

const selectFriend = (friend: FriendItem) => {
  selectedFriend.value = friend
  selectedMsg.value = null
}

const startChatWithFriend = (friend: FriendItem) => {
  router.push({
    path: `/student/chat/${friend.userId}`,
    query: { name: friend.name, role: friend.role === '教师' ? 'teacher' : 'student' }
  })
}

const handleDeleteFriend = async (friend: FriendItem) => {
  try {
    await FriendshipAPI.deleteFriendship(friend.userId)
    ElMessage.success('已删除好友')
    if (selectedFriend.value?.userId === friend.userId) {
      selectedFriend.value = null
    }
    await loadFriends()
  } catch (error) {
    console.error('Failed to delete friend:', error)
    ElMessage.error('删除好友失败')
  }
}

const handleDeleteMsg = async () => {
  const msg = pendingDeleteMsg.value
  if (!msg) return
  
  deleting.value = true
  try {
    await messageStore.deleteMessage(Number(msg.id))
    ElMessage.success('消息已删除')
    showDeleteDialog.value = false
    selectedMsg.value = null
    await loadMessages()
  } catch {
    ElMessage.error('删除失败')
  } finally {
    deleting.value = false
  }
}

const confirmDeleteMsg = () => {
  if (!selectedMsg.value) return
  pendingDeleteMsg.value = selectedMsg.value
  showDeleteDialog.value = true
}

const handleAcceptFriend = async () => {
  if (!selectedMsg.value) return
  const msg = selectedMsg.value
  const senderName = msg.data?.fromUserName || msg.content?.split(' ')[0]
  if (!senderName) {
    ElMessage.error('无法解析发送者信息')
    return
  }

  try {
    const pendingRes = await FriendshipAPI.getPendingRequests()
    const pendingList = pendingRes.list || []
    const matchingRequest = pendingList.find((req: { id: number; name?: string; fromUserName?: string }) => 
      req.name === senderName || req.fromUserName === senderName
    )
    
    if (!matchingRequest) {
      ElMessage.error('未找到对应的好友申请')
      return
    }
    
    await FriendshipAPI.acceptFriendRequest(Number(matchingRequest.id))
    ElMessage.success('已成为好友！')

    // 注意：后端会自动更新消息状态，前端只需刷新列表
    messageStore.messages = messageStore.messages.map((m: MessageType) => {
      const msgSenderName = m.content?.split(' ')[0]
      if (m.type === 'friend' && msgSenderName === senderName) {
        return {
          ...m,
          isRead: true,
          type: 'friend_accepted' as const,
          content: '已接受好友申请'
        }
      }
      return m
    })

    selectedMsg.value = {
      ...selectedMsg.value,
      isRead: true,
      type: 'friend_accepted',
      content: '已接受好友申请'
    }

    await loadFriends()
  } catch (error) {
    console.error('Accept friend failed:', error)
    ElMessage.error('操作失败')
  }
}

const handleRejectFriend = async () => {
  if (!selectedMsg.value) return
  const msg = selectedMsg.value
  const senderName = msg.data?.fromUserName || msg.content?.split(' ')[0]
  if (!senderName) {
    ElMessage.error('无法解析发送者信息')
    return
  }

  try {
    const pendingRes = await FriendshipAPI.getPendingRequests()
    const pendingList = pendingRes.list || []
    const matchingRequest = pendingList.find((req: { id: number; name?: string; fromUserName?: string }) => 
      req.name === senderName || req.fromUserName === senderName
    )
    
    if (!matchingRequest) {
      ElMessage.error('未找到对应的好友申请')
      return
    }
    
    await FriendshipAPI.rejectFriendRequest(Number(matchingRequest.id))
    ElMessage.success('已拒绝好友申请')

    // 注意：后端会自动更新消息状态，前端只需刷新列表
    messageStore.messages = messageStore.messages.map((m: MessageType) => {
      const msgSenderName = m.content?.split(' ')[0]
      if (m.type === 'friend' && msgSenderName === senderName) {
        return {
          ...m,
          isRead: true,
          type: 'friend_rejected' as const,
          content: '已拒绝好友申请'
        }
      }
      return m
    })

    selectedMsg.value = {
      ...selectedMsg.value,
      isRead: true,
      type: 'friend_rejected',
      content: '已拒绝好友申请'
    }
  } catch (error) {
    console.error('Reject friend failed:', error)
    ElMessage.error('操作失败')
  }
}

const getMessageAvatar = (msg: MessageType) => {
  if (msg.type === 'message' && msg.data?.senderAvatar) {
    return msg.data.senderAvatar
  }
  if (msg.type === 'friend' && msg.data?.fromUserAvatar) {
    return msg.data.fromUserAvatar
  }
  if (msg.type === 'grade') return ''
  return msg.avatar || ''
}

const getTypeEmoji = (type: string) => {
  switch (type) {
    case 'system': return '📢'
    case 'homework': return '✍️'
    case 'grade': return '🏆'
    case 'friend': return '🤝'
    case 'friend_accepted': return '✅'
    case 'friend_rejected': return '❌'
    default: return '💬'
  }
}

const getSenderName = (msg: MessageType) => {
  if (msg.type === 'message') return msg.data?.senderName || '未知用户'
  if (msg.type === 'system') return '系统管理员'
  if (msg.type === 'homework') return '教学办公室'
  if (msg.type === 'friend' || msg.type === 'friend_accepted' || msg.type === 'friend_rejected') {
    return msg.data?.fromUserName || '好友申请'
  }
  return msg.title || '云讲义平台'
}

const formatShortTime = (time: string) => {
  if (!time) return ''
  const date = new Date(time)
  return `${date.getMonth() + 1}-${date.getDate()}`
}

const formatFullTime = (time: string) => {
  if (!time) return ''
  const date = new Date(time)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

const markAllAsRead = async () => {
  await messageStore.markAllMessagesAsRead()
  ElMessage.success('全部标记为已读')
}

const handleJump = (link: string) => {
  if (link) router.push(link)
}

onMounted(() => {
  loadMessages()
  loadFriends()
  window.addEventListener('ws-notification', handleNotification as EventListener)

  const tabParam = route.query.tab as string
  if (tabParam === 'notifications') {
    activeTab.value = 'all'
  }
})

onUnmounted(() => {
  window.removeEventListener('ws-notification', handleNotification as EventListener)
})

const handleNotification = () => {
  loadMessages()
  messageStore.fetchNotifications()
}

watch([activeTab, searchQuery], () => {
  currentPage.value = 1
  selectedMsg.value = null
  selectedFriend.value = null
  loadMessages()
  if (activeTab.value === 'contacts') {
    loadFriends()
  }
})

async function handleSearchUsers() {
  if (!addFriendQuery.value.trim()) {
    searchResults.value = []
    return
  }
  isSearching.value = true
  try {
    const results = await ContactsAPI.searchUsers(addFriendQuery.value.trim())
    const friendIds = friends.value.map((f: FriendItem) => Number(f.userId))
    searchResults.value = results
      .filter((c: { userId?: number; id?: number }) => {
        const isFriend = friendIds.includes(Number(c.userId || c.id))
        const isSelf = Number(c.userId) === currentUser?.id
        return !isFriend && !isSelf
      })
      .map((c: SearchUserItem & { isAdding: boolean }) => ({ ...c, isAdding: false }))
  } catch (error) {
    console.error('Failed to search users:', error)
  } finally {
    isSearching.value = false
  }
}

function openRemarkDialog(user: SearchUserItem) {
  selectedUserForRequest.value = user
  addFriendRemark.value = ''
  showRemarkDialog.value = true
}

async function confirmSendFriendRequest() {
  if (!selectedUserForRequest.value) return
  try {
    selectedUserForRequest.value.isAdding = true
    const params = {
      friendId: selectedUserForRequest.value.userId || selectedUserForRequest.value.id,
      senderName: currentUser?.name,
      remark: addFriendRemark.value || undefined
    }
    await FriendshipAPI.sendFriendRequest(params)
    ElMessage.success(`已向 ${selectedUserForRequest.value.name} 发送好友申请`)
    searchResults.value = searchResults.value.filter((u: SearchUserItem) => u.id !== selectedUserForRequest.value?.id)
    addFriendQuery.value = ''
    addFriendRemark.value = ''
    showRemarkDialog.value = false
    if (searchResults.value.length === 0) {
      showAddFriendDialog.value = false
    }
  } catch (error) {
    console.error('Failed to send friend request:', error)
    ElMessage.error('发送好友申请失败')
  } finally {
    selectedUserForRequest.value.isAdding = false
  }
}
</script>

<style>
.message-center-formal {
  padding: 24px;
  min-height: calc(100vh - 60px);
  background: #f5f7fa;
}

.page-header-formal {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.header-divider {
  color: #e4e7ed;
  font-size: 20px;
}

.unread-info {
  font-size: 14px;
  color: #606266;
}

.unread-info strong {
  color: #409eff;
  font-size: 16px;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.content-layout {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: 16px;
  height: calc(100vh - 200px);
}

.list-panel {
  background: #fff;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.search-box {
  padding: 16px;
  border-bottom: 1px solid #ebeef5;
}

.tab-nav {
  display: flex;
  padding: 8px 16px;
  gap: 8px;
  border-bottom: 1px solid #ebeef5;
  flex-wrap: wrap;
}

.tab-item {
  padding: 6px 12px;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 6px;
}

.tab-item:hover {
  color: #409eff;
  background: #ecf5ff;
}

.tab-item.active {
  color: #409eff;
  background: #ecf5ff;
  font-weight: 500;
}

.list-content {
  flex: 1;
  overflow-y: auto;
}

.list-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: all 0.2s;
  border-bottom: 1px solid #f0f2f5;
  position: relative;
}

.list-item:hover {
  background: #f5f7fa;
}

.list-item.active {
  background: #ecf5ff;
}

.list-item.unread {
  background: #f0f9eb;
}

.unread-indicator {
  position: absolute;
  left: 4px;
  top: 50%;
  transform: translateY(-50%);
  width: 6px;
  height: 6px;
  background: #409eff;
  border-radius: 50%;
}

.item-info {
  flex: 1;
  min-width: 0;
}

.item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.item-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.item-time {
  font-size: 12px;
  color: #909399;
}

.item-desc {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.detail-panel {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 24px;
  border-bottom: 1px solid #ebeef5;
}

.detail-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px 0;
}

.user-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-group {
  font-size: 13px;
  color: #909399;
}

.send-time {
  font-size: 13px;
  color: #909399;
}

.detail-actions {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.message-body {
  padding: 20px;
}

/* 统一消息卡片样式 */
.message-card {
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;
  background: #fff;
  border: 1px solid #ebeef5;
  transition: all 0.2s;
}

.message-card:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 12px;
}

.card-header .el-icon {
  font-size: 18px;
}

.card-content {
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.card-action {
  margin-top: 12px;
}

/* 聊天消息卡片 */
.chat-card {
  background: linear-gradient(135deg, #f0f9ff 0%, #e6f7ff 100%);
  border-color: #91d5ff;
  cursor: pointer;
}

.chat-card:hover {
  background: linear-gradient(135deg, #e6f7ff 0%, #bae7ff 100%);
}

/* 系统通知 */
.system-card {
  background: linear-gradient(135deg, #f6ffed 0%, #d9f7be 100%);
  border-color: #b7eb8f;
}

/* 作业消息 */
.homework-card {
  background: linear-gradient(135deg, #fff7e6 0%, #ffd591 15%);
  border-color: #ffe7ba;
}

.homework-card .card-header {
  color: #d48806;
}

/* 成绩消息 */
.grade-card {
  background: linear-gradient(135deg, #fff1f0 0%, #ffccc7 20%);
  border-color: #ffa39e;
}

.grade-card .card-header {
  color: #cf1322;
}

/* 好友申请卡片 */
.friend-card {
  background: linear-gradient(135deg, #fff0f6 0%, #ffd6e7 100%);
  border-color: #ffadd2;
}

.friend-card .request-info {
  margin-bottom: 20px;
}

.friend-card .request-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 12px;
}

.friend-card .request-label {
  color: #666;
  font-size: 14px;
  flex-shrink: 0;
}

.friend-card .request-value {
  color: #333;
  font-size: 14px;
  line-height: 1.6;
}

.friend-card .request-buttons {
  display: flex;
  gap: 12px;
}

.friend-card .request-buttons .el-button {
  flex: 1;
}

.friend-result-card {
  background: #fff;
  border-left: 4px solid #52c41a;
  padding: 24px;
  text-align: center;
}

.friend-result-card .result-status {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
}

.friend-result-card .result-status.accepted {
  color: #52c41a;
}

.friend-result-card .result-status.rejected {
  color: #909399;
}

.friend-result-card .result-tip {
  font-size: 14px;
  color: #909399;
}

.friend-card .card-header {
  color: #c41d7f;
}

.requester-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.requester-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.request-tip {
  font-size: 13px;
  color: #909399;
}

.request-buttons {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

/* 已接受的好友申请 */
.friend-accepted-card {
  background: #fff;
  border-left: 4px solid #52c41a;
  text-align: center;
  padding: 40px 20px;
}

.friend-accepted-card .result-icon {
  background: #f6ffed;
  color: #52c41a;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
}

.friend-accepted-card .result-text {
  font-size: 16px;
  font-weight: 600;
  color: #52c41a;
}

/* 已拒绝的好友申请 */
.friend-rejected-card {
  background: #fff;
  border-left: 4px solid #909399;
  text-align: center;
  padding: 40px 20px;
}

.friend-rejected-card .result-icon {
  background: #f5f5f5;
  color: #909399;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
}

.friend-rejected-card .result-text {
  font-size: 16px;
  font-weight: 600;
  color: #606266;
}

.message-content {
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.empty-detail {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #c0c4cc;
}

.empty-detail p {
  margin-top: 12px;
  font-size: 14px;
}

.add-friend-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.search-results {
  margin-top: 12px;
}

.search-result-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 6px;
  transition: all 0.2s;
}

.search-result-item:hover {
  background: #f5f7fa;
}

.search-result-item .result-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.search-result-item .result-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.empty-search {
  padding: 20px;
}

.mb-16 {
  margin-bottom: 16px;
}

.mt-16 {
  margin-top: 16px;
}

.search-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  color: #909399;
}

.remark-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.remark-content .user-info-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 6px;
}

.remark-content .user-detail {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.remark-content .user-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.ml-12 {
  margin-left: 12px;
}

.friend-result-card {
  margin-top: 24px;
  padding: 16px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.friend-result-card.accepted {
  background: #f0f9eb;
  border: 1px solid #c2e7b0;
}

.friend-result-card.rejected {
  background: #fef0f0;
  border: 1px solid #fbc4c4;
}

.friend-result-card .result-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.friend-result-card.accepted .result-icon {
  background: #67c23a;
  color: #fff;
}

.friend-result-card.rejected .result-icon {
  background: #f56c6c;
  color: #fff;
}

.friend-result-card .result-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.friend-result-card .result-text {
  font-size: 14px;
  font-weight: 500;
}

.friend-result-card.accepted .result-text {
  color: #67c23a;
}

.friend-result-card.rejected .result-text {
  color: #f56c6c;
}

.friend-result-card .result-time {
  font-size: 12px;
  color: #909399;
}

.delete-dialog-content {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
}

.delete-dialog-content .el-icon {
  font-size: 24px;
  color: #f56c6c;
}
</style>
