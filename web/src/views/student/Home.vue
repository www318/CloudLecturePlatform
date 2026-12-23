<template>
  <div class="student-home">
    <div class="welcome-banner">
      <div class="welcome-content">
        <div class="welcome-tag">学习中心</div>
        <h1>欢迎回来，{{ userName }}</h1>
        <p>查看您的课程进度和学习数据，继续完成学习任务</p>
        <div class="action-group">
          <div class="streak-badge">
            <el-icon><Opportunity /></el-icon>
            <span>已连续学习 12 天</span>
          </div>
        </div>
      </div>
      <div class="banner-stats">
        <div class="stat-item">
          <div class="stat-value">{{ overview.totalCourses || 0 }}</div>
          <div class="stat-label">选修课程</div>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <div class="stat-value">{{ overview.averageGrade || 0 }}</div>
          <div class="stat-label">平均成绩</div>
        </div>
      </div>
    </div>

    <el-row :gutter="24" class="mt-24 main-row">
      <el-col :span="16">
        <el-card shadow="never" class="overview-card glass-card">
          <template #header>
            <div class="card-header">
              <span class="header-title">学习数据</span>
              <div class="achievement-tags">
                <el-tag size="small" effect="dark" round color="#409eff">数据统计</el-tag>
              </div>
            </div>
          </template>
          <div class="overview-content">
            <div class="overview-data">
              <div class="data-item study-item">
                <div class="data-icon"><el-icon><Timer /></el-icon></div>
                <div class="data-info">
                  <span class="label">学习时长</span>
                  <span class="value">{{ overview.studyHours || 0 }}<small>h</small></span>
                </div>
              </div>
              <div class="data-item score-item">
                <div class="data-icon"><el-icon><Trophy /></el-icon></div>
                <div class="data-info">
                  <span class="label">最高成绩</span>
                  <span class="value">98<small>分</small></span>
                </div>
              </div>
            </div>
            <div class="recent-list-wrap">
              <div class="section-subtitle">最近完成的作业</div>
              <div class="grade-cards">
                <div v-for="row in myGrades.slice(0, 3)" :key="row.homeworkTitle" class="grade-mini-card">
                  <div class="course-icon">📚</div>
                  <div class="grade-info">
                    <div class="g-name">{{ row.homeworkTitle }}</div>
                    <div class="g-score" :class="{ 'high': row.score >= 90 }">{{ row.score }} 分</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8" v-if="todayTasks.length > 0">
        <el-card shadow="never" class="todo-card glass-card">
          <template #header>
            <div class="card-header">
              <span class="header-title">今日待办</span>
              <el-button link type="primary" @click="router.push('/student/homework')">查看全部</el-button>
            </div>
          </template>
          <div class="task-list">
            <div
              v-for="task in todayTasks"
              :key="task.id"
              class="task-item"
              @click="router.push('/student/homework')"
            >
              <div class="task-status">
                <el-checkbox v-model="task.completed" @click.stop />
              </div>
              <div class="task-content">
                <div class="task-title">{{ task.title }}</div>
                <div class="task-deadline">
                  <el-icon><Calendar /></el-icon> {{ task.deadline }} 前搞定
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <div class="courses-grid mt-24">
      <div class="grid-header mb-16">
        <h2 class="section-title">我的课程讲义</h2>
        <el-button type="primary" round @click="router.push('/student/lectures')">查看全部讲义</el-button>
      </div>
      <el-row :gutter="24" v-if="recommendedLectures.length > 0">
        <el-col :xs="24" :sm="12" :md="8" v-for="lecture in recommendedLectures" :key="lecture.id" class="mb-24">
          <div class="lecture-card-youth" @click="viewLecture(lecture)">
            <div class="lecture-icon">📖</div>
            <div class="lecture-info">
              <h4 class="lecture-title">{{ lecture.title }}</h4>
              <div class="lecture-meta">
                <el-tag size="small" :type="lecture.type === 'video' ? 'success' : 'primary'">
                  {{ lecture.type === 'video' ? '视频' : '文档' }}
                </el-tag>
                <span class="view-count">
                  <el-icon><View /></el-icon> {{ lecture.viewCount }}
                </span>
              </div>
            </div>
            <div class="lecture-action">
              <el-button type="primary" size="small" round>开始学习</el-button>
            </div>
          </div>
        </el-col>
      </el-row>
      <el-empty v-else description="还没有讲义，快去选课吧" />
    </div>

    <div class="courses-grid mt-24">
      <div class="grid-header mb-16">
        <h2 class="section-title">我的课程</h2>
        <el-button type="primary" round @click="router.push('/student/courses')">查看全部课程</el-button>
      </div>
      <el-row :gutter="24" v-if="myCourses.length > 0">
        <el-col :xs="24" :sm="12" :md="8" v-for="course in myCourses" :key="course.id" class="mb-24">
          <div class="fancy-course-card" @click="viewCourseLectures(course)">
            <div class="card-top" :style="{ background: getVibrantGradient() }">
              <div class="course-emoji">🎓</div>
              <el-tag size="small" effect="dark" class="course-tag">进行中</el-tag>
            </div>
            <div class="card-bottom">
              <h4 class="title">{{ course.courseName || course.name }}</h4>
              <div class="fancy-progress">
                <div class="p-header">
                  <span>达成率</span>
                  <span class="percent">{{ course.progress || 0 }}%</span>
                </div>
                <div class="p-bar-bg">
                  <div class="p-bar-fill" :style="{ width: (course.progress || 0) + '%' }"></div>
                </div>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
      <el-empty v-else description="空空如也，快去填充你的宝藏库吧" />
    </div>

    <el-row :gutter="24" class="mt-24">
      <el-col :span="12">
        <el-card shadow="never" class="modern-card rank-card">
          <template #header>
            <div class="card-header">
              <span class="header-title">热门讲义</span>
            </div>
          </template>
          <div class="hot-list">
            <div v-for="(course, index) in popularCourses.slice(0, 5)" :key="course.id" class="hot-item">
              <div class="hot-rank" :data-rank="index + 1">{{ index + 1 }}</div>
              <div class="hot-info">
                <div class="hot-name">{{ course.name }}</div>
                <div class="hot-meta">导师: {{ course.teacherName }}</div>
              </div>
              <div class="hot-count">
                <el-icon><User /></el-icon> {{ course.studentCount }}
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" class="modern-card anno-card">
          <template #header>
            <div class="card-header">
              <span class="header-title">系统公告</span>
            </div>
          </template>
          <div class="anno-timeline">
            <div v-for="anno in announcements.slice(0, 4)" :key="anno.id" class="anno-bubble">
              <div class="bubble-content">
                <div class="bubble-title">{{ anno.title }}</div>
                <div class="bubble-footer">
                  <el-icon><Clock /></el-icon>
                  <span>{{ formatDate(anno.publishedAt) }}</span>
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
import { onMounted, ref, reactive, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Timer, Trophy, Opportunity, Calendar,
  User, Clock, View
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import * as StudentAPI from '@/api/student'
import * as LectureAPI from '@/api/lecture'
import { useMessageStore } from '@/stores/message'
import { ElMessage } from 'element-plus'

interface Course {
  id: number;
  courseName?: string;
  name?: string;
  progress?: number;
  enrolledAt: string;
}

interface Grade {
  homeworkTitle: string;
  courseName: string;
  score: number;
}

interface PopularCourse {
  id: number;
  name: string;
  teacherName: string;
  studentCount: number;
}

interface Announcement {
  id: number;
  title: string;
  publishedAt: string;
}

interface Task {
  id: number;
  title: string;
  completed: boolean;
  deadline: string;
}

interface Lecture {
  id: number;
  title: string;
  courseId: number;
  type: string;
  viewCount: number;
  createdAt: string;
}

const router = useRouter()
const messageStore = useMessageStore()
const userName = ref('')
const myCourses = ref<Course[]>([])
const myGrades = ref<Grade[]>([])
const popularCourses = ref<PopularCourse[]>([])
const announcements = ref<Announcement[]>([])
const todayTasks = ref<Task[]>([])
const recommendedLectures = ref<Lecture[]>([])
const isLoading = ref(false)

const overview = reactive({
  totalCourses: 0,
  completedCourses: 0,
  averageGrade: 0,
  studyHours: 0
})

const gradients = [
  'linear-gradient(45deg, #ff9a9e 0%, #fad0c4 99%, #fad0c4 100%)',
  'linear-gradient(to top, #a18cd1 0%, #fbc2eb 100%)',
  'linear-gradient(to right, #84fab0 0%, #8fd3f4 100%)',
  'linear-gradient(120deg, #f6d365 0%, #fda085 100%)',
  'linear-gradient(to top, #cfd9df 0%, #e2ebf0 100%)'
]

function getVibrantGradient() {
  return gradients[Math.floor(Math.random() * gradients.length)]
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

onMounted(() => {
  fetchUserInfo()
  fetchData()
})

onUnmounted(() => {
  messageStore.stopPolling()
})

async function fetchUserInfo() {
  try {
    const res = await UserAPI.getUserProfile()
    const data = res as Record<string, unknown>
    userName.value = (data?.name as string) || '同学'
  } catch {
    userName.value = '同学'
  }
}

async function fetchData() {
  try {
    isLoading.value = true

    const [coursesRes, progressRes, popularRes, lecturesRes] = await Promise.all([
      StudentAPI.getMyCourses().catch(() => []),
      StudentAPI.getMyProgress().catch(() => ({ totalCourses: 0, completedCourses: 0 })),
      UserAPI.getPopularCourses().catch(() => []),
      LectureAPI.getLectures({ limit: 6 }).catch(() => ({ list: [] }))
    ])

    myCourses.value = ((coursesRes as Course[]) || []).slice(0, 6)

    const progressData = (progressRes as Record<string, number>) || {}
    overview.totalCourses = progressData.totalCourses || myCourses.value.length
    overview.completedCourses = progressData.completedCourses || 0

    popularCourses.value = (popularRes as PopularCourse[]) || []
    recommendedLectures.value = ((lecturesRes as { list?: Lecture[] })?.list || []).slice(0, 6)

    await Promise.all([
      fetchGrades(),
      fetchTasks(),
      fetchAnnouncements()
    ])
  } catch (error: unknown) {
    console.error('获取数据失败:', error)
    ElMessage.error('获取数据失败')
  } finally {
    isLoading.value = false
  }
}

async function fetchGrades() {
  try {
    const res = await StudentAPI.getMyGrades()
    const gradesData = (res as { grades?: Grade[] }) || {}
    myGrades.value = ((gradesData.grades as Grade[]) || []).slice(0, 5)

    if (myGrades.value.length > 0) {
      const avgScore = myGrades.value.reduce((sum, g) => sum + (g.score || 0), 0) / myGrades.value.length
      overview.averageGrade = Math.round(avgScore)
    }
  } catch (e) {
    console.error('获取成绩失败:', e)
  }
}

async function fetchTasks() {
  try {
    const res = await UserAPI.getHomeTodayTask()
    const data = (res as { homeworkCount?: number; pendingHomeworkCount?: number; completedHomeworkCount?: number }) || {}
    todayTasks.value = []

    if ((data.homeworkCount || 0) > 0) {
      todayTasks.value.push({
        id: 1,
        title: `有待完成作业 (${data.pendingHomeworkCount || 0}项)`,
        completed: false,
        deadline: '尽快'
      })
    }
  } catch (e) {
    console.error('获取任务失败:', e)
  }
}

async function fetchAnnouncements() {
  try {
    announcements.value = []
  } catch (e) {
    console.error('获取公告失败:', e)
  }
}

function viewLecture(lecture: Lecture) {
  router.push(`/student/annotate/${lecture.id}`)
}

function viewCourseLectures(course: Course) {
  const courseId = course.id
  router.push(`/student/lectures?courseId=${courseId}`)
}
</script>

<style scoped>
.student-home {
  padding-bottom: 40px;
}

/* Welcome Banner - Professional Style */
.welcome-banner {
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 16px;
  padding: 32px 40px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.2);
  position: relative;
  overflow: hidden;
}

.welcome-banner::after {
  content: '📚';
  position: absolute;
  font-size: 100px;
  opacity: 0.08;
  right: -10px;
  bottom: -20px;
}

.welcome-tag {
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  display: inline-block;
  margin-bottom: 16px;
}

.welcome-content h1 {
  font-size: 28px;
  margin: 0 0 12px 0;
  font-weight: 700;
}

.welcome-content p {
  font-size: 14px;
  opacity: 0.9;
  margin: 0;
  line-height: 1.6;
}

.streak-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  background: rgba(255, 255, 255, 0.2);
  width: fit-content;
  padding: 6px 14px;
  border-radius: 8px;
  margin-top: 16px;
  font-weight: 600;
  font-size: 13px;
}

