<template>
  <div class="teacher-chat-container">
    <div class="page-header">
      <div class="header-info">
        <h2 class="title">消息中心</h2>
        <span class="subtitle">与学生交流，及时解答问题</span>
      </div>
      <div class="header-actions">
        <el-button type="primary" :icon="Search" @click="showSearchDialog = true">搜索学生</el-button>
        <el-button type="default" :icon="Refresh" @click="refreshContacts">刷新</el-button>
      </div>
    </div>

    <!-- Search Dialog -->
    <el-dialog
      v-model="showSearchDialog"
      title="搜索添加好友"
      width="500px"
      destroy-on-close
    >
      <el-input
        v-model="searchKeyword"
        placeholder="输入姓名搜索学生..."
        :prefix-icon="Search"
        clearable
        @input="handleSearchDialog"
        @clear="searchResults = []"
      />
      
      <div class="search-results" v-if="searchResults.length > 0">
        <div
          v-for="person in searchResults"
          :key="person.id"
          class="search-item"
        >
          <el-avatar :size="48" :src="person.avatar">
            {{ person.name?.charAt(0) }}
          </el-avatar>
          <div class="search-info">
            <div class="search-name">{{ person.name }}</div>
            <div class="search-meta">
              {{ person.group }}
              <el-tag v-if="person.isMyStudent" size="small" type="success">我的学生</el-tag>
              <el-tag v-else-if="person.isFriend" size="small" type="info">好友</el-tag>
            </div>
          </div>
          <div class="search-actions">
            <el-button
              v-if="person.isMyStudent || person.isFriend"
              type="primary"
              size="small"
              @click="startChat(person)"
            >
              发消息
            </el-button>
            <el-button
              v-else
              type="primary"
              size="small"
              @click="openAddFriendDialog(person)"
            >
              加好友
            </el-button>
          </div>
        </div>
      </div>
      
      <el-empty v-else-if="searchKeyword && !isSearching" description="未找到相关学生" :image-size="60" />
      <el-empty v-else-if="isSearching" description="搜索中..." :image-size="60" />
    </el-dialog>

    <!-- Add Friend Dialog -->
    <el-dialog
      v-model="showAddFriendDialog"
      title="发送好友申请"
      width="400px"
      destroy-on-close
    >
      <div v-if="selectedPersonForAdd" class="add-friend-info">
        <el-avatar :size="48" :src="selectedPersonForAdd.avatar">
          {{ selectedPersonForAdd.name?.charAt(0) }}
        </el-avatar>
        <div class="add-friend-name">{{ selectedPersonForAdd.name }}</div>
        <div class="add-friend-meta">{{ selectedPersonForAdd.group }}</div>
      </div>
      
      <el-form label-position="top" class="add-friend-form">
        <el-form-item label="验证信息">
          <el-input
            v-model="friendRequestForm.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入验证信息（选填）"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="showAddFriendDialog = false">取消</el-button>
        <el-button type="primary" :loading="isSending" @click="submitAddFriend">
          发送申请
        </el-button>
      </template>
    </el-dialog>

    <div class="chat-layout">
      <!-- 左侧联系人列表 -->
      <div class="contacts-sidebar">
        <div class="sidebar-search">
          <el-input
            v-model="searchQuery"
            placeholder="搜索学生..."
            :prefix-icon="Search"
            clearable
          />
        </div>
        
        <div class="contacts-tabs">
          <div
            v-for="tab in tabs"
            :key="tab.id"
            class="tab-item"
            :class="{ active: activeTab === tab.id }"
            @click="activeTab = tab.id"
          >
            {{ tab.label }}
            <span class="count" v-if="getTabCount(tab.id) > 0">{{ getTabCount(tab.id) }}</span>
          </div>
        </div>

        <el-scrollbar class="contacts-list">
          <div
            v-for="contact in filteredContacts"
            :key="contact.id"
            class="contact-item"
            :class="{ active: selectedContact?.id === contact.id }"
            @click="selectContact(contact)"
          >
            <el-avatar :size="44" :src="contact.avatar">
              {{ contact.name?.charAt(0) }}
            </el-avatar>
            <div class="contact-info">
              <div class="contact-name">{{ contact.name }}</div>
              <div class="contact-meta">
                <el-tag v-if="contact.isMyStudent" size="small" type="success">我的学生</el-tag>
                <el-tag v-else-if="contact.isFriend" size="small" type="info">好友</el-tag>
                <span class="group">{{ contact.group }}</span>
              </div>
            </div>
            <div class="contact-actions">
              <el-button
                type="primary"
                size="small"
                circle
                :icon="ChatDotRound"
                @click.stop="startChat(contact)"
                title="发消息"
              />
            </div>
          </div>
          
          <el-empty v-if="filteredContacts.length === 0" description="暂无联系人" :image-size="60" />
        </el-scrollbar>
      </div>

      <!-- 右侧聊天区域 -->
      <div class="chat-main">
        <template v-if="selectedContact">
          <div class="chat-header">
            <div class="header-left">
              <el-avatar :size="40" :src="selectedContact.avatar">
                {{ selectedContact.name?.charAt(0) }}
              </el-avatar>
              <div class="contact-detail">
                <div class="name">{{ selectedContact.name }}</div>
                <div class="role">
                  <el-tag v-if="selectedContact.isMyStudent" size="small" type="success">我的学生</el-tag>
                  <el-tag v-else size="small" type="info">好友</el-tag>
                </div>
              </div>
            </div>
          </div>

          <div class="messages-container" ref="messagesContainer">
            <div
              v-for="msg in chatMessages"
              :key="msg.id"
              class="message-item"
              :class="{ 'is-mine': msg.isMine }"
            >
              <el-avatar :size="32" :src="msg.isMine ? currentUserAvatar : (msg.senderAvatar || selectedContact?.avatar)">
                {{ msg.isMine ? '我' : (msg.senderName?.charAt(0) || selectedContact?.name?.charAt(0)) }}
              </el-avatar>
              <div class="message-content">
                <div class="message-bubble">
                  {{ msg.content }}
                </div>
                <div class="message-time">{{ formatTime(msg.createdAt) }}</div>
              </div>
            </div>
            
            <div v-if="chatMessages.length === 0" class="empty-messages">
              <p>暂无消息，开始聊天吧！</p>
            </div>
          </div>

          <div class="chat-input">
            <el-input
              v-model="inputMessage"
              type="textarea"
              :rows="3"
              placeholder="输入消息..."
              @keydown.enter.exact.prevent="sendMessage"
            />
            <el-button
              type="primary"
              :icon="Promotion"
              :loading="isSending"
              @click="sendMessage"
              :disabled="!inputMessage.trim()"
            >
              发送
            </el-button>
          </div>
        </template>

        <div v-else class="empty-chat">
          <el-icon :size="64"><ChatDotRound /></el-icon>
          <p>选择一个学生开始聊天</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotRound, Search, Promotion, Refresh, ChatLineRound } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as ContactsAPI from '@/api/contacts'
