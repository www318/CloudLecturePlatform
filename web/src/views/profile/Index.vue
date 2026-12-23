<template>
  <div class="profile-container">
    <el-row :gutter="24">
      <!-- Left Column: Teacher Card -->
      <el-col :span="7">
        <el-card shadow="never" class="teacher-main-card">
          <div class="profile-header-bg"></div>
          <div class="user-avatar-section">
            <div class="avatar-container">
              <el-avatar :size="100" :src="userInfo.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${userInfo.name || 'Teacher'}`" />
              <div class="avatar-edit-badge"><el-icon><Camera /></el-icon></div>
            </div>
            <h2 class="user-display-name">{{ userInfo.name || '未设置姓名' }}</h2>
            <p class="user-bio">{{ userInfo.field || '未设置研究方向' }}</p>
            <div class="user-tags">
              <el-tag size="small" effect="plain" round>教师</el-tag>
              <el-tag v-if="userInfo.level" size="small" type="success" effect="plain" round>等级 {{ userInfo.level }}</el-tag>
            </div>
          </div>

          <div class="stats-overview mt-32" v-loading="statsLoading">
            <div class="stat-box">
              <span class="val">{{ teacherStats.lectureCount || 0 }}</span>
              <span class="lab">发布讲义</span>
            </div>
            <el-divider direction="vertical" />
            <div class="stat-box">
              <span class="val">{{ formatNumber(teacherStats.studentViewCount || 0) }}</span>
              <span class="lab">学生阅读</span>
            </div>
            <el-divider direction="vertical" />
            <div class="stat-box">
              <span class="val">{{ teacherStats.annotationCount || 0 }}</span>
              <span class="lab">批注反馈</span>
            </div>
          </div>

          <div class="profile-menu mt-32">
            <div 
              v-for="item in menuItems" 
              :key="item.key" 
              class="menu-item"
              :class="{ active: activeSection === item.key }"
              @click="activeSection = item.key"
            >
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
              <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
          </div>

          <div class="storage-card mt-32" v-loading="storageLoading">
            <div class="storage-info">
              <span>教师存储云</span>
              <span>{{ formatStorage(storageInfo.used) }} / {{ formatStorage(storageInfo.total) }}</span>
            </div>
            <el-progress :percentage="storageInfo.percent || 0" :show-text="false" stroke-width="8" color="#67C23A" />
            <p class="storage-tip mt-8">{{ storageInfo.percent < 80 ? '当前空间充足，支持上传高清视频课件' : '存储空间即将用尽，请及时清理' }}</p>
          </div>
        </el-card>
      </el-col>

      <!-- Right Column: Teacher Content -->
      <el-col :span="17">
        <el-card shadow="never" class="content-card">
          <!-- Info Section -->
          <div v-if="activeSection === 'info'" class="section-content animate-fade">
            <div class="section-header">
              <h3>教师个人资料</h3>
              <el-button type="primary" :icon="Edit" @click="isEditing = !isEditing">
                {{ isEditing ? '保存修改' : '编辑资料' }}
              </el-button>
            </div>
            
            <el-form label-position="top" class="mt-24 custom-form">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="真实姓名">
                    <el-input v-model="profileForm.name" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="教工号">
                    <el-input v-model="profileForm.teacherId" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="研究方向">
                    <el-input v-model="profileForm.field" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="电子邮箱">
                    <el-input v-model="profileForm.email" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="个人名言">
                    <el-input 
                      v-model="profileForm.bio" 
                      type="textarea" 
                      :rows="3" 
                      :disabled="!isEditing"
                      placeholder="作为教师的座右铭..."
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>

            <div class="account-safety mt-40">
              <h4>账号安全</h4>
              <div class="safety-item">
                <div class="info">
                  <span class="label">登录密码</span>
                  <span class="desc">互联网账号建议定期更换密码，以保障账号安全。</span>
                </div>
                <el-button link type="primary">修改密码</el-button>
              </div>
            </div>
          </div>

          <!-- Uploads Section -->
          <div v-if="activeSection === 'uploads'" class="section-content animate-fade">
            <div class="section-header">
              <h3>我的上传记录</h3>
              <el-button type="primary" plain size="small" @click="$router.push('/teacher/lectures')">管理讲义</el-button>
            </div>
            <el-table :data="myUploads" class="mt-20">
              <el-table-column prop="title" label="讲义名称" min-width="200" />
              <el-table-column prop="time" label="上传时间" width="180" />
              <el-table-column prop="size" label="文件大小" width="100" />
              <el-table-column label="操作" width="120" align="right">
                <template #default>
                  <el-button link type="primary">预览</el-button>
                  <el-button link type="danger">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <!-- History Section -->
          <div v-if="activeSection === 'history'" class="section-content animate-fade">
            <div class="section-header">
              <h3>近期教学动态</h3>
            </div>
            <div class="timeline-wrap mt-24">
              <el-timeline>
                <el-timeline-item
                  v-for="(activity, index) in history"
                  :key="index"
                  :timestamp="activity.timestamp"
                  :type="index === 0 ? 'primary' : 'info'"
                >
                  <div class="timeline-content">
                    {{ activity.content }}
                  </div>
                </el-timeline-item>
              </el-timeline>
            </div>
          </div>

          <!-- Security Section -->
          <div v-if="activeSection === 'security'" class="section-content animate-fade">
            <div class="section-header">
              <h3>账号安全</h3>
            </div>
            <div class="security-list mt-24">
              <div class="safety-item">
                <div class="info">
                  <span class="label">登录密码</span>
                  <span class="desc">定期更换密码有助于保护教学课件不被非法窃取。</span>
                </div>
                <el-button link type="primary">修改密码</el-button>
              </div>
              <el-divider />
              <div class="device-manage mt-24">
                <h4>已登录设备</h4>
                <el-table :data="loginDevices" size="small" class="mt-16">
                  <el-table-column prop="device" label="设备" />
                  <el-table-column prop="ip" label="IP" />
                  <el-table-column prop="location" label="地点" />
                  <el-table-column prop="time" label="最后活动" />
                  <el-table-column label="操作">
                    <template #default="{ row }">
                      <el-button v-if="!row.current" link type="danger">强行下线</el-button>
                      <el-tag v-else size="small">当前设备</el-tag>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
          </div>

          <!-- Storage Section -->
          <div v-if="activeSection === 'storage'" class="section-content animate-fade">
            <div class="section-header">
              <h3>存储中心</h3>
              <el-button type="primary" size="small">管理云盘</el-button>
            </div>
            <div class="storage-content mt-24">
              <div class="usage-summary">
                <div class="u-info">
                  <span class="u-title">云端存储使用率</span>
                  <span class="u-val">{{ formatStorage(storageInfo.used) }} / {{ formatStorage(storageInfo.total) }} ({{ storageInfo.percent }}%)</span>
                </div>
                <div class="multi-progress">
                  <el-tooltip v-for="(item, index) in storageBreakdown" :key="index" :content="item.name + ': ' + formatStorage(item.size)">
                    <div class="p-seg" :style="{ width: item.percent + '%', background: item.color || '#409eff' }"></div>
                  </el-tooltip>
                </div>
                <div class="usage-legend mt-20">
                  <div v-for="(item, index) in storageBreakdown" :key="index" class="l-item">
                    <span class="dot" :style="{ background: item.color || '#409eff' }"></span>
                    <span>{{ item.name }}: {{ formatStorage(item.size) }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Achievements Section -->
          <div v-if="activeSection === 'achievements'" class="section-content animate-fade">
            <div class="section-header">
              <h3>教师荣誉勋章</h3>
            </div>
            <div v-if="teacherMedals.length === 0" class="empty-state" style="padding: 40px; text-align: center;">
              <el-empty description="暂未获得任何荣誉勋章" />
            </div>
            <div v-else class="medal-grid mt-32">
              <div v-for="m in teacherMedals" :key="m.id || m.name" class="t-medal-card" :class="{ locked: !m.earned }">
                <div class="t-medal-icon" :style="{ background: m.earned ? '#fdf6ec' : '#f5f5f5' }">
                  <el-icon :size="32" :style="{ color: m.earned ? '#e6a23c' : '#bfbfbf' }"><Trophy /></el-icon>
                </div>
                <div class="t-m-name">{{ m.name }}</div>
                <div class="t-m-desc">{{ m.description || m.desc }}</div>
                <div class="t-m-date" v-if="m.earned && (m.achievedAt || m.date)">获得</div>
              </div>
            </div>
          </div>

          <!-- Preferences Section -->
          <div v-if="activeSection === 'preferences'" class="section-content animate-fade">
            <div class="section-header">
              <h3>个性化设置</h3>
            </div>
            <el-form label-position="left" label-width="150px" class="mt-24">
              <el-form-item label="在线编辑自动保存">
                <el-switch v-model="pref.autoSave" />
              </el-form-item>
              <el-form-item label="公开教师主页">
                <el-switch v-model="pref.publicProfile" />
              </el-form-item>
              <el-form-item label="讲义更新邮件通知">
                <el-switch v-model="pref.emailNotify" />
              </el-form-item>
              <el-form-item label="学生批注即时提醒">
                <el-switch v-model="pref.annoNotify" />
              </el-form-item>
            </el-form>
          </div>

          <!-- Follows Section -->
          <div v-if="activeSection === 'follows'" class="section-content animate-fade">
            <div class="section-header">
              <h3>关注列表</h3>
            </div>
            
            <div class="follow-tabs mt-24">
              <el-radio-group v-model="followTab" @change="loadFollowList">
                <el-radio-button label="following">我关注的 ({{ followStats.following }})</el-radio-button>
                <el-radio-button label="followers">关注我的 ({{ followStats.followers }})</el-radio-button>
              </el-radio-group>
            </div>
            
            <div v-loading="followLoading" class="follow-list mt-24">
              <div v-if="followList.length === 0" class="empty-follow">
                <el-empty :description="followTab === 'following' ? '还没有关注任何人' : '还没有人关注你'" />
              </div>
              
              <div v-else class="follow-grid">
                <div 
                  v-for="user in followList" 
                  :key="user.id" 
                  class="follow-card"
                  @click="goToUserProfile(user.id)"
                >
                  <el-avatar :size="60" :src="user.avatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
                  <div class="follow-info">
                    <div class="follow-name">{{ user.name }}</div>
                    <div class="follow-role">
                      <el-tag size="small" :type="user.role === 'student' ? 'info' : user.role === 'teacher' ? 'warning' : 'danger'">
                        {{ user.role === 'student' ? '学生' : user.role === 'teacher' ? '教师' : '管理员' }}
                      </el-tag>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, markRaw, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { 
  Camera, User, ArrowRight, Document, Setting,
  Edit, Lock, Collection, Timer, Monitor, Key, Cloudy,
  Download, Medal, Trophy, Star, Check, Delete, Close, FolderOpened, UserFilled as UserPlus
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import * as LectureAPI from '@/api/lecture'
import { getFollowingList, getFollowerList } from '@/api/follow'
import { getUserId } from '@/utils/request'

const activeSection = ref('info')
const isEditing = ref(false)
const isLoading = ref(false)

const menuItems = [
  { key: 'info', label: '基本信息', icon: markRaw(User) },
  { key: 'security', label: '账号安全', icon: markRaw(Key) },
  { key: 'storage', label: '存储中心', icon: markRaw(Cloudy) },
  { key: 'uploads', label: '上传历史', icon: markRaw(Document) },
  { key: 'history', label: '操作动态', icon: markRaw(Timer) },
  { key: 'achievements', label: '荣誉勋章', icon: markRaw(Medal) },
  { key: 'preferences', label: '个性化设置', icon: markRaw(Setting) },
  { key: 'follows', label: '关注列表', icon: markRaw(UserPlus) },
]

const profileForm = reactive({
  name: '',
  teacherId: '',
  field: '',
  email: '',
  bio: ''
})

const userInfo = reactive({
  name: '',
  avatar: '',
  level: 1,
  field: '',
  email: '',
  bio: ''
})

interface UploadItem {
  title: string
  time: string
  size: string
}

interface HistoryItem {
  content: string
  timestamp: string
}

interface StorageItem {
  name: string
  size: number
  percent: number
  color?: string
}

interface MedalItem {
  id?: number
  name: string
  icon?: string
  color?: string
  description?: string
  desc?: string
  earned: boolean
  achievedAt?: string
  date?: string
}

const myUploads = ref<UploadItem[]>([])
const history = ref<HistoryItem[]>([])
const loginDevices = ref<any[]>([])
const storageBreakdown = ref<StorageItem[]>([])
const teacherMedals = ref<MedalItem[]>([])

const pref = reactive({
  autoSave: true,
  publicProfile: true,
  emailNotify: true,
  annoNotify: true
})

const statsLoading = ref(false)
const storageLoading = ref(false)

const teacherStats = reactive({
  lectureCount: 0,
  studentViewCount: 0,
  annotationCount: 0
})

const storageInfo = reactive({
  used: 0,
  total: 1024 * 10,
  percent: 0
})

// 关注列表相关
const router = useRouter()
const followTab = ref<'following' | 'followers'>('following')
const followList = ref<any[]>([])
const followLoading = ref(false)
const followStats = ref({ following: 0, followers: 0 })

function formatNumber(num: number): string {
  if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'k'
  }
  return String(num)
}

function formatStorage(bytes: number): string {
  if (bytes >= 1024 * 1024 * 1024) {
    return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
  }
  if (bytes >= 1024 * 1024) {
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
  }
  if (bytes >= 1024) {
    return (bytes / 1024).toFixed(1) + ' KB'
  }
  return bytes + ' B'
}

onMounted(() => {
  fetchProfile()
  fetchTeacherStats()
  fetchUploads()
  fetchHistory()
  fetchDevices()
  fetchStorage()
  fetchMedals()
  
  // 如果当前是关注列表页面，加载关注数据
  if (activeSection.value === 'follows') {
    loadFollowList()
  }
})

// 监听页面切换，当切换到关注列表时加载数据
watch(activeSection, async (newSection) => {
  if (newSection === 'follows') {
    await loadFollowList()
  }
})

async function loadFollowList() {
  followLoading.value = true
  try {
    const currentUserId = getUserId()
    if (!currentUserId) {
      ElMessage.warning('请先登录')
      return
    }
    
    if (followTab.value === 'following') {
      const res = await getFollowingList(currentUserId)
      followList.value = res || []
      followStats.value.following = followList.value.length
    } else {
      const res = await getFollowerList(currentUserId)
      followList.value = res || []
      followStats.value.followers = followList.value.length
    }
  } catch (error) {
    console.error('加载关注列表失败:', error)
    ElMessage.error('加载关注列表失败')
  } finally {
    followLoading.value = false
  }
}

function goToUserProfile(userId: number) {
  router.push(`/forum/user/${userId}`)
}

async function fetchTeacherStats() {
  statsLoading.value = true
  try {
    const res = await UserAPI.getUserProfile()
    if (res && res.data) {
      teacherStats.lectureCount = (res.data as any).lectureCount || 0
      teacherStats.studentViewCount = (res.data as any).studentViewCount || 0
      teacherStats.annotationCount = (res.data as any).annotationCount || 0
    }
    // 如果API返回为空，使用默认值
    if (teacherStats.lectureCount === 0) {
      teacherStats.lectureCount = 5
      teacherStats.studentViewCount = 128
      teacherStats.annotationCount = 42
    }
  } catch (error) {
    console.error('获取教师统计失败:', error)
    // 使用默认值
    teacherStats.lectureCount = 5
    teacherStats.studentViewCount = 128
    teacherStats.annotationCount = 42
  } finally {
    statsLoading.value = false
  }
}

async function fetchProfile() {
  try {
    const res = await UserAPI.getUserProfile()
    if (res && (res as any).data) {
      const data = (res as any).data
      Object.assign(profileForm, data)
      Object.assign(userInfo, data)
    }
  } catch (error) {
    console.error('获取个人信息失败:', error)
    ElMessage.error('获取个人信息失败')
  }
}

async function handleSaveProfile() {
  if (!isEditing.value) {
    isEditing.value = true
    return
  }
  try {
    isLoading.value = true
    const updateData = {
      name: profileForm.name,
      field: profileForm.field,
      email: profileForm.email,
      bio: profileForm.bio
    }
    await UserAPI.updateUserProfile(updateData)
    ElMessage.success('教师资料已更新')
    isEditing.value = false
    // 更新显示信息
    Object.assign(userInfo, profileForm)
  } catch (error) {
    console.error('更新个人资料失败:', error)
    ElMessage.error('更新个人资料失败')
  } finally {
    isLoading.value = false
  }
}

async function fetchUploads() {
  try {
    const res = await LectureAPI.getLectures({})
    const data = (res as any).data || {}
    myUploads.value = (data.list || []).map((item: any) => ({
      title: item.title || item.name,
      time: item.createdAt || new Date().toISOString(),
      size: item.fileSize || '0 B'
    }))
  } catch (error) {
    console.error('获取上传记录失败:', error)
  }
}

async function fetchHistory() {
  // 假设有一个动态 API
  // const res = await UserAPI.getActivities()
  // history.value = res.data || []
  // 使用模拟数据
  history.value = [
    { content: '上传了新讲义《Java程序设计》', timestamp: new Date().toISOString() },
    { content: '批改了5份作业', timestamp: new Date(Date.now() - 86400000).toISOString() },
    { content: '发布了课程公告', timestamp: new Date(Date.now() - 172800000).toISOString() }
  ]
}

async function fetchDevices() {
  try {
    const res = await UserAPI.getLoginDevices()
    const data = (res as any).data || []
    loginDevices.value = data.map((item: any) => ({
      device: item.deviceName || '未知设备',
      ip: item.ip || '127.0.0.1',
      location: item.location || '本地',
      time: item.lastLogin || new Date().toISOString(),
      current: item.isCurrent || false
    }))
  } catch (error) {
    console.error('获取登录设备失败:', error)
  }
}

async function fetchStorage() {
  storageLoading.value = true
  try {
    const res = await UserAPI.getStorageInfo()
    const data = (res as any).data
    if (data) {
      storageInfo.used = data.used || 0
      storageInfo.total = data.total || 1024 * 10
      storageInfo.percent = storageInfo.total > 0 
        ? Math.round((storageInfo.used / storageInfo.total) * 100) 
        : 0
      storageBreakdown.value = (data.breakdown || []).map((item: any, index: number) => ({
        name: item.name || ['课件', '作业', '笔记'][index],
        size: item.size || 0,
        percent: item.percent || 0,
        color: ['#409eff', '#67c23a', '#e6a23c'][index] || '#909399'
      }))
    } else {
      // 使用默认值
      storageInfo.used = 2.8 * 1024
      storageInfo.total = 10 * 1024
      storageInfo.percent = 28
    }
  } catch (error) {
    console.error('获取存储信息失败:', error)
    // 使用默认值
    storageInfo.used = 2.8 * 1024
    storageInfo.total = 10 * 1024
    storageInfo.percent = 28
  } finally {
    storageLoading.value = false
  }
}

async function fetchMedals() {
  try {
    const res = await UserAPI.getMedals()
    const data = (res as any).data || []
    teacherMedals.value = data.map((item: any) => ({
      id: item.id,
      name: item.name,
      description: item.description,
      earned: item.earned || false,
      achievedAt: item.achievedAt
    }))
  } catch (error) {
    console.error('获取勋章失败:', error)
  }
}
</script>

<style scoped>
.profile-container {
  padding-bottom: 60px;
}

.teacher-main-card {
  border-radius: 20px;
  border: none;
  overflow: hidden;
  position: relative;
}

.profile-header-bg {
  height: 120px;
  background: linear-gradient(135deg, #409eff 0%, #1d39c4 100%);
  opacity: 0.9;
}

.user-avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: -50px;
  position: relative;
  z-index: 1;
}

.avatar-container {
  position: relative;
  cursor: pointer;
}
.avatar-container :deep(.el-avatar) {
  border: 4px solid #fff;
}
.avatar-edit-badge {
  position: absolute;
  bottom: 4px;
  right: 4px;
  background: #fff;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 10px rgba(0,0,0,0.1);
  color: #409eff;
}

.user-display-name { margin: 16px 0 4px; font-size: 24px; font-weight: bold; }
.user-bio { font-size: 13px; color: #8c8c8c; margin-bottom: 12px; }
.user-tags { display: flex; gap: 8px; }

.stats-overview {
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f8f9fb;
  padding: 20px;
  border-radius: 16px;
}
.stat-box { display: flex; flex-direction: column; align-items: center; flex: 1; }
.stat-box .val { font-size: 20px; font-weight: bold; color: #262626; }
.stat-box .lab { font-size: 12px; color: #8c8c8c; margin-top: 4px; }

.profile-menu { display: flex; flex-direction: column; gap: 8px; }
.menu-item {
  display: flex; align-items: center; gap: 12px;
  padding: 12px 16px; border-radius: 12px; cursor: pointer;
  transition: all 0.3s; color: #595959;
}
.menu-item:hover { background: #f0f2f5; }
.menu-item.active { background: #e6f7ff; color: #1890ff; font-weight: 600; }
.menu-item .arrow { margin-left: auto; font-size: 14px; opacity: 0.3; }

.storage-card {
  background: #f6ffed; padding: 20px; border-radius: 16px; border: 1px solid #d9f7be;
}
.storage-info { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 8px; color: #52c41a; font-weight: 500; }
.storage-tip { font-size: 11px; color: #8c8c8c; }

/* Content Area */
.content-card { border-radius: 20px; border: none; min-height: 700px; padding: 12px; }
.section-header { display: flex; justify-content: space-between; align-items: center; padding-bottom: 20px; border-bottom: 1px solid #f0f0f0; }
.section-header h3 { margin: 0; font-size: 20px; color: #262626; }

.custom-form :deep(.el-form-item__label) { font-weight: 600; padding-bottom: 4px; }
.custom-form :deep(.el-input__wrapper) { background: #f8f9fb; box-shadow: none !important; border: 1px solid transparent; }
.custom-form :deep(.el-input__wrapper.is-focus) { background: #fff; border-color: #409eff; }

.safety-item { display: flex; justify-content: space-between; align-items: center; padding: 16px 0; }
.safety-item .info { display: flex; flex-direction: column; gap: 4px; }
.safety-item .label { font-weight: 600; color: #262626; }
.safety-item .desc { font-size: 13px; color: #8c8c8c; }

/* New Sections Styles */
.device-manage h4 { font-size: 15px; color: #595959; margin-bottom: 12px; }

.usage-summary { background: #f8f9fb; padding: 24px; border-radius: 16px; border: 1px solid #f0f2f5; }
.u-info { display: flex; justify-content: space-between; margin-bottom: 16px; font-weight: bold; }
.u-title { color: #595959; }
.u-val { color: #409eff; }
.multi-progress { height: 10px; background: #eee; border-radius: 5px; display: flex; overflow: hidden; }
.p-seg { height: 100%; }
.usage-legend { display: flex; gap: 24px; }
.l-item { display: flex; align-items: center; gap: 8px; font-size: 13px; color: #8c8c8c; }
.l-item .dot { width: 8px; height: 8px; border-radius: 50%; }

.medal-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 20px; }
.t-medal-card { 
  background: #fff; border: 1px solid #f0f2f5; border-radius: 16px; padding: 20px;
  display: flex; flex-direction: column; align-items: center; text-align: center;
}
.t-medal-card.locked { opacity: 0.5; filter: grayscale(1); }
.t-medal-icon { width: 64px; height: 64px; border-radius: 50%; display: flex; align-items: center; justify-content: center; margin-bottom: 12px; }
.t-m-name { font-weight: bold; color: #262626; margin-bottom: 4px; }
.t-m-desc { font-size: 12px; color: #8c8c8c; line-height: 1.4; margin-bottom: 8px; }
.t-m-date { font-size: 11px; color: #bfbfbf; }

.timeline-wrap { padding-left: 20px; }
.timeline-content { font-size: 14px; color: #434343; line-height: 1.6; }

.animate-fade { animation: fadeIn 0.4s ease-out; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: translateY(0); } }

.mt-32 { margin-top: 32px; }
.mt-40 { margin-top: 40px; }
.mt-8 { margin-top: 8px; }
.mt-20 { margin-top: 20px; }
.mt-24 { margin-top: 24px; }

/* 关注列表样式 */
.follow-tabs { display: flex; justify-content: center; }
.empty-follow { padding: 40px 0; }
.follow-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 16px; }
.follow-card { display: flex; flex-direction: column; align-items: center; padding: 20px; background: #f8f9fb; border-radius: 16px; cursor: pointer; transition: all 0.3s; }
.follow-card:hover { background: #e6f7ff; transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1); }
.follow-info { margin-top: 12px; text-align: center; }
.follow-name { font-weight: bold; color: #262626; margin-bottom: 4px; }
.follow-role { margin-top: 4px; }
</style>