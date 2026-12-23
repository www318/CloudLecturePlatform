<template>
  <el-container class="layout-container">
    <!-- Header -->
    <el-header class="header">
      <div class="logo-container">
        <el-icon :size="24" color="#409EFF"><Cloudy /></el-icon>
        <span class="logo-text">云讲义学习平台</span>
      </div>

      <el-menu
        mode="horizontal"
        :default-active="activeMenu"
        class="top-menu"
        router
      >
        <el-menu-item index="/teacher/home">首页仪表盘</el-menu-item>
        <el-menu-item index="/teacher/lectures">我的讲义</el-menu-item>
        <el-menu-item index="/teacher/share">讲义分享</el-menu-item>
        <el-menu-item index="/teacher/courses">我的课程</el-menu-item>
        <el-menu-item index="/teacher/faq">智能问答</el-menu-item>
        <el-menu-item index="/forum">论坛</el-menu-item>
        <el-menu-item index="/forum/my-posts">我的帖子</el-menu-item>
        <el-sub-menu index="/teacher/data-center">
          <template #title>学生数据</template>
          <el-menu-item index="/teacher/student-data">行为分析</el-menu-item>
          <el-menu-item index="/teacher/class-mgmt">班级管理</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/teacher/contacts">联系人</el-menu-item>
        <el-menu-item index="/teacher/chat">消息中心</el-menu-item>
        <el-menu-item index="/teacher/profile">个人中心</el-menu-item>
      </el-menu>

      <div class="header-right">
           <div style="position: relative; display: flex; align-items: center; gap: 8px;">
              <div style="position: relative; display: flex; align-items: center; cursor: pointer;" @click="showPopover = true">
                <el-icon :size="24" color="#409EFF" style="padding: 8px;"><Bell /></el-icon>
                <el-badge v-if="unreadCount > 0" :value="unreadCount" style="margin-left: -12px; margin-top: -8px;" />
              </div>
           </div>

           <div v-if="showPopover" style="position: fixed; top: 0; left: 0; right: 0; bottom: 0; z-index: 9998;" @click="showPopover = false"></div>
           <div v-if="showPopover" style="position: absolute; right: 10px; top: 45px; z-index: 9999; background: white; border-radius: 8px; box-shadow: 0 4px 12px rgba(0,0,0,0.15); padding: 16px; width: 320px;">
             <div class="popover-header">
               <span class="title">未读消息 ({{ unreadCount }})</span>
               <el-button link type="primary" size="small" @click="markAllRead">全部已读</el-button>
             </div>

             <el-scrollbar max-height="400px">
               <div class="notice-list" style="min-height: 100px;">
                 <div v-for="n in notifications" :key="n.id" class="notice-item" @click="handleNoticeClick(n)">
                   <div class="notice-icon" :class="n.type">
                     <el-icon><component :is="n.icon" /></el-icon>
                   </div>
                   <div class="notice-content">
                     <div class="notice-title">{{ n.title }}</div>
                     <div class="notice-time">{{ n.createdAt }}</div>
                   </div>
                   <div class="notice-check" @click.stop="messageStore.markMessageAsRead(n.id)">
                     <el-icon><Check /></el-icon>
                   </div>
                 </div>
                 <el-empty v-if="notifications.length === 0" description="暂无未读消息" :image-size="40" />
               </div>
             </el-scrollbar>

             <div class="popover-footer">
               <el-button block size="small" @click="router.push('/teacher/messages')">消息中心</el-button>
             </div>
           </div>

           <el-dropdown>
             <div class="user-info">
                <el-avatar :size="32" :src="userInfo.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${userInfo.name || 'Teacher'}`" />
               <span class="username">{{ userInfo.name }}</span>
               <el-icon><ArrowDown /></el-icon>
             </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="$router.push('/teacher/profile')">个人信息</el-dropdown-item>
                  <el-dropdown-item @click="showPasswordDialog = true">修改密码</el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
           </el-dropdown>
         </div>
    </el-header>

    <el-container>
      <!-- Sidebar -->
      <el-aside :width="isCollapse ? '64px' : '200px'" class="aside">
        <div class="sidebar-header" v-if="!isCollapse">快速导航</div>
        <el-menu
          :default-active="activeMenu"
          class="sidebar-menu"
          :collapse="isCollapse"
          router
        >
          <el-sub-menu index="/teacher/lectures">
            <template #title>
              <el-icon><Document /></el-icon>
              <span>我的讲义</span>
            </template>
            <el-menu-item index="/teacher/lectures?tab=all">全部</el-menu-item>
            <el-menu-item index="/teacher/lectures?tab=published">已发布</el-menu-item>
            <el-menu-item index="/teacher/lectures?tab=unshared">未分享</el-menu-item>
            <el-menu-item index="/teacher/lectures?tab=trash">回收站</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="/teacher/share">
            <template #title>
              <el-icon><Share /></el-icon>
              <span>讲义分享</span>
            </template>
            <el-menu-item index="/teacher/share?type=target">指定分享</el-menu-item>
            <el-menu-item index="/teacher/share?type=public">公开分享</el-menu-item>
            <el-menu-item index="/teacher/share?type=history">分享记录</el-menu-item>
          </el-sub-menu>

          <el-menu-item index="/teacher/courses">
            <el-icon><Collection /></el-icon>
            <span>我的课程</span>
          </el-menu-item>

          <el-sub-menu index="/teacher/student-data">
            <template #title>
              <el-icon><DataLine /></el-icon>
              <span>数据分析</span>
            </template>
            <el-menu-item index="/teacher/student-data">学生行为分析</el-menu-item>
            <el-menu-item index="/teacher/class-mgmt">班级管理</el-menu-item>
          </el-sub-menu>

          <el-menu-item index="/teacher/homework">
            <el-icon><EditPen /></el-icon>
            <span>作业管理</span>
          </el-menu-item>

          <el-menu-item index="/teacher/messages">
            <el-icon><ChatDotRound /></el-icon>
            <span>消息中心</span>
          </el-menu-item>

          <el-menu-item index="/forum">
            <el-icon><ChatLineSquare /></el-icon>
            <span>论坛</span>
          </el-menu-item>

          <el-menu-item index="/teacher/contacts">
            <el-icon><User /></el-icon>
            <span>联系人</span>
          </el-menu-item>

          <el-sub-menu index="/teacher/tools">
            <template #title>
              <el-icon><Tools /></el-icon>
              <span>个人工具</span>
            </template>
            <el-menu-item index="/teacher/annotate">我的批注</el-menu-item>
            <el-menu-item index="/teacher/favorites">收藏夹</el-menu-item>
          </el-sub-menu>
        </el-menu>

        <div class="storage-info" v-if="!isCollapse">
          <div class="storage-label">存储空间 (2.8GB/10GB)</div>
          <el-progress :percentage="28" :stroke-width="8" :show-text="false" />
          <el-button link type="primary" size="small">扩容申请</el-button>
        </div>
      </el-aside>

      <!-- Main -->
      <el-main class="main">
        <div class="main-content-inner">
          <router-view v-slot="{ Component }">
            <transition name="page-natural" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
        <footer class="footer">
          <p>© 2025 云讲义学习平台 | 技术支持：IT服务中心 | <el-button link>帮助中心</el-button></p>
        </footer>
      </el-main>
    </el-container>

    <!-- 修改密码对话框 -->
    <el-dialog v-model="showPasswordDialog" title="修改密码" width="400px" center>
      <el-form :model="passwordForm" label-position="top">
        <el-form-item label="当前密码">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPasswordDialog = false">取消</el-button>
        <el-button type="primary" @click="changePassword">确认修改</el-button>
      </template>
    </el-dialog>

    <!-- 重新登录提示对话框 -->
    <el-dialog v-model="showReLoginDialog" title="密码修改成功" width="400px" center :close-on-click-modal="false" :close-on-press-escape="false" :show-close="false">
      <div style="text-align: center; padding: 20px 0;">
        <el-icon :size="60" color="#67C23A" style="margin-bottom: 16px;"><SuccessFilled /></el-icon>
        <p style="font-size: 16px; color: #303133; margin-bottom: 8px;">密码修改成功！</p>
        <p style="font-size: 14px; color: #909399;">为了您的账户安全，请重新登录</p>
      </div>
      <template #footer>
        <el-button type="primary" size="large" @click="handleReLogin" style="width: 100%">
          重新登录
        </el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, markRaw, reactive, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton, ElMessage } from 'element-plus'
