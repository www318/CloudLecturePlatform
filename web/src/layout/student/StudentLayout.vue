<template>
  <el-container class="student-layout">
    <!-- Header -->
    <el-header class="student-header">
      <div class="header-left">
        <div class="logo" @click="router.push('/student')">
          <div class="logo-icon-wrap">
            <el-icon :size="24" color="#fff"><Cloudy /></el-icon>
          </div>
          <span class="logo-text">云讲义 <span class="accent">CloudLecture</span></span>
        </div>
      </div>

      <el-menu
        mode="horizontal"
        :default-active="activeMenu"
        class="student-nav"
        router
      >
        <el-menu-item index="/student/home">仪表盘</el-menu-item>
        <el-menu-item index="/student/faq">智能问答</el-menu-item>
        <el-menu-item index="/forum">论坛</el-menu-item>
        <el-menu-item index="/student/my-posts">我的帖子</el-menu-item>
        <el-menu-item index="/student/lectures">讲义广场</el-menu-item>
        <el-menu-item index="/student/homework">我的作业</el-menu-item>
        <el-menu-item index="/student/classes">我的班级</el-menu-item>
        <el-menu-item index="/student/messages">消息中心</el-menu-item>
        <el-menu-item index="/student/favorites">收藏书架</el-menu-item>
      </el-menu>

      <div class="header-right">
        <div class="notice-trigger" @click="goToNotifications">
          <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="notice-badge">
            <el-icon :size="22"><Bell /></el-icon>
          </el-badge>
        </div>

        <div class="user-dropdown-wrap">
          <el-dropdown trigger="click">
            <div class="user-profile-youth">
              <el-avatar :size="36" src="https://api.dicebear.com/7.x/avataaars/svg?seed=Student" class="user-avatar-glow" />
              <div class="user-meta">
                <span class="user-name">{{ userName }}</span>
                <span class="user-status">LV.8 知识达人</span>
              </div>
              <el-icon class="arrow-icon"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="youth-dropdown-menu">
                <el-dropdown-item @click="router.push('/student/profile')">
                  <el-icon><User /></el-icon>个人进化中心
                </el-dropdown-item>
                <el-dropdown-item @click="router.push('/student/history')">
                  <el-icon><Timer /></el-icon>学习轨迹
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout" class="logout-item">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-header>

    <el-container class="main-body">
      <!-- Sidebar -->
      <el-aside width="280px" class="student-sidebar" v-if="showSidebar">
        <div class="sidebar-search-youth">
          <el-input
            v-model="sideSearch"
            placeholder="搜索全站资源..."
            :prefix-icon="Search"
            clearable
            class="youth-sidebar-input"
          />
        </div>

        <div class="sidebar-section">
          <div class="section-title-youth">
            <span class="dot"></span> 资源分类导航
          </div>
          <div class="tree-container-youth">
            <el-scrollbar height="350px">
              <el-tree
                :data="categories"
                :props="defaultProps"
                @node-click="handleNodeClick"
                highlight-current
                class="category-tree-youth"
              >
                <template #default="{ node, data }">
                  <span class="custom-tree-node">
                    <el-icon v-if="data.icon" class="node-icon"><component :is="data.icon" /></el-icon>
                    <span class="node-label">{{ node.label }}</span>
                  </span>
                </template>
              </el-tree>
            </el-scrollbar>
          </div>
        </div>

        <div class="sidebar-section mt-32">
          <div class="section-title-youth">
            <span class="dot"></span> 快速传送门
          </div>
          <div class="quick-nav-youth">
            <div
              v-for="item in quickLinks"
              :key="item.path"
              class="quick-item"
              :class="{ active: route.fullPath === item.path }"
              @click="router.push(item.path)"
            >
              <div class="quick-icon" :style="{ background: item.color }">
                <el-icon><component :is="item.icon" /></el-icon>
              </div>
              <span class="quick-label">{{ item.label }}</span>
              <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
          </div>
        </div>

        <div class="sidebar-ad-card">
          <div class="ad-content">
            <h4>学霸挑战赛</h4>
            <p>参与答题赢取限定勋章 ✨</p>
            <el-button size="small" round type="primary">立即围观</el-button>
          </div>
        </div>
      </el-aside>

      <!-- Main Content -->
      <el-main class="student-main">
        <div class="content-wrapper">
          <router-view v-slot="{ Component }">
            <transition name="page-natural" mode="out-in">
              <component :is="Component" :key="route.fullPath" />
            </transition>
          </router-view>
        </div>
        <el-footer class="student-footer-youth">
          <div class="footer-content">
            <p>© 2026 云讲义平台 | 数字化讲义闭环生态 🚀</p>
            <div class="footer-links">
              <span>帮助中心</span>
              <span class="divider"></span>
              <span>隐私协议</span>
              <span class="divider"></span>
              <span>问题反馈</span>
            </div>
          </div>
        </el-footer>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, markRaw, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Cloudy, Bell, ArrowDown, Search, Timer, EditPen,
  Monitor, Management, Notebook, Connection,
  ChatDotRound, Document, Trophy, InfoFilled, WarningFilled,
  User, SwitchButton, ArrowRight, Collection, Star
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import * as CategoryAPI from '@/api/categories'
import type { Category } from '@/types'
import { useMessageStore, type WebSocketNotification } from '@/stores/message'
import { logout } from '@/api/auth'
import { clearToken } from '@/utils/request'
import wsService from '@/utils/websocket'
import Cookies from 'js-cookie'

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()