import * as ChatAPI from '@/api/chat'
import * as FriendshipAPI from '@/api/friendship'
import { getRole } from '@/utils/request'

interface Contact {
  id: string | number
  name: string
  avatar?: string
  role: string
  group?: string
  userId?: number
  isFriend?: boolean
  isMyStudent?: boolean
  canMessage?: boolean
}

interface ChatMessage {
  id: number
  content: string
  createdAt: string
  isMine?: boolean
  senderId: number
  receiverId: number
}

const router = useRouter()
const userRole = getRole()

const searchQuery = ref('')
const activeTab = ref('students')
const selectedContact = ref<Contact | null>(null)
const contacts = ref<Contact[]>([])
const chatMessages = ref<ChatMessage[]>([])
const inputMessage = ref('')
const isSending = ref(false)
const isLoading = ref(false)
const messagesContainer = ref<HTMLElement>()
const currentUserAvatar = ref('/default-avatar.png')
const showSearchDialog = ref(false)
const searchKeyword = ref('')
const searchResults = ref<Contact[]>([])
const isSearching = ref(false)
const showAddFriendDialog = ref(false)
const selectedPersonForAdd = ref<Contact | null>(null)
const friendRequestForm = ref({ remark: '' })
const tabs = [
  { id: 'students', label: '我的学生' },
  { id: 'friends', label: '好友' }
]