import { ElPopover } from 'element-plus'
import {
  Cloudy,
  Bell,
  ArrowDown,
  Document,
  Share,
  DataLine,
  Tools,
  ChatDotRound,
  User,
  InfoFilled,
  WarningFilled,
  Trophy,
  Check,
  EditPen,
  SuccessFilled,
  ChatLineSquare
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import { logout } from '@/api/auth'
import { clearToken } from '@/utils/request'
import { useMessageStore, type WebSocketNotification } from '@/stores/message'
import wsService from '@/utils/websocket'
import type { Message } from '@/api/messages'
import Cookies from 'js-cookie'

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()
const isCollapse = ref(false)
const activeMenu = computed(() => route.path)
const unreadCount = computed(() => messageStore.unreadCount)
const notifications = computed(() => {
  const list = messageStore.notifications
  return list
    .map(n => ({
      ...n,
      icon: markRaw(getIconByType(n.type))
    }))
})

const popoverRef = ref<InstanceType<typeof ElPopover> | null>(null)
const showPopover = ref(false)

function togglePopover() {
  console.log('togglePopover called, showPopover before:', showPopover.value)
  showPopover.value = !showPopover.value
  console.log('showPopover after:', showPopover.value)
  if (showPopover.value) {
    console.log('Fetching notifications...')
    messageStore.fetchNotifications()
    setTimeout(() => {
      console.log('After timeout - notifications:', messageStore.notifications)
    }, 100)
  }
}

function getIconByType(type: string): Component {
  const iconMap: Record<string, Component> = {
    homework: markRaw(Document),
    grade: markRaw(Trophy),
    reply: markRaw(ChatDotRound),
    system: markRaw(InfoFilled),
    warning: markRaw(WarningFilled),
    friend: markRaw(User)
  }
  return iconMap[type] || markRaw(Bell)
}

async function markAllRead() {
  await messageStore.markAllMessagesAsRead()
}

async function handleNoticeClick(n: Message) {
  if (!n.isRead) {
    await messageStore.markMessageAsRead(n.id)
  }
  router.push('/teacher/messages')
}

const userInfo = ref({
  name: '加载中...',
  avatar: ''
})

onMounted(() => {
  fetchUserInfo()

  // 确保 WebSocket 已连接
  if (!wsService.isConnected()) {
    wsService.autoConnectIfNeeded()
  }

  // 初始获取未读消息
  messageStore.fetchNotifications()
})

async function fetchUserInfo() {
  try {
    const res = await UserAPI.getUserProfile()
    userInfo.value = res as unknown as { name: string; avatar: string }
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
}

const handleLogout = async () => {
  try {
    await logout()
  } catch (e) {
    console.warn('Logout API failed:', e)
  }
  wsService.disconnect()
  clearToken()
  Cookies.remove('auth_token')
  Cookies.remove('auth_role')
  Cookies.remove('auth_user')
  router.push('/')
}

// 修改密码相关
const showPasswordDialog = ref(false)
const showReLoginDialog = ref(false)

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const changePassword = async () => {
  if (!passwordForm.currentPassword || !passwordForm.newPassword) {
    ElMessage.warning('请填写完整信息')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.error('两次输入的密码不一致')
    return
  }
  if (passwordForm.newPassword.length < 6) {
    ElMessage.error('新密码长度不能少于6位')
    return
  }

  try {
    await UserAPI.changePassword({
      currentPassword: passwordForm.currentPassword,
      newPassword: passwordForm.newPassword
    })
    showPasswordDialog.value = false
    Object.assign(passwordForm, { currentPassword: '', newPassword: '', confirmPassword: '' })
    // 显示重新登录对话框
    showReLoginDialog.value = true
  } catch (error: any) {
    console.error('修改密码失败:', error)
    ElMessage.error(error.response?.data?.message || '密码修改失败')
  }
}

const handleReLogin = () => {
  // 清除登录状态
  localStorage.removeItem('auth_token')
  localStorage.removeItem('auth_user')
  localStorage.removeItem('auth_role')
  // 同时清除 cookie
  document.cookie = 'auth_token=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
  document.cookie = 'auth_role=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
  document.cookie = 'auth_user=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;'
  // 关闭对话框
  showReLoginDialog.value = false
  // 跳转到登录页面
  router.push('/')
}
</script>

<style scoped>
.layout-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #dcdfe6;
  padding: 0 20px;
  background-color: #fff;
  z-index: 10;
}

.logo-container {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-text {
  font-size: 18px;
  font-weight: bold;
  color: #303133;
}

.top-menu {
  flex: 1;
  margin: 0 40px;
  border-bottom: none;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.notice-badge {
  cursor: pointer;
  transition: transform 0.2s;
}

.notice-badge:hover {
  transform: scale(1.1);
}

/* 通知弹窗样式 */
.popover-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 10px;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 10px;
}

.popover-header .title {
  font-weight: bold;
  font-size: 14px;
}

.notice-item {
  display: flex;
  gap: 12px;
  padding: 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  position: relative;
}

.notice-item:hover {
  background-color: #f5f7fa;
}

.notice-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.notice-icon.system { background: #409eff; }
.notice-icon.homework { background: #67c23a; }
.notice-icon.grade { background: #e6a23c; }
.notice-icon.message { background: #909399; }
.notice-icon.warning { background: #f56c6c; }

.notice-content {
  flex: 1;
  min-width: 0;
}

.notice-title {
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 4px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.notice-time {
  font-size: 11px;
  color: #909399;
}

.notice-check {
  display: flex;
  align-items: center;
  padding: 0 4px;
  color: #67c23a;
  cursor: pointer;
}

.notice-item:hover .notice-check {
  opacity: 0.6;
}

.notice-more {
  padding: 10px;
  text-align: center;
  font-size: 12px;
  color: #909399;
  background: #f9f9f9;
  margin-top: 5px;
  border-radius: 4px;
}

.popover-footer {
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
  margin-top: 10px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.username {
  font-size: 14px;
  color: #606266;
}

.aside {
  background-color: #fff;
  border-right: 1px solid #dcdfe6;
  display: flex;
  flex-direction: column;
  transition: width 0.3s;
}

.sidebar-header {
  padding: 15px 20px;
  font-size: 12px;
  font-weight: bold;
  color: #909399;
  text-transform: uppercase;
}

.sidebar-menu {
  border-right: none;
  flex: 1;
}

.storage-info {
  padding: 20px;
  border-top: 1px solid #f2f6fc;
}

.storage-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
}

.main {
  background-color: #f5f7fa;
  padding: 24px;
  display: flex;
  flex-direction: column;
  overflow-x: hidden;
}

.main-content-inner {
  flex: 1;
  max-width: 1600px;
  margin: 0 auto;
  width: 100%;
}

.footer {
  margin-top: 40px;
  padding: 24px 0;
  text-align: center;
  color: #bfbfbf;
  font-size: 13px;
}

/* Transition */
.page-natural-enter-active,
.page-natural-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.page-natural-enter-from {
  opacity: 0;
  transform: translateY(10px);
}

.page-natural-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

.main {
  scroll-behavior: smooth;
}
</style>
