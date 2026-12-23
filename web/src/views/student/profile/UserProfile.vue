<template>
  <div class="user-profile">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1 class="page-title">个人中心</h1>
      <span class="page-subtitle">Manage Your Account</span>
    </div>

    <div class="profile-container">
      <!-- 左侧边栏 - 用户信息卡片 -->
      <div class="profile-sidebar">
        <el-card class="user-card" shadow="hover">
          <div class="user-header">
            <el-avatar :size="100" :src="userInfo.avatar || defaultAvatar" class="user-avatar" />
            <div class="user-level">
              <el-tag type="primary" effect="dark" size="small">
                {{ userInfo.role === 'teacher' ? '教师' : userInfo.role === 'admin' ? '管理员' : '学生' }} LV.{{ userInfo.level || 1 }}
              </el-tag>
            </div>
          </div>
          <div class="user-info">
            <h2 class="user-name">{{ userInfo.name || userInfo.username || '未设置姓名' }}</h2>
            <p class="user-username">@{{ userInfo.username }}</p>
            <p v-if="userInfo.bio" class="user-bio">{{ userInfo.bio }}</p>
          </div>
          <el-divider />
          <div class="user-stats">
            <div class="stat-item">
              <span class="stat-value">{{ progress.totalCourses || 0 }}</span>
              <span class="stat-label">在修课程</span>
            </div>
            <div class="stat-item">
              <span class="stat-value">{{ progress.completedCourses || 0 }}</span>
              <span class="stat-label">已完成</span>
            </div>
            <div class="stat-item">
              <span class="stat-value">{{ medals.length }}</span>
              <span class="stat-label">荣誉徽章</span>
            </div>
          </div>
        </el-card>

        <!-- 菜单导航 -->
        <el-card class="menu-card" shadow="hover">
          <el-menu :default-active="activeMenu" @select="handleMenuSelect">
            <el-menu-item index="overview">
              <el-icon><DataBoard /></el-icon>
              <span>账户概览</span>
            </el-menu-item>
            <el-menu-item index="profile">
              <el-icon><User /></el-icon>
              <span>个人资料</span>
            </el-menu-item>
            <el-menu-item index="security">
              <el-icon><Lock /></el-icon>
              <span>账户安全</span>
            </el-menu-item>
            <el-menu-item index="medals">
              <el-icon><Medal /></el-icon>
              <span>我的荣誉</span>
            </el-menu-item>
            <el-menu-item index="devices">
              <el-icon><Monitor /></el-icon>
              <span>登录设备</span>
            </el-menu-item>
          </el-menu>
        </el-card>
      </div>

      <!-- 右侧内容区 -->
      <div class="profile-main">
        <!-- 账户概览 -->
        <el-card v-show="activeMenu === 'overview'" class="content-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3>账户概览</h3>
              <span class="card-subtitle">Account Overview</span>
            </div>
          </template>

          <el-row :gutter="24">
            <el-col :span="8">
              <div class="overview-stat-card">
                <div class="stat-icon primary">
                  <el-icon><Reading /></el-icon>
                </div>
                <div class="stat-info">
                  <span class="stat-number">{{ progress.totalCourses || 0 }}</span>
                  <span class="stat-desc">在修课程</span>
                </div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="overview-stat-card">
                <div class="stat-icon success">
                  <el-icon><SuccessFilled /></el-icon>
                </div>
                <div class="stat-info">
                  <span class="stat-number">{{ progress.completedCourses || 0 }}</span>
                  <span class="stat-desc">已完成课程</span>
                </div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="overview-stat-card">
                <div class="stat-icon warning">
                  <el-icon><Trophy /></el-icon>
                </div>
                <div class="stat-info">
                  <span class="stat-number">{{ medals.length }}</span>
                  <span class="stat-desc">获得荣誉</span>
                </div>
              </div>
            </el-col>
          </el-row>

          <el-divider />

          <div class="account-info-section">
            <h4>账户信息</h4>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="用户ID">{{ userInfo.id }}</el-descriptions-item>
              <el-descriptions-item label="用户名">{{ userInfo.username }}</el-descriptions-item>
              <el-descriptions-item label="角色">
                <el-tag :type="getRoleType(userInfo.role)">
                  {{ getRoleText(userInfo.role) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="账户状态">
                <el-tag type="success">正常</el-tag>
              </el-descriptions-item>
              <el-descriptions-item v-if="userInfo.email" label="邮箱">{{ userInfo.email }}</el-descriptions-item>
              <el-descriptions-item v-else label="邮箱">未绑定</el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>

        <!-- 个人资料 -->
        <el-card v-show="activeMenu === 'profile'" class="content-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3>个人资料</h3>
              <span class="card-subtitle">Personal Information</span>
            </div>
          </template>

          <el-form :model="profileForm" label-position="top" class="profile-form">
            <el-form-item label="头像">
              <div class="avatar-upload">
                <el-avatar :size="80" :src="profileForm.avatar || defaultAvatar" />
                <el-upload
                  class="avatar-uploader"
                  action="/api/files/upload?type=avatar"
                  :show-file-list="false"
                  :on-success="handleAvatarSuccess"
                  :before-upload="beforeAvatarUpload"
                >
                  <el-button type="primary" plain size="small">更换头像</el-button>
                </el-upload>
              </div>
            </el-form-item>

            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="姓名">
                  <el-input v-model="profileForm.name" placeholder="请输入姓名" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="用户名">
                  <el-input v-model="profileForm.username" disabled />
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="个人简介">
              <el-input
                v-model="profileForm.bio"
                type="textarea"
                :rows="3"
                placeholder="介绍一下你自己..."
                maxlength="200"
                show-word-limit
              />
            </el-form-item>

            <el-form-item v-if="userInfo.role === 'teacher'" label="专业领域">
              <el-input v-model="profileForm.field" placeholder="请输入你的专业领域" />
            </el-form-item>

            <el-form-item v-if="userInfo.role === 'teacher'" label="联系邮箱">
              <el-input v-model="profileForm.email" placeholder="请输入联系邮箱" />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="saveProfile" :loading="saving">保存修改</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 账户安全 -->
        <el-card v-show="activeMenu === 'security'" class="content-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3>账户安全</h3>
              <span class="card-subtitle">Account Security</span>
            </div>
          </template>

          <div class="security-section">
            <div class="security-item">
              <div class="security-info">
                <div class="security-icon">
                  <el-icon><Lock /></el-icon>
                </div>
                <div class="security-text">
                  <h4>登录密码</h4>
                  <p>定期更换密码可以提高账户安全性</p>
                </div>
              </div>
              <el-button type="primary" plain @click="showPasswordDialog = true">修改密码</el-button>
            </div>

            <el-divider />

            <div class="security-item">
              <div class="security-info">
                <div class="security-icon">
                  <el-icon><Key /></el-icon>
                </div>
                <div class="security-text">
                  <h4>登录设备管理</h4>
                  <p>查看和管理你的登录设备</p>
                </div>
              </div>
              <el-button type="primary" plain @click="activeMenu = 'devices'">查看设备</el-button>
            </div>
          </div>
        </el-card>

        <!-- 我的荣誉 -->
        <el-card v-show="activeMenu === 'medals'" class="content-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3>我的荣誉</h3>
              <span class="card-subtitle">My Medals</span>
            </div>
          </template>

          <div v-if="medals.length === 0" class="empty-state">
            <el-empty description="暂未获得任何荣誉" />
          </div>
          <el-row v-else :gutter="20">
            <el-col v-for="medal in medals" :key="medal.id" :span="6">
              <div class="medal-card" :class="{ locked: !medal.earned }">
                <div class="medal-icon">
                  <el-icon :size="40"><Trophy /></el-icon>
                </div>
                <h4 class="medal-name">{{ medal.name }}</h4>
                <p class="medal-desc">{{ medal.description }}</p>
                <el-tag v-if="medal.earned" type="success" size="small">已获得</el-tag>
                <el-tag v-else type="info" size="small">未解锁</el-tag>
              </div>
            </el-col>
          </el-row>
        </el-card>

        <!-- 登录设备 -->
        <el-card v-show="activeMenu === 'devices'" class="content-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <h3>登录设备</h3>
              <span class="card-subtitle">Login Devices</span>
            </div>
          </template>

          <div v-if="loginDevices.length === 0" class="empty-state">
            <el-empty description="暂无登录设备记录" />
          </div>
          <el-table v-else :data="loginDevices" style="width: 100%">
            <el-table-column prop="deviceName" label="设备名称" />
            <el-table-column prop="location" label="登录位置" />
            <el-table-column prop="lastLogin" label="最后登录时间">
              <template v-slot:default="scope">
                {{ formatDate(scope.row.lastLogin) }}
              </template>
            </el-table-column>
            <el-table-column label="状态">
              <template v-slot:default="scope">
                <el-tag v-if="scope.row.isCurrent" type="success">当前设备</el-tag>
                <el-tag v-else type="info">其他设备</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>
    </div>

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

  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  User, Lock, Key, Monitor, Reading, SuccessFilled, Trophy,
  DataBoard, Medal
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import { getUser } from '@/utils/request'

interface UserProfile {
  id?: number
  username?: string
  name?: string
  avatar?: string
  role?: 'student' | 'teacher' | 'admin'
  email?: string
  bio?: string
  field?: string
  level?: number
}

interface Medal {
  id: number
  name: string
  icon?: string
  description: string
  unlocked: boolean
  unlockedAt?: string
}

interface LoginDevice {
  id: number
  deviceName: string
  location: string
  lastLogin: string
  isCurrent: boolean
}

interface StudentProgress {
  totalCourses: number
  completedCourses: number
  overallProgress?: number
}

const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const activeMenu = ref('overview')
const saving = ref(false)
const showPasswordDialog = ref(false)
const showReLoginDialog = ref(false)

const router = useRouter()

const userInfo = ref<UserProfile>(getUser() || {})
const cachedUser = getUser()
const profileForm = reactive({
  name: cachedUser?.name || '',
  username: cachedUser?.username || '',
  avatar: cachedUser?.avatar || '',
  bio: cachedUser?.bio || '',
  email: cachedUser?.email || '',
  field: cachedUser?.field || ''
})

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const medals = ref<Medal[]>([])
const loginDevices = ref<LoginDevice[]>([])
const progress = ref<StudentProgress>({
  totalCourses: 0,
  completedCourses: 0
})

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

const getRoleType = (role?: string) => {
  switch (role) {
    case 'admin': return 'danger'
    case 'teacher': return 'warning'
    case 'student': return 'primary'
    default: return 'info'
  }
}

const getRoleText = (role?: string) => {
  switch (role) {
    case 'admin': return '管理员'
    case 'teacher': return '教师'
    case 'student': return '学生'
    default: return '未知'
  }
}

const fetchUserInfo = async () => {
  try {
    const res = await UserAPI.getUserProfile()
    userInfo.value = res as UserProfile
    Object.assign(profileForm, {
      name: userInfo.value.name || '',
      username: userInfo.value.username || '',
      avatar: userInfo.value.avatar || '',
      bio: userInfo.value.bio || '',
      email: userInfo.value.email || '',
      field: userInfo.value.field || ''
    })
  } catch (error) {
    console.warn('获取用户信息失败，使用缓存数据')
  }
}

const fetchMedals = async () => {
  try {
    const res = await UserAPI.getMedals()
    medals.value = (res as Medal[]) || []
  } catch (error) {
    console.error('获取勋章失败:', error)
  }
}

const fetchLoginDevices = async () => {
  try {
    const res = await UserAPI.getLoginDevices()
    loginDevices.value = (res as LoginDevice[]) || []
  } catch (error) {
    console.error('获取登录设备失败:', error)
  }
}

const fetchProgress = async () => {
  try {
    const res = await UserAPI.getStudentProgress()
    progress.value = (res as StudentProgress) || { totalCourses: 0, completedCourses: 0 }
  } catch (error) {
    console.error('获取学习进度失败:', error)
  }
}

const saveProfile = async () => {
  if (!profileForm.name) {
    ElMessage.warning('请输入姓名')
    return
  }

  saving.value = true
  try {
    await UserAPI.updateUserProfile({
      name: profileForm.name,
      avatar: profileForm.avatar,
      bio: profileForm.bio,
      email: profileForm.email,
      field: profileForm.field
    })
    ElMessage.success('保存成功')
    fetchUserInfo()
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const resetForm = () => {
  Object.assign(profileForm, {
    name: userInfo.value.name || '',
    avatar: userInfo.value.avatar || '',
    bio: userInfo.value.bio || '',
    email: userInfo.value.email || '',
    field: userInfo.value.field || ''
  })
}

const handleAvatarSuccess = (res: any) => {
  // FileController 返回 fileUrl，不是 url
  if (res.code === 200 && (res.data?.fileUrl || res.data?.url)) {
    profileForm.avatar = res.data?.fileUrl || res.data?.url
    ElMessage.success('头像上传成功')
  } else {
    ElMessage.error('头像上传失败')
  }
}

const beforeAvatarUpload = (file: any) => {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('头像大小不能超过 2MB!')
    return false
  }
  return true
}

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
  // 跳转到登录页面（根路径）
  router.push('/')
}

const handleMenuSelect = (index: string) => {
  activeMenu.value = index
  if (index === 'medals') fetchMedals()
  if (index === 'devices') fetchLoginDevices()
}

onMounted(() => {
  fetchUserInfo()
  fetchProgress()
  fetchMedals()
  fetchLoginDevices()
})
</script>

<style scoped>
.user-profile {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
}

.page-header {
  margin-bottom: 24px;
}

.page-title {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.page-subtitle {
  font-size: 14px;
  color: #909399;
  margin-left: 12px;
}

.profile-container {
  display: flex;
  gap: 24px;
}

.profile-sidebar {
  width: 280px;
  flex-shrink: 0;
}

.user-card {
  text-align: center;
  margin-bottom: 20px;
}

.user-header {
  position: relative;
  display: inline-block;
  margin-bottom: 16px;
}

.user-avatar {
  border: 4px solid #fff;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.user-level {
  position: absolute;
  bottom: -8px;
  left: 50%;
  transform: translateX(-50%);
}

.user-info {
  margin-bottom: 16px;
}

.user-name {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.user-username {
  margin: 4px 0;
  font-size: 13px;
  color: #909399;
}

.user-bio {
  margin: 8px 0 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

.user-stats {
  display: flex;
  justify-content: space-around;
}

.stat-item {
  text-align: center;
}

.stat-value {
  display: block;
  font-size: 20px;
  font-weight: 600;
  color: #409eff;
}

.stat-label {
  font-size: 12px;
  color: #909399;
}

.menu-card {
  border-radius: 8px;
}

.menu-card :deep(.el-menu) {
  border-right: none;
}

.profile-main {
  flex: 1;
}

.content-card {
  border-radius: 8px;
}

.card-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.card-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.card-subtitle {
  font-size: 12px;
  color: #909399;
}

.profile-form {
  max-width: 600px;
}

.avatar-upload {
  display: flex;
  align-items: center;
  gap: 16px;
}

.overview-stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

.stat-icon.primary {
  background: #ecf5ff;
  color: #409eff;
}

.stat-icon.success {
  background: #f0f9eb;
  color: #67c23a;
}

.stat-icon.warning {
  background: #fdf6ec;
  color: #e6a23c;
}

.stat-info {
  display: flex;
  flex-direction: column;
}

.stat-number {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.stat-desc {
  font-size: 13px;
  color: #909399;
}

.account-info-section h4 {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.security-section {
  max-width: 600px;
}

.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0;
}

.security-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.security-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: #409eff;
}

.security-text h4 {
  margin: 0;
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.security-text p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #909399;
}

.medal-card {
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
  text-align: center;
  transition: all 0.3s ease;
}

.medal-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.medal-card.locked {
  opacity: 0.6;
}

.medal-icon {
  color: #e6a23c;
  margin-bottom: 12px;
}

.medal-name {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.medal-desc {
  margin: 0 0 12px;
  font-size: 12px;
  color: #909399;
}

.empty-state {
  padding: 40px;
}

@media (max-width: 768px) {
  .profile-container {
    flex-direction: column;
  }

  .profile-sidebar {
    width: 100%;
  }
}
</style>