.action-group {
  display: flex;
  align-items: center;
  gap: 12px;
}

.add-friend-btn {
  background: rgba(255,255,255,0.2) !important;
  border: 1px solid rgba(255,255,255,0.3) !important;
  color: #fff !important;
  font-weight: 600 !important;
  transition: all 0.3s;
}

.add-friend-btn:hover {
  background: rgba(255,255,255,0.3) !important;
  transform: translateY(-2px);
}

.banner-stats {
  display: flex;
  align-items: center;
  gap: 32px;
}

.stat-divider {
  width: 1px;
  height: 40px;
  background: rgba(255, 255, 255, 0.2);
}

.stat-item {
  text-align: center;
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  line-height: 1;
  margin-bottom: 6px;
}

.stat-label {
  font-size: 13px;
  opacity: 0.85;
  font-weight: 500;
}

/* Cards */
.glass-card {
  background: #ffffff !important;
  border: 1px solid #e4e7ed !important;
  border-radius: 12px !important;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04) !important;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.achievement-tags .el-tag {
  font-weight: 600;
}

/* Learning Overview */
.overview-data {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
}

.data-item {
  flex: 1;
  padding: 20px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.study-item {
  background: #ecf5ff;
  color: #409eff;
}

.score-item {
  background: #f4f4f5;
  color: #606266;
}

.data-icon {
  font-size: 20px;
}

.data-info {
  display: flex;
  flex-direction: column;
}

.data-info .label {
  font-size: 12px;
  opacity: 0.7;
  font-weight: 500;
}

.data-info .value {
  font-size: 24px;
  font-weight: 700;
}

.data-info .value small {
  font-size: 12px;
  font-weight: 500;
  margin-left: 2px;
}

.section-subtitle {
  font-size: 14px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 12px;
}

.grade-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.grade-mini-card {
  background: #f5f7fa;
  padding: 14px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 10px;
  border: 1px solid #e4e7ed;
  transition: all 0.3s;
}

.grade-mini-card:hover {
  background: #ecf5ff;
  border-color: #409eff;
}

.grade-mini-card .course-icon {
  font-size: 18px;
}

.grade-info .g-name {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.grade-info .g-score {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
}

.grade-info .g-score.high {
  color: #67c23a;
}

/* Todo List */
.empty-task {
  text-align: center;
  padding: 32px 0;
}

.celebrate-icon {
  font-size: 40px;
  margin-bottom: 8px;
}

.task-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  background: #f5f7fa;
  border-radius: 12px;
  margin-bottom: 10px;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s;
}

.task-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
  background: #ecf5ff;
}

