<template>
  <div class="messages-container">
    <div class="page-header">
      <div class="header-info">
        <h2 class="title">消息中心</h2>
        <span class="subtitle">您有 {{ unreadCount }} 条未读消息</span>
      </div>
      <div class="header-actions">
        <el-button type="primary" plain :disabled="unreadCount === 0" @click="markAllAsRead">
          全部标记已读
        </el-button>
        <el-button :icon="Setting" circle />
      </div>
    </div>

    <div class="messages-layout">
      <div class="message-sidebar">
        <div class="sidebar-search">
          <el-input
            v-model="searchQuery"
            placeholder="搜索消息标题或内容"
            :prefix-icon="Search"
            clearable
          />
        </div>
        <el-tabs v-model="activeTab" class="sidebar-tabs">
          <el-tab-pane label="全部" name="all" />
          <el-tab-pane label="系统" name="system" />
          <el-tab-pane label="作业" name="homework" />
          <el-tab-pane label="成绩" name="grade" />
          <el-tab-pane label="好友" name="friend" />
          <el-tab-pane label="私信" name="message" />
        </el-tabs>

        <el-scrollbar class="list-scrollbar">
          <div
            v-for="msg in filteredMessages"
            :key="msg.id"
            class="msg-item"
            :class="{ active: selectedMsg?.id === msg.id, unread: !msg.isRead }"
            @click="selectMessage(msg)"
          >
            <div class="msg-indicator" v-if="!msg.isRead"></div>
            <div class="msg-avatar" :class="msg.type">
              <el-icon v-if="msg.type === 'system'"><Bell /></el-icon>
              <el-icon v-else-if="msg.type === 'homework'"><Document /></el-icon>
              <el-icon v-else-if="msg.type === 'grade'"><Trophy /></el-icon>
              <el-icon v-else-if="msg.type === 'friend'"><UserFilled /></el-icon>
              <el-icon v-else><ChatDotRound /></el-icon>
            </div>
            <div class="msg-info">
              <div class="msg-top">
                <span class="msg-title">{{ msg.title }}</span>
                <span class="msg-time">{{ formatShortTime(msg.createdAt) }}</span>
              </div>
              <div class="msg-brief">{{ msg.summary }}</div>
            </div>
          </div>
          <el-empty v-if="filteredMessages.length === 0" description="无匹配消息" :image-size="80" />
        </el-scrollbar>
      </div>

      <div class="message-content">
        <template v-if="selectedMsg">
          <div class="content-header">
            <div class="sender-info">
              <div class="sender-avatar" :class="selectedMsg.type">
                <el-icon v-if="selectedMsg.type === 'system'"><Bell /></el-icon>
                <el-icon v-else-if="selectedMsg.type === 'homework'"><Document /></el-icon>
                <el-icon v-else-if="selectedMsg.type === 'grade'"><Trophy /></el-icon>
                <el-icon v-else-if="selectedMsg.type === 'friend'"><UserFilled /></el-icon>
                <el-icon v-else><ChatDotRound /></el-icon>
              </div>
              <div class="sender-detail">
                <div class="sender-name">{{ getSenderName(selectedMsg) }}</div>
                <div class="msg-full-time">发送于 {{ formatFullTime(selectedMsg.createdAt) }}</div>
              </div>
            </div>
            <div class="content-actions">
              <el-button v-if="selectedMsg.link" type="primary" size="small" @click="handleJump(selectedMsg.link)">
                前往处理
              </el-button>
              <el-dropdown trigger="click">
                <el-button :icon="More" circle size="small" />
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item :icon="Delete" @click="handleDeleteMsg(selectedMsg)">删除消息</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>

          <div class="content-body">
            <h1 class="body-title">{{ selectedMsg.title }}</h1>
            <div class="body-text">{{ selectedMsg.content }}</div>

            <div v-if="selectedMsg.data && Object.keys(selectedMsg.data).length > 0" class="extra-info">
              <div class="extra-title">详细信息</div>
              <div class="extra-content">
                <div v-for="(value, key) in selectedMsg.data" :key="key" class="extra-item">
                  <span class="extra-label">{{ formatKey(key) }}：</span>
                  <span class="extra-value">{{ value }}</span>
                </div>
              </div>
            </div>
          </div>

          <div class="accept-section" v-if="!selectedMsg.isAccepted">
            <el-button type="primary" @click="handleAccept">
              <el-icon><Check /></el-icon>
              接受消息
            </el-button>
          </div>

          <div class="accepted-section" v-if="selectedMsg.isAccepted">
            <el-tag type="success" effect="dark">已接受</el-tag>
          </div>
        </template>

        <div v-else class="empty-detail">
          <el-icon :size="64" color="#E4E7ED"><Message /></el-icon>
          <p>请在左侧列表中选择一条消息查看详情</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Bell,
  Document,
  Trophy,
  UserFilled,
  ChatDotRound,
  Search,
  Setting,
  More,
  Delete,
  Message,
  Check
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as MessageAPI from '@/api/messages'
import type { Message as MessageType } from '@/api/messages'
import { useMessageStore } from '@/stores/message'

