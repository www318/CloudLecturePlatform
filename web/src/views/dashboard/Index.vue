<template>
  <div class="dashboard-container" v-loading="loading">
    <div class="welcome-section">
      <div class="welcome-text">
        <h2>{{ userInfo.name ? `早安，${userInfo.name}老师` : '早安，教师' }}</h2>
        <p>今天是 {{ today }}，您有 {{ pendingHomeworks }} 个待批改作业。</p>
      </div>
      <div class="quick-actions">
        <el-button type="primary" :icon="Plus" @click="showCreateCourse = true">创建课程</el-button>
      </div>
    </div>

    <el-row :gutter="20" class="stat-grid">
      <el-col :span="6" v-for="item in stats" :key="item.title">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-main">
            <div class="stat-icon" :style="{ color: item.color, backgroundColor: item.bg }">
              <el-icon :size="24"><component :is="item.icon" /></el-icon>
            </div>
            <div class="stat-info">
              <div class="label">{{ item.title }}</div>
              <div class="value">{{ item.value }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <div class="dashboard-content">
      <div class="main-column">
        <el-card shadow="never" header="我教授的课程" class="chart-card">
          <div v-if="myCourses.length === 0" class="empty-state">
            <el-empty description="还没有创建课程" />
            <el-button type="primary" @click="showCreateCourse = true">创建第一个课程</el-button>
          </div>
          <el-table v-else :data="myCourses" style="width: 100%">
            <el-table-column prop="name" label="课程名称" min-width="200" />
            <el-table-column prop="students" label="学生数" width="100" />
            <el-table-column prop="homeworkCount" label="作业数" width="100" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="viewCourse(row)">查看</el-button>
                <el-button link type="primary" @click="addHomework(row)">布置作业</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="never" class="mt-20">
          <template #header>
            <div class="card-header">
              <span>待批改作业</span>
              <el-badge :value="pendingHomeworks" type="danger" />
            </div>
          </template>
          <div v-if="recentSubmissions.length === 0" class="empty-state">
            <el-empty description="暂无待批改作业" />
          </div>
          <el-table v-else :data="recentSubmissions" style="width: 100%">
            <el-table-column prop="studentName" label="学生" width="120" />
            <el-table-column prop="homeworkTitle" label="作业" min-width="150" />
            <el-table-column prop="courseName" label="课程" width="120" />
            <el-table-column prop="submittedAt" label="提交时间" width="160" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="gradeSubmission(row)">评分</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>

      <div class="side-column">
        <el-card shadow="never" header="我的学生" class="mt-20">
          <div v-if="myStudents.length === 0" class="empty-small">
            <el-empty description="暂无学生" :image-size="60" />
          </div>
          <div v-else v-for="(student, index) in myStudents.slice(0, 5)" :key="index" class="student-item">
            <el-avatar :size="32" src="https://api.dicebear.com/7.x/avataaars/svg?seed=Student" />
            <div class="student-info">
              <div class="name">{{ student.name || student.studentName }}</div>
              <div class="course">{{ student.courseName || '已选课' }}</div>
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <el-dialog v-model="showCreateCourse" title="创建课程" width="500px">
      <el-form :model="courseForm" label-width="80px">
        <el-form-item label="课程名称" required>
          <el-input v-model="courseForm.name" placeholder="请输入课程名称" />
        </el-form-item>
        <el-form-item label="课程描述">
          <el-input v-model="courseForm.description" type="textarea" rows="3" placeholder="请输入课程描述" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="courseForm.published" active-text="立即发布" inactive-text="保存草稿" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateCourse = false">取消</el-button>
        <el-button type="primary" @click="createCourse" :loading="creating">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import { Document, User, View, Plus, Reading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as TeacherAPI from '@/api/teacher'
import * as CourseAPI from '@/api/course'
import * as UserAPI from '@/api/user'

const router = useRouter()

interface DashboardStats {
  title: string;
  value: number | string;
  icon: any;
  color: string;
  bg: string;
}

const userInfo = ref<Record<string, any>>({})
const myCourses = ref<any[]>([])
const myStudents = ref<any[]>([])
const recentSubmissions = ref<any[]>([])
const showCreateCourse = ref(false)
const creating = ref(false)
const pendingHomeworks = ref(0)
const loading = ref(true)

const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })

const courseForm = reactive({
  name: '',
  description: '',
  published: true
})

const stats = computed<DashboardStats[]>(() => [
  { title: '教授课程', value: myCourses.value.length, icon: markRaw(Document), color: '#409EFF', bg: '#ecf5ff' },
  { title: '学生总数', value: myStudents.value.length, icon: markRaw(User), color: '#67C23A', bg: '#f0f9eb' },
  { title: '待批改', value: pendingHomeworks.value, icon: markRaw(Reading), color: '#E6A23C', bg: '#fdf6ec' },
  { title: '已评分', value: recentSubmissions.value.length, icon: markRaw(View), color: '#F56C6C', bg: '#fef0f0' }
])

onMounted(async () => {
  await fetchData()
})

async function fetchData() {
  try {
    loading.value = true
    const [profileRes, coursesRes, studentsRes, pendingRes, submissionsRes] = await Promise.all([
      UserAPI.getUserProfile(),
      TeacherAPI.getMyCourses(),
      TeacherAPI.getMyStudents(),
      TeacherAPI.getPendingSubmissionsCount(),
      TeacherAPI.getRecentSubmissions()
    ])

    userInfo.value = profileRes as any
    const coursesData = (coursesRes as any[]) || []
    myCourses.value = coursesData.map((c: any) => ({
      ...c,
      students: c.students || 0,
      homeworkCount: 0
    }))
    myStudents.value = (studentsRes as unknown as any[]) || []
    pendingHomeworks.value = (pendingRes as unknown as { count: number })?.count || 0
    recentSubmissions.value = ((submissionsRes as unknown as any[]) || []).slice(0, 5)
  } catch (error: any) {
    console.error('获取数据失败:', error)
  } finally {
    loading.value = false
  }
}

async function createCourse() {
  if (!courseForm.name) {
    ElMessage.warning('请输入课程名称')
    return
  }

  try {
    creating.value = true
    await CourseAPI.createCourse(courseForm)
    ElMessage.success('创建成功')
    showCreateCourse.value = false
    courseForm.name = ''
    courseForm.description = ''
    fetchData()
  } catch (error) {
    ElMessage.error('创建失败')
  } finally {
    creating.value = false
  }
}

function viewCourse(course: any) {
  router.push(`/teacher/class-mgmt?id=${course.id}`)
}

function addHomework(course: any) {
  router.push(`/teacher/homework?courseId=${course.id}&action=create`)
}

function gradeSubmission(submission: any) {
  router.push(`/teacher/homework?submissionId=${submission.id}&action=grade`)
}
</script>

<style scoped>
.dashboard-container { display: flex; flex-direction: column; gap: 24px; }

.welcome-section { display: flex; justify-content: space-between; align-items: center; }
.welcome-text h2 { margin: 0 0 8px 0; font-size: 24px; }
.welcome-text p { margin: 0; color: #909399; font-size: 14px; }

.stat-grid { margin-bottom: 4px; }
.stat-card { border: none; border-radius: 12px; }
.stat-main { display: flex; align-items: center; gap: 16px; }

.stat-icon { width: 56px; height: 56px; border-radius: 12px; display: flex; align-items: center; justify-content: center; }
.stat-info .label { font-size: 13px; color: #909399; margin-bottom: 4px; }
.stat-info .value { font-size: 24px; font-weight: bold; color: #303133; }

.dashboard-content { display: flex; gap: 20px; }
.main-column { flex: 1; min-width: 0; }
.side-column { width: 300px; }

.chart-card { border-radius: 12px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }

.student-item { display: flex; align-items: center; gap: 12px; padding: 12px 0; border-bottom: 1px solid #f2f6fc; }
.student-item:last-child { border-bottom: none; }
.student-info .name { font-size: 14px; font-weight: 500; }
.student-info .course { font-size: 12px; color: #909399; }

.empty-state { padding: 40px 0; text-align: center; }
.empty-small { padding: 20px 0; }

.mt-20 { margin-top: 20px; }
</style>