.task-status :deep(.el-checkbox__inner) {
  width: 18px;
  height: 18px;
  border-radius: 4px;
}

.task-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
}

.task-deadline {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 4px;
}

/* Course Cards */
.grid-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.fancy-course-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s;
}

.fancy-course-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 16px rgba(0,0,0,0.1);
}

.card-top {
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.course-emoji {
  font-size: 42px;
}

.course-tag {
  position: absolute;
  top: 12px;
  right: 12px;
  border: none;
}

.card-bottom {
  padding: 20px;
}

.card-bottom .title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 12px 0;
}

.fancy-progress .p-header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 500;
  color: #909399;
  margin-bottom: 6px;
}

.fancy-progress .percent {
  color: #409eff;
  font-weight: 600;
}

.p-bar-bg {
  height: 8px;
  background: #e4e7ed;
  border-radius: 4px;
  overflow: hidden;
}

.p-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 4px;
}

/* Hot & Anno Cards */
.modern-card {
  border-radius: 12px !important;
  border: 1px solid #e4e7ed !important;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04) !important;
}

.hot-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  gap: 12px;
}

.hot-rank {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 16px;
  color: #909399;
  background: #f5f7fa;
}

.hot-rank[data-rank="1"] {
  background: #fef0f0;
  color: #f56c6c;
}