const router = useRouter()
const messageStore = useMessageStore()
const activeTab = ref('all')
const searchQuery = ref('')
const selectedMsg = ref<MessageType | null>(null)

const messages = computed(() => messageStore.messages)
const unreadCount = computed(() => messageStore.unreadCount)

onMounted(() => {
  fetchMessages()
  window.addEventListener('ws-notification', handleNotification as EventListener)
})

onUnmounted(() => {
  window.removeEventListener('ws-notification', handleNotification as EventListener)
})

const handleNotification = (event: Event) => {
  const customEvent = event as CustomEvent
  console.log('[Messages] Received notification:', customEvent.detail)
  fetchMessages()
}

async function fetchMessages() {
  try {
    const typeMap: Record<string, string | undefined> = {
      all: undefined,
      system: 'system',
      homework: 'homework',
      grade: 'grade',
      friend: 'friend',
      message: 'message'
    }
    const params = {
      type: typeMap[activeTab.value],
      q: searchQuery.value || undefined
    }
    console.log('[Messages] fetchMessages calling API with params:', params)
    
    await messageStore.fetchMessages(params)

    console.log('[Messages] fetchMessages complete:', messageStore.messages.length, 'messages')
    console.log('[Messages] messages:', messageStore.messages)

    if (messageStore.messages.length > 0 && !selectedMsg.value) {
      selectedMsg.value = messageStore.messages[0] || null
    }
  } catch (error) {
    console.error('Fetch messages failed', error)
  }
}

const filteredMessages = computed(() => {
  let result = messages.value
  
  if (activeTab.value !== 'all') {
    result = result.filter(m => m.type === activeTab.value)
  }
  
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(m => 
      (m.title || '').toLowerCase().includes(q) || 
      (m.content || '').toLowerCase().includes(q)
    )
  }
  
  return result
})

watch(filteredMessages, (newFiltered) => {
  console.log('[Messages] filteredMessages changed, count:', newFiltered.length)
  if (newFiltered.length > 0) {
    const currentSelected = selectedMsg.value
    const stillExists = newFiltered.find(m => m.id === currentSelected?.id)
    
    if (!stillExists) {
      console.log('[Messages] Current selected message not in filtered list, selecting first')
      selectedMsg.value = newFiltered[0] || null
    }
  } else {
    console.log('[Messages] No messages in filtered list, clearing selection')
    selectedMsg.value = null
  }
})

const selectMessage = async (msg: MessageType) => {
  selectedMsg.value = msg
  if (!msg.isRead) {
    await messageStore.markMessageAsRead(msg.id)
  }
}

const handleAccept = async () => {
  if (!selectedMsg.value) return
  
  try {
    await messageStore.acceptMessage(selectedMsg.value.id)
    ElMessage.success('消息已接受')
  } catch (error) {
    ElMessage.error('接受消息失败')
    console.error('Failed to accept message:', error)
  }
}

const handleDeleteMsg = (msg: MessageType) => {
  ElMessageBox.confirm('确定要删除这条消息吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    await MessageAPI.deleteMessage(msg.id)
    ElMessage.success('消息已删除')
    selectedMsg.value = null
    fetchMessages()
  })
}

const getSenderName = (msg: MessageType) => {
  const typeMap: Record<string, string> = {
    system: '系统管理员',
    homework: '课程作业',
    grade: '教学办公室',
    friend: '好友请求',
    message: '私信'
  }
  return typeMap[msg.type] || '云讲义平台'
}

const formatShortTime = (time?: string) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  
  if (days === 0) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } else if (days === 1) {
    return '昨天'
  } else if (days < 7) {
    return `${days}天前`
  } else {
    return `${date.getMonth() + 1}-${date.getDate()}`
  }
}

const formatFullTime = (time?: string) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const formatKey = (key: string) => {
  const keyMap: Record<string, string> = {
    courseName: '课程名称',
    homeworkTitle: '作业标题',
    deadline: '截止时间',
    score: '成绩',
    studentName: '学生姓名',
    senderName: '发送人',
    friendName: '好友姓名'
  }
  return keyMap[key] || key
}