const filteredContacts = computed(() => {
  let list = contacts.value
  
  if (activeTab.value === 'students') {
    list = list.filter(c => c.isMyStudent === true)
  } else if (activeTab.value === 'friends') {
    list = list.filter(c => c.isFriend === true && c.isMyStudent !== true)
  }
  
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    list = list.filter(c =>
      c.name?.toLowerCase().includes(q) ||
      c.group?.toLowerCase().includes(q)
    )
  }
  
  return list
})

const getTabCount = (id: string) => {
  if (id === 'students') return contacts.value.filter(c => c.isMyStudent === true).length
  if (id === 'friends') return contacts.value.filter(c => c.isFriend === true && c.isMyStudent !== true).length
  return 0
}

async function fetchContacts() {
  isLoading.value = true
  try {
    const res = await ContactsAPI.getStudents()
    const resData = res as any
    const list = Array.isArray(res) ? res : (resData?.data || resData?.list || [])
    contacts.value = list.map((c: Contact) => ({
      ...c,
      userId: c.userId || (typeof c.id === 'string' ? parseInt(c.id) : c.id)
    }))
    console.log('[TeacherChat] Loaded contacts:', contacts.value.length)
  } catch (error) {
    console.error('Failed to fetch contacts:', error)
    ElMessage.error('加载联系人失败')
  } finally {
    isLoading.value = false
  }
}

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

async function performSearch(keyword: string) {
  if (!keyword.trim()) return
  
  isSearching.value = true
  try {
    const res = await ContactsAPI.getStudents()
    const resData = res as any
    const allContacts = Array.isArray(res) ? res : (resData?.data || resData?.list || [])
    
    const q = keyword.toLowerCase()
    searchResults.value = allContacts.filter((c: Contact) =>
      (c.name || '').toLowerCase().includes(q) ||
      (c.group || '').toLowerCase().includes(q)
    )
    console.log('[Search] Found:', searchResults.value.length, 'results')
  } catch (error) {
    console.error('Search failed:', error)
    searchResults.value = []
  } finally {
    isSearching.value = false
  }
}

function openAddFriendDialog(person: Contact) {
  selectedPersonForAdd.value = person
  friendRequestForm.value.remark = ''
  showAddFriendDialog.value = true
}

async function submitAddFriend() {
  if (!selectedPersonForAdd.value?.userId) return

  try {
    isSending.value = true
    await FriendshipAPI.sendFriendRequest({ 
      friendId: selectedPersonForAdd.value.userId,
      remark: friendRequestForm.value.remark || undefined
    })
    ElMessage.success('好友申请已发送')
    selectedPersonForAdd.value.isFriend = false
    showAddFriendDialog.value = false
  } catch (error: any) {
    ElMessage.error(error?.message || '发送失败')
  } finally {
    isSending.value = false
  }
}

function selectContact(contact: Contact) {
  selectedContact.value = contact
  loadMessages()
}

async function startChat(contact: Contact) {
  selectedContact.value = contact
  await loadMessages()
}

async function loadMessages() {
  if (!selectedContact.value?.userId) return
  
  try {
    const res = await ChatAPI.getMessages(selectedContact.value.userId)
    const resData = res as any
    const list = Array.isArray(res) ? res : (resData?.list || [])
    chatMessages.value = list.map((m: any) => ({
      ...m,
      isMine: false
    }))
    scrollToBottom()
  } catch (error) {
    console.error('Failed to load messages:', error)
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || !selectedContact.value?.userId) return
  
  isSending.value = true
  try {
    await ChatAPI.sendMessage({
      receiverId: selectedContact.value.userId,
      receiverUsername: selectedContact.value.name,
      content: inputMessage.value.trim()
    })
    
    chatMessages.value.push({
      id: Date.now(),
      content: inputMessage.value.trim(),
      createdAt: new Date().toISOString(),
      isMine: true,
      senderId: 0,
      receiverId: selectedContact.value.userId
    })
    
    inputMessage.value = ''
    scrollToBottom()
    ElMessage.success('发送成功')
  } catch (error: any) {
    console.error('Failed to send message:', error)
    ElMessage.error(error?.message || '发送失败')
  } finally {
    isSending.value = false
  }
}