const unreadCount = computed(() => messageStore.unreadCount)
const userName = ref('同学')
const activeMenu = computed(() => route.path)
const sideSearch = ref('')

const quickLinks = [
  { label: '最近浏览记录', path: '/student/history', icon: markRaw(Timer), color: '#667eea' },
  { label: '我的收藏书架', path: '/student/favorites', icon: markRaw(Star), color: '#ff9f43' },
  { label: '我的联系人', path: '/student/contacts', icon: markRaw(Connection), color: '#6ab04c' },
  { label: '在线聊天室', path: '/student/messages', icon: markRaw(ChatDotRound), color: '#3498db' },
  { label: '我的作业', path: '/student/homework', icon: markRaw(EditPen), color: '#ff6b6b' },
  { label: '灵感标注集', path: '/student/profile?tab=annotate', icon: markRaw(Collection), color: '#feca57' },
  { label: '我的勋章墙', path: '/student/profile?tab=medals', icon: markRaw(Trophy), color: '#48dbfb' }
]

onMounted(() => {
  // 确保 WebSocket 已连接
  if (!wsService.isConnected()) {
    wsService.autoConnectIfNeeded()
  }

  // 初始化消息数据
  messageStore.fetchNotifications()
  messageStore.fetchUnreadCount()

  fetchUserInfo()
  fetchCategories()
})

onUnmounted(() => {
  // 移除监听器
  const handler = ((e: CustomEvent) => {
    messageStore.addNotification(e.detail as WebSocketNotification)
  }) as EventListener
  window.removeEventListener('ws-notification', handler)
})

async function fetchCategories() {
  try {
    const res = await CategoryAPI.getCategories()
    const data = (res as unknown as { data: Category[] }).data || []
    if (data.length > 0) {
      categories.value = data
    }
  } catch {
    // Keep defaults if failed
  }
}

function getIconByType(type: string): Component {
  const iconMap: Record<string, Component> = {
    homework: markRaw(Document),
    grade: markRaw(Trophy),
    reply: markRaw(ChatDotRound),
    system: markRaw(InfoFilled),
    warning: markRaw(WarningFilled)
  }
  return iconMap[type] || markRaw(Bell)
}

async function fetchUserInfo() {
  try {
    const res = await UserAPI.getUserProfile()
    const data = res as Record<string, unknown>
    userName.value = (data?.name as string) || '同学'
  } catch {
    userName.value = '同学'
  }
}

function goToNotifications() {
  // 跳转到消息中心的消息通知Tab
  router.push({
    path: '/student/messages',
    query: { tab: 'notifications' }
  })
}

const showSidebar = computed(() => {
  return route.path.startsWith('/student')
})