const markAllAsRead = async () => {
  await messageStore.markAllMessagesAsRead()
  ElMessage.success('已全部标记为已读')
}

const handleJump = (link: string) => {
  if (link) router.push(link)
}
</script>

<style scoped lang="scss">
.messages-container {
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;

  .header-info {
    .title {
      margin: 0;
      font-size: 24px;
      font-weight: 600;
      color: #303133;
    }

    .subtitle {
      font-size: 14px;
      color: #909399;
      margin-left: 12px;
    }
  }
}

.messages-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.message-sidebar {
  width: 320px;
  border-right: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
  background: #fafafa;
}

.sidebar-search {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.sidebar-tabs {
  padding: 0 16px;
  background: #fafafa;

  :deep(.el-tabs__header) {
    margin-bottom: 0;
  }

  :deep(.el-tabs__nav-wrap::after) {
    display: none;
  }

  :deep(.el-tabs__item) {
    padding: 12px 16px;
    font-size: 14px;
  }
}

.list-scrollbar {
  flex: 1;
}

.msg-item {
  padding: 16px;
  display: flex;
  gap: 12px;
  cursor: pointer;
  position: relative;
  transition: all 0.2s;
  border-bottom: 1px solid #f0f0f0;

  &:hover {
    background: #f5f7fa;
  }

  &.active {
    background: #ecf5ff;
  }

  &.unread {
    background: #fff;
  }
}

.msg-indicator {
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 24px;
  background: #409EFF;
  border-radius: 0 2px 2px 0;
}

.msg-avatar {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 20px;

  &.system { background: #e6f7ff; color: #1890ff; }
  &.homework { background: #fff7e6; color: #faad14; }
  &.grade { background: #f6ffed; color: #52c41a; }
  &.friend { background: #f9f0ff; color: #722ed1; }
  &.message { background: #e6f7ff; color: #1890ff; }
}

.msg-info {
  flex: 1;
  min-width: 0;
}

.msg-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.msg-title {
  font-weight: 600;
  font-size: 14px;
  color: #262626;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.msg-time {
  font-size: 12px;
  color: #8c8c8c;
  margin-left: 8px;
  flex-shrink: 0;
}

.msg-brief {
  font-size: 12px;
  color: #8c8c8c;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
  line-height: 1.4;
}

.message-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  overflow: hidden;
}

.content-header {
  padding: 20px 24px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sender-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.sender-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;

  &.system { background: #e6f7ff; color: #1890ff; }
  &.homework { background: #fff7e6; color: #faad14; }
  &.grade { background: #f6ffed; color: #52c41a; }
  &.friend { background: #f9f0ff; color: #722ed1; }
  &.message { background: #e6f7ff; color: #1890ff; }
}

.sender-detail {
  .sender-name {
    font-weight: 600;
    font-size: 16px;
    color: #262626;
  }

  .msg-full-time {
    font-size: 12px;
    color: #8c8c8c;
    margin-top: 4px;
  }
}

.content-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.content-body {
  flex: 1;
  padding: 32px 40px;
  overflow-y: auto;
}

.body-title {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0 0 20px 0;
  line-height: 1.4;
}

.body-text {
  font-size: 16px;
  line-height: 1.8;
  color: #434343;
  white-space: pre-wrap;
  word-break: break-word;
}

.extra-info {
  margin-top: 32px;
  padding: 20px;
  background: #f8f9fb;
  border-radius: 8px;
  border: 1px solid #f0f0f0;

  .extra-title {
    font-size: 14px;
    font-weight: 600;
    color: #606266;
    margin-bottom: 16px;
  }

  .extra-content {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
    gap: 12px;
  }

  .extra-item {
    display: flex;
    flex-direction: column;
    gap: 4px;

    .extra-label {
      font-size: 12px;
      color: #909399;
    }

    .extra-value {
      font-size: 14px;
      color: #303133;
      font-weight: 500;
    }
  }
}

.accept-section {
  padding: 20px 40px;
  border-top: 1px solid #f0f0f0;
  background: #fafafa;

  .el-button {
    width: 100%;
  }
}

.accepted-section {
  padding: 20px 40px;
  border-top: 1px solid #f0f0f0;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: center;

  .el-tag {
    font-size: 16px;
    padding: 8px 24px;
  }
}

.empty-detail {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #bfbfbf;
  gap: 16px;

  p {
    margin: 0;
    font-size: 14px;
  }
}
</style>