.hot-rank[data-rank="2"] {
  background: #fdf6ec;
  color: #e6a23c;
}

.hot-rank[data-rank="3"] {
  background: #f4f4f5;
  color: #909399;
}

.hot-info {
  flex: 1;
}

.hot-name {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
}

.hot-meta {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.hot-count {
  font-size: 12px;
  font-weight: 600;
  color: #409eff;
  display: flex;
  align-items: center;
  gap: 4px;
}

.anno-bubble {
  margin-bottom: 10px;
}

.bubble-content {
  background: #f5f7fa;
  padding: 14px 16px;
  border-radius: 12px;
  border: 1px solid #e4e7ed;
}

.bubble-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.bubble-footer {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #909399;
  font-weight: 500;
}

.mt-24 { margin-top: 24px; }
.mb-16 { margin-bottom: 16px; }
.mb-24 { margin-bottom: 24px; }
.ml-8 { margin-left: 8px; }

/* Lecture Cards */
.lecture-card-youth {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  cursor: pointer;
  transition: all 0.3s ease;
  border: 1px solid #e4e7ed;
}

.lecture-card-youth:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.lecture-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.lecture-info {
  flex: 1;
  min-width: 0;
}

.lecture-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 6px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.lecture-meta {
  display: flex;
  align-items: center;
  gap: 10px;
}

.view-count {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 4px;
}

.lecture-action {
  flex-shrink: 0;
}
</style>
