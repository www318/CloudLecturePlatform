<template>
  <el-container class="admin-layout">
    <!-- Header -->
    <el-header class="admin-header">
      <div class="header-left">
        <div class="logo" @click="$router.push('/admin')">
          <el-icon :size="28" color="#409EFF"><Cloudy /></el-icon>
          <span class="logo-text">云讲义管理后台</span>
        </div>
        <el-menu
          mode="horizontal"
          :default-active="activeTopMenu"
          class="top-nav-menu"
          router
        >
          <el-menu-item index="/admin/dashboard">仪表盘</el-menu-item>
          <el-menu-item index="/admin/lectures">讲义管理</el-menu-item>
          <el-menu-item index="/admin/users">用户管理</el-menu-item>
          <el-menu-item index="/admin/faq">FAQ管理</el-menu-item>
          <el-menu-item index="/admin/categories">分类管理</el-menu-item>
          <el-menu-item index="/admin/config">系统配置</el-menu-item>
          <el-menu-item index="/admin/stats">数据统计</el-menu-item>
        </el-menu>
      </div>

      <div class="header-right">
        <div class="status-indicator">
          <el-icon color="#67C23A"><CircleCheckFilled /></el-icon>
          <span class="status-text">系统运行正常</span>
        </div>
        <el-divider direction="vertical" />
        <el-dropdown trigger="click">
          <div class="admin-profile">
            <el-avatar :size="36" :src="userInfo.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${userInfo.name || 'Admin'}`" />
            <span class="admin-name">{{ userInfo.name }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="$router.push('/admin/profile')">个人中心</el-dropdown-item>
              <el-dropdown-item @click="showPasswordDialog = true">修改密码</el-dropdown-item>
              <el-dropdown-item>系统日志</el-dropdown-item>
              <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>

    <el-container class="admin-body">
      <!-- Sidebar -->
      <el-aside :width="isCollapse ? '64px' : '220px'" class="admin-sidebar">
        <div class="sidebar-title" v-if="!isCollapse">功能导航</div>
        <el-scrollbar>
          <el-menu
            :default-active="activeMenu"
            class="sidebar-el-menu"
            :collapse="isCollapse"
            router
            unique-opened
          >
            <el-sub-menu index="user-mgmt">
              <template #title>
                <el-icon><User /></el-icon>
                <span>用户管理</span>
              </template>
              <el-menu-item index="/admin/users">账号管理</el-menu-item>
              <el-menu-item index="/admin/users/import">批量导入</el-menu-item>
              <el-menu-item index="/admin/users/role-manager">管理员分配</el-menu-item>
              <el-menu-item index="/admin/users/permissions">权限规则</el-menu-item>
            </el-sub-menu>

            <el-menu-item index="/admin/courses">
              <el-icon><Files /></el-icon>
              <span>课程管理</span>
            </el-menu-item>

            <el-menu-item index="/admin/lectures">
              <el-icon><Document /></el-icon>
              <span>讲义管理</span>
            </el-menu-item>

            <el-menu-item index="/admin/lectures/pending">
              <el-icon><Bell /></el-icon>
              <span>审核待处理</span>
            </el-menu-item>

            <el-menu-item index="/admin/forum/moderation">
              <el-icon><ChatDotSquare /></el-icon>
              <span>帖子审核</span>
            </el-menu-item>

            <el-sub-menu index="cat-mgmt">
              <template #title>
                <el-icon><Files /></el-icon>
                <span>讲义分类管理</span>
              </template>
              <el-menu-item index="/admin/categories">分类树</el-menu-item>
              <el-menu-item index="/admin/categories/adjust">批量调整</el-menu-item>
              <el-menu-item index="/admin/categories/stats">分类统计</el-menu-item>
            </el-sub-menu>

            <el-sub-menu index="sys-config">
              <template #title>
                <el-icon><Setting /></el-icon>
                <span>系统配置</span>
              </template>
              <el-menu-item index="/admin/config?tab=permissions">权限规则</el-menu-item>
              <el-menu-item index="/admin/config?tab=storage">存储配置</el-menu-item>
              <el-menu-item index="/admin/config?tab=files">文件配置</el-menu-item>
              <el-menu-item index="/admin/config?tab=params">参数配置</el-menu-item>
            </el-sub-menu>

            <el-sub-menu index="data-stats">
              <template #title>
                <el-icon><PieChart /></el-icon>
                <span>数据统计</span>
              </template>
              <el-menu-item index="/admin/stats?tab=overall">平台概览</el-menu-item>
              <el-menu-item index="/admin/stats?tab=subject">学科维度</el-menu-item>
              <el-menu-item index="/admin/stats?tab=user">师生维度</el-menu-item>
              <el-menu-item index="/admin/stats?tab=export">报表导出</el-menu-item>
            </el-sub-menu>

            <el-sub-menu index="ops-tools">
              <template #title>
                <el-icon><Tools /></el-icon>
                <span>运维工具</span>
              </template>
              <el-menu-item index="/admin/maintenance">工具概览</el-menu-item>
              <el-menu-item index="/admin/maintenance/logs">日志查看</el-menu-item>
              <el-menu-item index="/admin/maintenance/monitor">异常监控</el-menu-item>
            </el-sub-menu>
          </el-menu>
        </el-scrollbar>

        <div class="sidebar-footer" v-if="!isCollapse">
          <div class="version">V 2.1.0 Stable</div>
          <el-button link type="primary" size="small">在线客服</el-button>
        </div>

        <div class="collapse-btn" @click="isCollapse = !isCollapse">
          <el-icon><Expand v-if="isCollapse" /><Fold v-else /></el-icon>
        </div>
      </el-aside>

      <!-- Main -->
      <el-main class="admin-main">
        <div class="main-wrapper">
          <router-view v-slot="{ Component }">
            <transition name="page-natural" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
        <el-footer class="admin-footer">
          <div class="footer-left">© 2026 云讲义学习平台 版权所有</div>
          <div class="footer-right">
            <el-button link>技术支持</el-button>
            <el-divider direction="vertical" />
            <el-button link>帮助中心</el-button>
          </div>
        </el-footer>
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
import { ref, computed, onMounted, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Cloudy, User, Files, Setting, PieChart, Tools,
  CircleCheckFilled, ArrowDown, Expand, Fold,
  SuccessFilled, Document, Bell, ChatDotSquare
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import { logout } from '@/api/auth'
import { clearToken } from '@/utils/request'
import wsService from '@/utils/websocket'
import Cookies from 'js-cookie'

const route = useRoute()
const router = useRouter()
const isCollapse = ref(false)

const userInfo = ref({
  name: '',
  avatar: ''
})

onMounted(() => {
  const cachedUser = JSON.parse(localStorage.getItem('auth_user') || '{}')
  if (cachedUser) {
    userInfo.value.name = cachedUser.name || '管理员'
    userInfo.value.avatar = cachedUser.avatar || ''
  }
  fetchUserInfo()

  if (!wsService.isConnected()) {
    wsService.autoConnectIfNeeded()
  }
})

async function fetchUserInfo() {
  try {
    const res: any = await UserAPI.getUserProfile()
    userInfo.value = res
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
}

const activeMenu = computed(() => route.path)
const activeTopMenu = computed(() => {
  const pathParts = route.path.split('/')
  if (pathParts.length >= 3) {
    return `/admin/${pathParts[2]}`
  }
  return '/admin/dashboard'
})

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
.admin-layout {
  height: 100vh;
  background-color: #f5f7f9;
}

.admin-header {
  height: 60px;
  background: #fff;
  border-bottom: 1px solid #e6e8eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 40px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.logo-text {
  font-size: 18px;
  font-weight: bold;
  color: #2c3e50;
  white-space: nowrap;
}

.top-nav-menu {
  border-bottom: none;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

.admin-profile {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background 0.2s;
}

.admin-profile:hover {
  background: #f5f7f9;
}

.admin-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.admin-body {
  height: calc(100vh - 60px);
}

.admin-sidebar {
  background: #fff;
  border-right: 1px solid #e6e8eb;
  display: flex;
  flex-direction: column;
  transition: width 0.3s;
  position: relative;
}

.sidebar-title {
  padding: 16px 20px;
  font-size: 14px;
  font-weight: bold;
  color: #909399;
}

.sidebar-el-menu {
  border-right: none;
}

.sidebar-footer {
  padding: 16px 20px;
  border-top: 1px solid #f2f4f7;
  font-size: 12px;
}

.version {
  color: #c0c4cc;
  margin-bottom: 4px;
}

.collapse-btn {
  position: absolute;
  bottom: 80px;
  right: -12px;
  width: 24px;
  height: 24px;
  background: #fff;
  border: 1px solid #e6e8eb;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  z-index: 10;
}

.admin-main {
  padding: 20px;
  display: flex;
  flex-direction: column;
  overflow-x: hidden;
}

.main-wrapper {
  flex: 1;
}

.admin-footer {
  height: 40px;
  background: transparent;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #909399;
  font-size: 13px;
  padding: 0;
  margin-top: 20px;
}

/* Transitions */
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

.admin-main {
  scroll-behavior: smooth;
}
</style>