const categories = ref([
  {
    label: '计算机科学',
    icon: markRaw(Monitor),
    children: [
      { label: '编程语言', children: [{ label: 'Java' }, { label: 'Python' }, { label: 'C++' }] },
      { label: '软件工程', children: [{ label: '架构设计' }, { label: '质量保证' }] },
      { label: '人工智能', children: [{ label: '机器学习' }, { label: '深度学习' }] }
    ]
  },
  {
    label: '经济管理',
    icon: markRaw(Management),
    children: [
      { label: '金融学', children: [{ label: '投资学' }, { label: '货币银行' }] },
      { label: '工商管理', children: [{ label: '人力资源' }, { label: '市场营销' }] }
    ]
  },
  {
    label: '人文社科',
    icon: markRaw(Notebook),
    children: [
      { label: '中国文学', children: [{ label: '古代文学' }, { label: '现当代文学' }] },
      { label: '哲学', children: [{ label: '中外哲学史' }] }
    ]
  },
  {
    label: '理工基础',
    icon: markRaw(Connection),
    children: [
      { label: '高等数学', children: [{ label: '微积分' }, { label: '线性代数' }] },
      { label: '大学物理', children: [{ label: '力学' }, { label: '电磁学' }] }
    ]
  }
])

const defaultProps = {
  children: 'children',
  label: 'label'
}

const handleNodeClick = (data: { label: string }) => {
  router.push({ path: '/student/lectures', query: { cat: data.label } })
}

const handleLogout = async () => {
  try {
    await logout()
  } catch (e) {
    console.warn('Logout API call failed:', e)
  }
  wsService.disconnect()
  clearToken()
  Cookies.remove('auth_token')
  Cookies.remove('auth_role')
  Cookies.remove('auth_user')
  router.push('/')
}
</script>

<style scoped>
.student-layout {
  height: 100vh;
  background: #f5f7fa;
}

/* Header - Professional Style */
.student-header {
  height: 64px !important;
  background: #ffffff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 32px;
  position: sticky;
  top: 0;
  z-index: 1000;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.header-left .logo {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  transition: opacity 0.3s;
}

.header-left .logo:hover {
  opacity: 0.85;
}

.logo-icon-wrap {
  width: 36px;
  height: 36px;
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.25);
}

.logo-text {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
  letter-spacing: -0.3px;
}

.logo-text .accent {
  color: #409eff;
  font-weight: 600;
}

.student-nav {
  flex: 1;
  margin: 0 48px;
  border-bottom: none;
  background: transparent;
  display: flex;
  justify-content: center;
}

.student-nav :deep(.el-menu-item) {
  height: 64px;
  line-height: 64px;
  font-size: 14px;
  font-weight: 600;
  color: #606266;
  border-bottom: 2px solid transparent !important;
  transition: all 0.3s;
  padding: 0 20px;
}

.student-nav :deep(.el-menu-item:hover) {
  background: transparent !important;
  color: #409eff !important;
}

.student-nav :deep(.el-menu-item.is-active) {
  color: #409eff !important;
  border-bottom: 2px solid #409eff !important;
  background: transparent !important;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.notice-trigger {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  color: #606266;
}

.notice-trigger:hover {
  background: #f5f7fa;
  color: #409eff;
}

.user-profile-youth {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.3s;
  background: #f5f7fa;
}

.user-profile-youth:hover {
  background: #ecf5ff;
}

.user-avatar-glow {
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);
}

.user-meta {
  display: flex;
  flex-direction: column;
}

.user-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  line-height: 1.2;
}

.user-status {
  font-size: 12px;
  color: #909399;
}

.arrow-icon {
  font-size: 12px;
  color: #909399;
  transition: transform 0.3s;
}

.user-profile-youth:hover .arrow-icon {
  transform: rotate(180deg);
}

/* Sidebar Styling */
.student-sidebar {
  background: #ffffff;
  border-right: 1px solid #e4e7ed;
  padding: 20px;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 64px);
}

.sidebar-search-youth {
  margin-bottom: 20px;
}

