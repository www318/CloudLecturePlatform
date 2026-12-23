<template>
  <div class="message-detail-container">
    <!-- Header -->
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="goBack" title="返回" />
        <span class="header-title">消息详情</span>
      </div>
      <div class="header-right">
        <el-button :icon="Delete" circle @click="handleDelete" title="删除" />
        <el-button :icon="More" circle title="更多" />
      </div>
    </div>

    <!-- Message Content -->
    <div class="message-body" v-if="message">
      <!-- Sender Info -->
      <div class="sender-section">
        <el-avatar :size="56" :src="senderAvatar" class="sender-avatar">
          {{ senderInitial }}
        </el-avatar>
        <div class="sender-info">
          <div class="sender-name">{{ senderName }}</div>
          <div class="sender-meta">
            <el-tag :type="senderTagType" size="small">{{ senderRole }}</el-tag>
            <span class="send-time">{{ formatFullTime(message.createdAt) }}</span>
          </div>
        </div>
        <div class="message-status" v-if="!message.isRead">
          <el-tag type="danger" size="small">未读</el-tag>
        </div>
      </div>

      <!-- Message Type Badge -->
      <div class="type-badge-section">
        <el-tag :type="typeTagType" class="type-badge">
          <el-icon><component :is="typeIcon" /></el-icon>
          {{ typeLabel }}
        </el-tag>
      </div>

      <!-- Title -->
      <h1 class="message-title">{{ message.title }}</h1>

      <!-- Content -->
      <div class="message-content">
        <p>{{ message.content }}</p>
      </div>

      <!-- Data/Extra Info -->
      <div class="extra-info-section" v-if="hasExtraInfo">
        <div class="section-header">
          <el-icon><InfoFilled /></el-icon>
          <span>详细信息</span>
        </div>
        <el-descriptions :column="1" border class="extra-descriptions">
          <el-descriptions-item v-if="message.data?.courseName" label="相关课程">
            {{ message.data.courseName }}
          </el-descriptions-item>
          <el-descriptions-item v-if="message.data?.homeworkTitle" label="作业标题">
            {{ message.data.homeworkTitle }}
          </el-descriptions-item>
          <el-descriptions-item v-if="message.data?.deadline" label="截止时间">
            {{ message.data.deadline }}
          </el-descriptions-item>
          <el-descriptions-item v-if="message.data?.score !== undefined" label="作业成绩">
            <span class="score-value">{{ message.data.score }} 分</span>
          </el-descriptions-item>
          <el-descriptions-item v-if="message.data?.studentName" label="学生姓名">
            {{ message.data.studentName }}
          </el-descriptions-item>
          <el-descriptions-item v-if="message.data?.senderName" label="发送人">
            {{ message.data.senderName }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- Related Link -->
      <div class="link-section" v-if="message.link">
        <el-card shadow="hover" class="link-card" @click="handleJump(message.link!)">
          <div class="link-content">
            <el-icon :size="24"><Link /></el-icon>
            <div class="link-info">
              <div class="link-label">相关操作</div>
              <div class="link-text">点击查看详情并进行操作</div>
            </div>
            <el-icon class="link-arrow"><ArrowRight /></el-icon>
          </div>
        </el-card>
      </div>

      <!-- Action Buttons -->
      <div class="action-section" v-if="message.type === 'message' || message.type === 'reply'">
        <el-button type="primary" :icon="ChatDotRound" @click="startChat">
          发起聊天
        </el-button>
        <el-button :icon="ChatLineRound" @click="showReplyDialog = true">
          快捷回复
        </el-button>
      </div>

      <!-- Mark as Read -->
      <div class="mark-section" v-if="!message.isRead">
        <el-button plain @click="markAsRead">
          <el-icon><Check /></el-icon>
          标记为已读
        </el-button>
      </div>
    </div>

    <!-- Loading State -->
    <div class="loading-state" v-else-if="loading">
      <el-skeleton :rows="8" animated />
    </div>

    <!-- Empty State -->
    <div class="empty-state" v-else>
      <el-empty description="消息不存在或已被删除" :image-size="120">
        <template #description>
          <p>您访问的消息可能已被删除或不存在</p>
        </template>
        <el-button type="primary" @click="goBack">返回消息列表</el-button>
      </el-empty>
    </div>

    <!-- Reply Dialog -->
    <el-dialog
      v-model="showReplyDialog"
      title="快捷回复"
      width="480px"
      class="reply-dialog"
    >
      <el-form :model="replyForm" label-position="top">
        <el-form-item label="回复内容">
          <el-input
            v-model="replyForm.content"
            type="textarea"
            :rows="4"
            placeholder="输入回复内容..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showReplyDialog = false">取消</el-button>
        <el-button type="primary" @click="sendReply" :loading="sending">
          发送回复
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft, Delete, More, ChatDotRound, ChatLineRound,
  Bell, Document, Trophy, Link, ArrowRight, InfoFilled, Check
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { Message } from '@/api/messages'
import * as MessageAPI from '@/api/messages'
import { useMessageStore } from '@/stores/message'

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()

const message = ref<Message | null>(null)
const loading = ref(true)
const showReplyDialog = ref(false)
const replyForm = ref({ content: '' })
const sending = ref(false)

const messageId = computed(() => Number(route.params.id) || 0)

onMounted(async () => {
  await loadMessage()
})

async function loadMessage() {
  if (!messageId.value) {
    loading.value = false
    return
  }
  
  loading.value = true
  try {
    const messages = await MessageAPI.getMessages({})
    const found = messages.list.find(m => m.id === messageId.value)
    if (found) {
      message.value = found
      if (!found.isRead) {
        await MessageAPI.markAsRead(messageId.value)
      }
    }
  } catch (error) {
    console.error('Failed to load message:', error)
  } finally {
    loading.value = false
  }
}

const senderName = computed(() => {
  if (!message.value) return ''
  
  const type = message.value.type
  if (type === 'system') return '系统管理员'
  if (type === 'grade') return '教学办公室'
  if (type === 'homework') return '课程教师'
  if (type === 'message') return message.value.data?.senderName || '未知用户'
  if (type === 'reply') return '研习问答'
  return '云讲义平台'
})

const senderRole = computed(() => {
  if (!message.value) return ''
  
  const typeMap: Record<string, string> = {
    system: '系统通知',
    grade: '成绩通知',
    homework: '作业通知',
    message: '私信',
    reply: '问答回复'
  }
  return typeMap[message.value.type] || '消息'
})

const senderTagType = computed(() => {
  const typeMap: Record<string, string> = {
    system: 'danger',
    grade: 'success',
    homework: 'warning',
    message: 'primary',
    reply: 'info'
  }
  return typeMap[message.value?.type || ''] || 'info'
})

const senderAvatar = computed(() => {
  return `https://api.dicebear.com/7.x/avataaars/svg?seed=${senderName.value}`
})

const senderInitial = computed(() => {
  return senderName.value.charAt(0).toUpperCase()
})

const typeLabel = computed(() => {
  const typeMap: Record<string, string> = {
    system: '系统通知',
    grade: '成绩发布',
    homework: '作业通知',
    message: '私信',
    reply: '问答回复'
  }
  return typeMap[message.value?.type || ''] || '消息'
})

const typeTagType = computed(() => {
  const typeMap: Record<string, string> = {
    system: 'danger',
    grade: 'success',
    homework: 'warning',
    message: 'primary',
    reply: 'info'
  }
  return typeMap[message.value?.type || ''] || ''
})

const typeIcon = computed(() => {
  const iconMap: Record<string, any> = {
    system: Bell,
    grade: Trophy,
    homework: Document,
    message: ChatDotRound,
    reply: ChatLineRound
  }
  return iconMap[message.value?.type || ''] || Bell
})

const hasExtraInfo = computed(() => {
  const data = message.value?.data
  return !!(data?.courseName || data?.homeworkTitle || data?.deadline || 
            data?.score !== undefined || data?.studentName || data?.senderName)
})

function formatFullTime(timeStr?: string) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function goBack() {
  router.back()
}

async function markAsRead() {
  if (!message.value) return
  await MessageAPI.markAsRead(message.value.id)
  message.value.isRead = true
  ElMessage.success('已标记为已读')
}

async function handleDelete() {
  if (!message.value) return
  
  try {
    await ElMessageBox.confirm(
      '确定要删除这条消息吗？删除后无法恢复。',
      '删除确认',
      { type: 'warning' }
    )
    
    await MessageAPI.deleteMessage(message.value.id)
    ElMessage.success('消息已删除')
    router.back()
  } catch {
    // User cancelled
  }
}

function handleJump(link?: string) {
  if (link) {
    router.push(link)
  }
}

function startChat() {
  if (message.value?.data?.senderId) {
    router.push({
      path: '/student/messages',
      query: { to: message.value.data.senderId }
    })
  }
}

async function sendReply() {
  if (!replyForm.value.content.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  
  sending.value = true
  try {
    // Simulate sending reply
    await new Promise(resolve => setTimeout(resolve, 1000))
    ElMessage.success('回复已发送')
    showReplyDialog.value = false
    replyForm.value.content = ''
  } catch (error) {
    ElMessage.error('发送失败，请重试')
  } finally {
    sending.value = false
  }
}
</script>

<style scoped lang="scss">
.message-detail-container {
  min-height: calc(100vh - 120px);
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .header-title {
    font-size: 18px;
    font-weight: 600;
    color: #303133;
  }
}

.message-body {
  padding: 32px 40px;
}

.sender-section {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;

  .sender-avatar {
    border: 2px solid #e4e7ed;
  }

  .sender-info {
    flex: 1;

    .sender-name {
      font-size: 18px;
      font-weight: 600;
      color: #303133;
      margin-bottom: 8px;
    }

    .sender-meta {
      display: flex;
      align-items: center;
      gap: 12px;

      .send-time {
        font-size: 13px;
        color: #909399;
      }
    }
  }
}

.type-badge-section {
  margin-bottom: 20px;

  .type-badge {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 6px 12px;
    border-radius: 16px;
  }
}

.message-title {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
  margin: 0 0 24px 0;
  line-height: 1.4;
}

.message-content {
  font-size: 16px;
  line-height: 1.8;
  color: #434343;
  white-space: pre-wrap;
  padding: 24px;
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 24px;
}

.extra-info-section {
  margin-bottom: 24px;

  .section-header {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 15px;
    font-weight: 600;
    color: #606266;
    margin-bottom: 12px;

    .el-icon {
      color: #409EFF;
    }
  }

  .extra-descriptions {
    :deep(.el-descriptions__label) {
      width: 100px;
      font-weight: 500;
      color: #606266;
    }

    .score-value {
      font-size: 20px;
      font-weight: 700;
      color: #67C23A;
    }
  }
}

.link-section {
  margin-bottom: 24px;

  .link-card {
    cursor: pointer;
    transition: all 0.3s;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
    }
  }

  .link-content {
    display: flex;
    align-items: center;
    gap: 16px;

    .el-icon {
      color: #409EFF;
    }

    .link-info {
      flex: 1;

      .link-label {
        font-size: 15px;
        font-weight: 600;
        color: #303133;
      }

      .link-text {
        font-size: 13px;
        color: #909399;
        margin-top: 4px;
      }
    }

    .link-arrow {
      color: #c0c4cc;
    }
  }
}

.action-section {
  display: flex;
  gap: 12px;
  padding: 24px 0;
  border-top: 1px solid #f0f0f0;
}

.mark-section {
  padding: 24px 0;
  border-top: 1px solid #f0f0f0;

  .el-button {
    width: 100%;
  }
}

.loading-state {
  padding: 40px;
}

.empty-state {
  padding: 80px 40px;
  text-align: center;
}

.reply-dialog {
  :deep(.el-dialog__body) {
    padding: 20px 24px;
  }
}
</style>
