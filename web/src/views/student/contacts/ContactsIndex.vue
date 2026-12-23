<template>
  <div class="contacts-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <h1 class="page-title">
          <el-icon size="24"><User /></el-icon>
          联系人
        </h1>
        <span class="header-desc">管理您的好友和好友申请</span>
      </div>
    </div>

    <!-- 主内容区域 -->
    <div class="content-wrapper">
      <el-tabs v-model="activeTab" class="contacts-tabs">
        <!-- 好友列表 -->
        <el-tab-pane name="friends">
          <template #label>
            <span class="tab-label">
              <el-icon><UserFilled /></el-icon>
              <span>好友列表</span>
            </span>
          </template>
          <div class="tab-content">
            <FriendsList ref="friendsListRef" />
          </div>
        </el-tab-pane>

        <!-- 好友申请 -->
        <el-tab-pane name="requests">
          <template #label>
            <span class="tab-label">
              <el-icon><Bell /></el-icon>
              <span>好友申请</span>
              <el-badge v-if="pendingCount > 0" :value="pendingCount" class="tab-badge" />
            </span>
          </template>
          <div class="tab-content">
            <FriendRequests ref="friendRequestsRef" @requests-updated="refreshPendingCount" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { User, UserFilled, Bell } from '@element-plus/icons-vue'
import FriendsList from '../friends/FriendsList.vue'
import FriendRequests from '../friends/FriendRequests.vue'
import * as FriendAPI from '@/api/friends'

const activeTab = ref('friends')
const pendingCount = ref(0)
const friendsListRef = ref()
const friendRequestsRef = ref()

async function fetchPendingCount() {
  try {
    const res = await FriendAPI.getPendingRequests()
    const data = (res as any).data || res
    pendingCount.value = data.list?.length || 0
  } catch (error) {
    console.error('获取待处理申请数失败:', error)
    pendingCount.value = 0
  }
}

function refreshPendingCount() {
  fetchPendingCount()
}

onMounted(() => {
  fetchPendingCount()
})
</script>

<style scoped>
.contacts-page {
  padding: 24px;
  min-height: calc(100vh - 60px);
  background: #f5f7fa;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding: 20px 24px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.page-title .el-icon {
  color: #409eff;
}

.header-desc {
  font-size: 14px;
  color: #909399;
  padding-left: 16px;
  border-left: 1px solid #e4e7ed;
}

.content-wrapper {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.contacts-tabs {
  min-height: 500px;
}

.contacts-tabs :deep(.el-tabs__header) {
  margin-bottom: 20px;
  border-bottom: 2px solid #ebeef5;
}

.contacts-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.contacts-tabs :deep(.el-tabs__item) {
  font-size: 15px;
  height: 50px;
  line-height: 50px;
}

.tab-label {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 8px;
}

.tab-label .el-icon {
  font-size: 18px;
}

.tab-badge {
  margin-left: 6px;
}

.tab-badge :deep(.el-badge__content) {
  background: #f56c6c;
}

.tab-content {
  min-height: 400px;
}

:deep(.el-tab-pane) {
  min-height: 400px;
}
</style>