function scrollToBottom() {
  setTimeout(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  }, 100)
}

function refreshContacts() {
  fetchContacts()
  ElMessage.success('已刷新')
}

function formatTime(time?: string): string {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  fetchContacts()

  // Listen for friend deleted events from other pages
  window.addEventListener('friend-deleted', handleFriendDeleted as EventListener)
})

onUnmounted(() => {
  window.removeEventListener('friend-deleted', handleFriendDeleted as EventListener)
})

function handleFriendDeleted(event: CustomEvent) {
  const { friendId } = event.detail
  console.log('[ChatRoom] Friend deleted:', friendId)
  // Remove from local contacts list
  contacts.value = contacts.value.filter(c => c.userId !== friendId)
  // If selected contact was deleted, clear selection
  if (selectedContact.value?.userId === friendId) {
    selectedContact.value = null
  }
}
</script>

<style scoped lang="scss">
.teacher-chat-container {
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
  
  .title { font-size: 20px; font-weight: 600; margin: 0; }
  .subtitle { font-size: 14px; color: #909399; }
}

.chat-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.contacts-sidebar {
  width: 300px;
  border-right: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
}

.sidebar-search {
  padding: 16px;
}

.contacts-tabs {
  display: flex;
  padding: 0 16px 12px;
  gap: 16px;
  border-bottom: 1px solid #f9f9f9;
}

.tab-item {
  font-size: 14px;
  color: #8c8c8c;
  cursor: pointer;
  padding-bottom: 8px;
  position: relative;
  
  &.active {
    color: #409EFF;
    font-weight: 600;
    &::after {
      content: '';
      position: absolute;
      bottom: 0;
      left: 0;
      right: 0;
      height: 2px;
      background: #409EFF;
    }
  }
  
  .count {
    font-size: 12px;
    margin-left: 4px;
    color: #409EFF;
  }
}

.contacts-list {
  flex: 1;
  overflow-y: auto;
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background 0.2s;
  
  &:hover { background: #f8f9fb; }
  &.active { background: #f0f7ff; }
  
  .contact-info {
    flex: 1;
    min-width: 0;
  }
  
  .contact-name {
    font-weight: 600;
    font-size: 14px;
    margin-bottom: 4px;
  }
  
  .contact-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    color: #909399;
  }
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-header {
  padding: 16px 24px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  align-items: center;
  
  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  
  .name { font-size: 16px; font-weight: 600; }
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  
  &.is-mine {
    flex-direction: row-reverse;
    
    .message-bubble {
      background: #409EFF;
      color: #fff;
    }
  }
}

.message-bubble {
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 12px;
  max-width: 400px;
  font-size: 14px;
}

.message-time {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.empty-chat,
.empty-messages {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;
  
  p { margin-top: 16px; }
}

.chat-input {
  padding: 16px 24px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  gap: 12px;
  
  :deep(.el-textarea) {
    flex: 1;
  }
}

.search-results {
  margin-top: 16px;
  max-height: 400px;
  overflow-y: auto;
}

.search-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 8px;
  transition: background 0.2s;
  
  &:hover {
    background: #f5f7fa;
  }
}

.search-info {
  flex: 1;
}

.search-name {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 4px;
}

.search-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #909399;
}

.add-friend-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px;
  background: #f8f9fb;
  border-radius: 12px;
  margin-bottom: 20px;
}

.add-friend-name {
  font-weight: 600;
  font-size: 18px;
  margin-top: 12px;
}

.add-friend-meta {
  font-size: 14px;
  color: #909399;
  margin-top: 4px;
}

.add-friend-form {
  margin-top: 16px;
}
</style>
