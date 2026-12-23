<template>
  <div class="friends-list-container">
    <!-- 顶部搜索区 -->
    <div class="search-header">
      <div class="search-box">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索好友..."
          :prefix-icon="Search"
          clearable
          @input="handleSearch"
          class="search-input"
        />
      </div>
      <el-button type="primary" :icon="Plus" @click="showAddDialog = true">添加好友</el-button>
    </div>

    <!-- 好友列表 -->
    <div class="friends-content" v-loading="loading">
      <div v-if="filteredFriends.length === 0" class="empty-state">
        <el-empty description="还没有好友，快去添加吧！" />
      </div>

      <div v-else class="friends-grid">
        <div v-for="friend in filteredFriends" :key="friend.userId" class="friend-card">
          <div class="friend-avatar">
            <el-avatar :size="64" :src="friend.avatar">
              {{ friend.name?.charAt(0) || '?' }}
            </el-avatar>
          </div>
          <div class="friend-info">
            <h3 class="friend-name">{{ friend.name }}</h3>
            <span class="friend-role" :class="friend.role">{{ friend.role }}</span>
            <p class="friend-group">{{ friend.groupName || friend.group }}</p>
          </div>
          <div class="friend-actions">
            <el-button type="primary" size="small" @click="openChat(friend)">
              <el-icon><ChatDotRound /></el-icon> 聊天
            </el-button>
            <el-button type="danger" size="small" @click="confirmDelete(friend)">
              <el-icon><Delete /></el-icon> 删除
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 添加好友对话框 -->
    <el-dialog v-model="showAddDialog" title="添加好友" width="500px" class="add-friend-dialog">
      <el-form :model="addFriendForm" label-position="top">
        <el-form-item label="搜索用户">
          <el-input
            v-model="addFriendForm.keyword"
            placeholder="输入用户名或姓名搜索"
            @input="searchUsers"
            :prefix-icon="Search"
          />
        </el-form-item>

        <!-- 搜索结果 -->
        <div v-if="searchResults.length > 0" class="search-results">
          <h4>搜索结果</h4>
          <div v-for="user in searchResults" :key="user.id" class="user-item">
            <el-avatar :size="40" :src="user.avatar">
              {{ user.name?.charAt(0) || '?' }}
            </el-avatar>
            <div class="user-info">
              <span class="user-name">{{ user.name }}</span>
              <span class="user-role">{{ user.role }}</span>
            </div>
            <el-button
              type="primary"
              size="small"
              :disabled="user.isFriend"
              @click="sendRequest(user)"
            >
              {{ user.isFriend ? '已是好友' : '添加' }}
            </el-button>
          </div>
        </div>

        <el-form-item label="验证消息">
          <el-input
            v-model="addFriendForm.message"
            type="textarea"
            :rows="3"
            placeholder="输入验证消息（可选）"
          />
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Plus, ChatDotRound, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as FriendAPI from '@/api/friends'

interface Friend {
  userId: number
  name: string
  role: string
  avatar?: string
  groupName?: string
  group?: string
  username?: string
}

const router = useRouter()
const loading = ref(false)
const friends = ref<Friend[]>([])
const searchKeyword = ref('')
const showAddDialog = ref(false)
const addFriendForm = ref({
  keyword: '',
  message: ''
})
const searchResults = ref<any[]>([])
const isSearching = ref(false)

onMounted(() => {
  fetchFriends()
})

async function fetchFriends() {
  loading.value = true
  try {
    const res = await FriendAPI.getFriends()
    const data = (res as any).data || (res as any)
    friends.value = data.list || []
  } catch (error) {
    console.error('获取好友列表失败:', error)
    ElMessage.error('获取好友列表失败')
  } finally {
    loading.value = false
  }
}

const filteredFriends = computed(() => {
  if (!searchKeyword.value) return friends.value
  const keyword = searchKeyword.value.toLowerCase()
  return friends.value.filter(f =>
    f.name?.toLowerCase().includes(keyword) ||
    f.username?.toLowerCase().includes(keyword)
  )
})

async function handleSearch() {
  // 搜索在computed中处理
}

async function searchUsers() {
  if (!addFriendForm.value.keyword.trim()) {
    searchResults.value = []
    return
  }

  isSearching.value = true
  try {
    const res = await FriendAPI.searchUsers(addFriendForm.value.keyword)
    searchResults.value = res.data || res || []
    // 标记已是好友的用户
    const friendIds = friends.value.map(f => f.userId)
    searchResults.value = searchResults.value.map(user => ({
      ...user,
      isFriend: friendIds.includes(user.id) || friendIds.includes(user.userId)
    }))
  } catch (error) {
    console.error('搜索用户失败:', error)
  } finally {
    isSearching.value = false
  }
}

async function sendRequest(user: any) {
  try {
    await FriendAPI.sendFriendRequest(user.id || user.userId, addFriendForm.value.message)
    ElMessage.success('好友申请已发送')
    addFriendForm.value.keyword = ''
    addFriendForm.value.message = ''
    searchResults.value = []
    showAddDialog.value = false
  } catch (error) {
    console.error('发送好友申请失败:', error)
    ElMessage.error('发送好友申请失败')
  }
}

function openChat(friend: Friend) {
  router.push(`/student/chat/${friend.userId}`)
}

function confirmDelete(friend: Friend) {
  ElMessageBox.confirm(
    `确定要删除好友 ${friend.name} 吗？`,
    '删除好友',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await FriendAPI.deleteFriend(friend.userId)
      ElMessage.success('已删除好友')
      fetchFriends()
    } catch (error) {
      console.error('删除好友失败:', error)
      ElMessage.error('删除好友失败')
    }
  }).catch(() => {})
}
</script>

<style scoped>
.friends-list-container {
  padding: 20px;
}

.search-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  gap: 16px;
}

.search-box {
  flex: 1;
  max-width: 400px;
}

.search-input {
  width: 100%;
}

.friends-content {
  min-height: 400px;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
}

.friends-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.friend-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  transition: all 0.3s;
}

.friend-card:hover {
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.friend-avatar {
  position: relative;
}

.friend-info {
  text-align: center;
}

.friend-name {
  margin: 0 0 4px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.friend-role {
  display: inline-block;
  padding: 2px 12px;
  border-radius: 20px;
  font-size: 12px;
  margin-bottom: 8px;
}

.friend-role.学生 {
  background: #e8f5e9;
  color: #4caf50;
}

.friend-role.教师 {
  background: #e3f2fd;
  color: #2196f3;
}

.friend-role.管理员 {
  background: #fff3e0;
  color: #ff9800;
}

.friend-group {
  margin: 0;
  font-size: 13px;
  color: #909399;
}

.friend-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.search-results {
  margin: 16px 0;
}

.search-results h4 {
  margin: 0 0 12px;
  font-size: 14px;
  color: #606266;
}

.user-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 8px;
  margin-bottom: 8px;
  background: #f5f7fa;
}

.user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.user-name {
  font-weight: 600;
  color: #303133;
}

.user-role {
  font-size: 12px;
  color: #909399;
}

.add-friend-dialog :deep(.el-dialog__body) {
  padding-top: 10px;
}
</style>
