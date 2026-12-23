<template>
  <div class="profile-container">
    <el-row :gutter="24">
      <el-col :span="7">
        <el-card shadow="never" class="user-main-card">
          <div class="profile-header-bg"></div>
          <div class="user-avatar-section">
            <el-avatar :size="100" src="https://api.dicebear.com/7.x/avataaars/svg?seed=Student" />
            <h2 class="user-display-name">{{ userInfo.name || '学生用户' }}</h2>
            <p class="user-bio">{{ userInfo.username }}</p>
          </div>

          <div class="stats-overview mt-32">
            <div class="stat-box">
              <span class="val">{{ progress.totalCourses || 0 }}</span>
              <span class="lab">已选课程</span>
            </div>
            <el-divider direction="vertical" />
            <div class="stat-box">
              <span class="val">{{ progress.averageGrade || 0 }}</span>
              <span class="lab">平均成绩</span>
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
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="17">
        <el-card shadow="never" class="content-card">
          <div v-if="activeSection === 'info'" class="section-content">
            <div class="section-header">
              <h3>个人资料</h3>
              <el-button type="primary" @click="saveProfile" :loading="saving">
                {{ isEditing ? '保存' : '编辑' }}
              </el-button>
            </div>

            <el-form label-position="top" class="mt-24">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="用户名">
                    <el-input v-model="profileForm.username" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="姓名">
                    <el-input v-model="profileForm.name" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="角色">
                    <el-input v-model="profileForm.role" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="等级">
                    <el-input v-model="profileForm.level" disabled />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </div>

          <div v-if="activeSection === 'stats'" class="section-content">
            <div class="section-header">
              <h3>学习统计</h3>
            </div>
            <div class="stats-grid mt-24">
              <el-row :gutter="20">
                <el-col :span="8">
                  <div class="stat-card">
                    <el-icon :size="32" color="#409eff"><Reading /></el-icon>
                    <span class="val">{{ progress.totalCourses || 0 }}</span>
                    <span class="label">已选课程</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="stat-card">
                    <el-icon :size="32" color="#67C23A"><CircleCheck /></el-icon>
                    <span class="val">{{ progress.completedCourses || 0 }}</span>
                    <span class="label">已完成</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="stat-card">
                    <el-icon :size="32" color="#E6A23C"><Star /></el-icon>
                    <span class="val">{{ progress.averageGrade || 0 }}</span>
                    <span class="label">平均成绩</span>
                  </div>
                </el-col>
              </el-row>
            </div>

            <div class="mt-32">
              <h4>我的成绩</h4>
              <el-table :data="grades" style="width: 100%" class="mt-16">
                <el-table-column prop="homeworkTitle" label="作业" />
                <el-table-column prop="courseName" label="课程" />
                <el-table-column prop="score" label="成绩">
                  <template #default="{ row }">
                    <el-tag :type="row.score >= 60 ? 'success' : 'danger'">{{ row.score }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="comment" label="评语" />
              </el-table>
            </div>
          </div>

          <div v-if="activeSection === 'medals'" class="section-content">
            <div class="section-header">
              <h3>荣誉勋章</h3>
            </div>
            <div v-if="medals.length === 0" class="empty-medals">
              <el-empty description="还没有获得勋章，加油学习吧" />
            </div>
            <el-row v-else :gutter="20" class="mt-24">
              <el-col :span="6" v-for="medal in medals" :key="medal.id">
                <div class="medal-item">
                  <div class="medal-icon-wrap">
                    <el-icon :size="48" color="#E6A23C"><Trophy /></el-icon>
                  </div>
                  <div class="medal-info">
                    <div class="medal-name">{{ medal.name }}</div>
                    <div class="medal-desc">{{ medal.description }}</div>
                    <div v-if="medal.achievedAt" class="medal-time">{{ new Date(medal.achievedAt).toLocaleDateString() }}</div>
                  </div>
                </div>
              </el-col>
            </el-row>
          </div>

          <div v-if="activeSection === 'annotate'" class="section-content">
            <div class="section-header">
              <h3>我的批注</h3>
            </div>
            <el-empty description="此功能正在快马加鞭赶来中..." />
          </div>

          <div v-if="activeSection === 'download'" class="section-content">
            <div class="section-header">
              <h3>下载中心</h3>
            </div>
            <el-empty description="暂无下载记录" />
          </div>

          <div v-if="activeSection === 'follows'" class="section-content">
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
import { useRoute, useRouter } from 'vue-router'
import { 
  User, DataAnalysis, Medal, Reading, 
  CircleCheck, Star, Trophy, EditPen, Download, UserFilled as UserPlus
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as UserAPI from '@/api/user'
import { getFollowingList, getFollowerList, type FollowStatus } from '@/api/follow'
import { getUserId } from '@/utils/request'

interface UserInfo {
  id: number;
  username: string;
  name: string;
  role: string;
  level: number;
}

interface Progress {
  totalCourses: number;
  completedCourses: number;
  averageGrade: number;
}

interface Grade {
  homeworkTitle: string;
  courseName: string;
  score: number;
  comment?: string;
}

interface MedalData {
  id: number;
  name: string;
  icon: string;
  description: string;
  achievedAt: string;
}

const route = useRoute()
const router = useRouter()
const activeSection = ref('info')
const isEditing = ref(false)
const saving = ref(false)

const userInfo = ref<Partial<UserInfo>>({})
const profileForm = reactive<UserInfo>({
  username: '',
  name: '',
  role: '',
  level: 1
})

const progress = ref<Partial<Progress>>({})
const grades = ref<Grade[]>([])
const medals = ref<MedalData[]>([])

// 关注列表相关
const followTab = ref<'following' | 'followers'>('following')
const followList = ref<FollowStatus[]>([])
const followLoading = ref(false)
const followStats = ref({ following: 0, followers: 0 })

const menuItems = [
  { key: 'info', label: '个人资料', icon: markRaw(User) },
  { key: 'stats', label: '学习统计', icon: markRaw(DataAnalysis) },
  { key: 'medals', label: '荣誉勋章', icon: markRaw(Medal) },
  { key: 'annotate', label: '我的批注', icon: markRaw(EditPen) },
  { key: 'download', label: '下载中心', icon: markRaw(Download) },
  { key: 'follows', label: '关注列表', icon: markRaw(UserPlus) },
]

// Sync activeSection with query param 'tab'
watch(() => route.query.tab, (newTab) => {
  if (newTab && menuItems.some(item => item.key === newTab)) {
    activeSection.value = newTab as string
  }
}, { immediate: true })

// Update URL when section changes
watch(activeSection, (newSection) => {
  if (route.query.tab !== newSection) {
    router.replace({ query: { ...route.query, tab: newSection } })
  }
})

onMounted(async () => {
  await Promise.all([
    fetchProfile(),
    fetchProgress(),
    fetchGrades(),
    fetchMedals()
  ])
  
  // 如果当前是关注列表页面，加载关注数据
  if (activeSection.value === 'follows') {
    await loadFollowList()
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
    } else {
      const res = await getFollowerList(currentUserId)
      followList.value = res || []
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

async function fetchMedals() {
  try {
    const res = await UserAPI.getMedals()
    medals.value = res as MedalData[] || []
  } catch (error) {
    console.error('获取勋章失败:', error)
  }
}

async function fetchProfile() {
  try {
    const res = await UserAPI.getUserProfile()
    const data = res as UserInfo
    userInfo.value = data
    profileForm.username = data.username || ''
    profileForm.name = data.name || ''
    profileForm.role = data.role || ''
    profileForm.level = data.level || 1
  } catch (error: unknown) {
    console.error('获取个人信息失败:', error)
  }
}

async function fetchProgress() {
  try {
    const res = await UserAPI.getStudentProgress()
    progress.value = res as Progress || {}
  } catch (error: unknown) {
    console.error('获取学习进度失败:', error)
  }
}

async function fetchGrades() {
  try {
    const res = await UserAPI.getMyGrades()
    grades.value = res as Grade[] || []
  } catch (error: unknown) {
    console.error('获取成绩失败:', error)
  }
}

async function saveProfile() {
  if (!isEditing.value) {
    isEditing.value = true
    return
  }

  try {
    saving.value = true
    await UserAPI.updateUserProfile({ name: profileForm.name })
    ElMessage.success('保存成功')
    isEditing.value = false
    fetchProfile()
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.profile-container { padding-bottom: 60px; }

.user-main-card { border-radius: 20px; border: none; overflow: hidden; }

.profile-header-bg { height: 100px; background: linear-gradient(135deg, #409eff 0%, #67C23A 100%); }

.user-avatar-section { display: flex; flex-direction: column; align-items: center; margin-top: -50px; }
.user-avatar-section .el-avatar { border: 4px solid #fff; }
.user-display-name { margin: 16px 0 4px; font-size: 24px; font-weight: bold; }
.user-bio { font-size: 13px; color: #8c8c8c; margin-bottom: 12px; }

.stats-overview { display: flex; justify-content: center; align-items: center; background: #f8f9fb; padding: 20px; border-radius: 16px; }
.stat-box { display: flex; flex-direction: column; align-items: center; flex: 1; }
.stat-box .val { font-size: 24px; font-weight: bold; color: #262626; }
.stat-box .lab { font-size: 12px; color: #8c8c8c; margin-top: 4px; }

.profile-menu { display: flex; flex-direction: column; gap: 8px; }
.menu-item { display: flex; align-items: center; gap: 12px; padding: 12px 16px; border-radius: 12px; cursor: pointer; transition: all 0.3s; color: #595959; }
.menu-item:hover { background: #f0f2f5; }
.menu-item.active { background: #e6f7ff; color: #1890ff; font-weight: 600; }

.content-card { border-radius: 20px; border: none; min-height: 600px; padding: 24px; }
.section-header { display: flex; justify-content: space-between; align-items: center; padding-bottom: 20px; border-bottom: 1px solid #f0f0f0; margin-bottom: 24px; }
.section-header h3 { margin: 0; font-size: 20px; color: #262626; }

.stat-card { background: #f8f9fb; padding: 24px; border-radius: 16px; text-align: center; display: flex; flex-direction: column; align-items: center; gap: 8px; }
.stat-card .val { font-size: 28px; font-weight: bold; color: #262626; }
.stat-card .label { font-size: 13px; color: #8c8c8c; }

.medal-item { display: flex; flex-direction: column; align-items: center; padding: 20px; background: #fffcf5; border: 1px solid #ffe58f; border-radius: 16px; transition: all 0.3s; }
.medal-item:hover { transform: scale(1.05); box-shadow: 0 4px 12px rgba(230, 162, 60, 0.2); }
.medal-icon-wrap { width: 80px; height: 80px; background: #fff; border-radius: 50%; display: flex; align-items: center; justify-content: center; margin-bottom: 12px; box-shadow: inset 0 2px 8px rgba(0,0,0,0.05); }
.medal-name { font-weight: bold; color: #262626; margin-bottom: 4px; }
.medal-desc { font-size: 12px; color: #8c8c8c; margin-bottom: 4px; text-align: center; }
.medal-time { font-size: 11px; color: #8c8c8c; }
.empty-medals { padding: 40px 0; }

.mt-32 { margin-top: 32px; }
.mt-16 { margin-top: 16px; }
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