.youth-sidebar-input :deep(.el-input__wrapper) {
  border-radius: 8px;
  background: #f5f7fa;
  box-shadow: none !important;
  border: 1px solid #e4e7ed;
  transition: all 0.3s;
}

.youth-sidebar-input :deep(.el-input__wrapper:hover) {
  border-color: #409eff;
}

.youth-sidebar-input :deep(.el-input__wrapper.is-focus) {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.section-title-youth {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 4px;
}

.section-title-youth .dot {
  width: 4px;
  height: 4px;
  background: #409eff;
  border-radius: 50%;
}

.category-tree-youth {
  --el-tree-node-hover-bg-color: #ecf5ff;
  background: transparent;
}

.category-tree-youth :deep(.el-tree-node__content) {
  height: 36px;
  border-radius: 6px;
  margin-bottom: 2px;
  transition: all 0.3s;
}

.category-tree-youth :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background-color: #ecf5ff !important;
  color: #409eff;
  font-weight: 600;
}

.custom-tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #606266;
}

.node-icon {
  font-size: 16px;
  color: #909399;
}

.is-current .node-icon {
  color: #409eff;
}

.quick-nav-youth {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.quick-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  background: #f5f7fa;
}

.quick-item:hover {
  background: #ecf5ff;
  transform: translateX(4px);
}

.quick-item.active {
  background: #ecf5ff;
  border-left: 3px solid #409eff;
}

.quick-icon {
  width: 32px;
  height: 32px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 16px;
}

.quick-label {
  flex: 1;
  font-size: 13px;
  font-weight: 600;
  color: #606266;
}

.quick-item .arrow {
  font-size: 12px;
  color: #c0c4cc;
  opacity: 0;
  transition: opacity 0.3s;
}

.quick-item:hover .arrow {
  opacity: 1;
}

.sidebar-ad-card {
  margin-top: 24px;
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 12px;
  padding: 20px;
  color: #fff;
  position: relative;
  overflow: hidden;
}

.sidebar-ad-card::after {
  content: '🎯';
  position: absolute;
  right: -10px;
  bottom: -10px;
  font-size: 56px;
  opacity: 0.15;
}

.ad-content h4 {
  font-size: 15px;
  font-weight: 700;
  margin: 0 0 8px;
}

.ad-content p {
  font-size: 12px;
  opacity: 0.9;
  margin: 0 0 12px;
}

.ad-content .el-button {
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: #fff;
}

.ad-content .el-button:hover {
  background: rgba(255, 255, 255, 0.3);
  border-color: rgba(255, 255, 255, 0.5);
}

/* Main Content Area */
.student-main {
  padding: 24px 32px;
  background: #f5f7fa;
  overflow-x: hidden;
}

.content-wrapper {
  min-height: calc(100vh - 200px);
}

.student-footer-youth {
  padding: 40px 0 32px;
  border-top: 1px solid #e4e7ed;
  background: transparent;
  margin-top: 40px;
}

.footer-content {
  text-align: center;
  color: #909399;
}

.footer-content p {
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 8px;
}

.footer-links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  font-weight: 500;
}

.footer-links span {
  cursor: pointer;
  transition: color 0.3s;
}

.footer-links span:hover {
  color: #409eff;
}

.divider {
  width: 1px;
  height: 12px;
  background: #dcdfe6;
}

/* Page Transitions */
.page-natural-enter-active,
.page-natural-leave-active {
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.page-natural-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.page-natural-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

.student-main {
  scroll-behavior: smooth;
}

/* Dropdown Menu Styling */
.youth-dropdown-menu {
  border-radius: 12px;
  padding: 6px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  border: 1px solid #e4e7ed;
}

.youth-dropdown-menu :deep(.el-dropdown-menu__item) {
  border-radius: 8px;
  padding: 10px 14px;
  font-weight: 600;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
  transition: all 0.3s;
}

.youth-dropdown-menu :deep(.el-dropdown-menu__item:hover) {
  background: #ecf5ff;
  color: #409eff;
}

.logout-item {
  color: #f56c6c !important;
}

.logout-item:hover {
  background: #fef0f0 !important;
}

.mt-32 {
  margin-top: 24px;
}
</style>
