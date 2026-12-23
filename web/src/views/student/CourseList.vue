<template>
  <div class="my-courses">
    <div class="page-header">
      <h2 class="page-title">我的课程</h2>
      <div class="header-right">
        <el-input
          v-model="searchQuery"
          placeholder="搜索课程"
          :prefix-icon="Search"
          style="width: 240px"
          clearable
        />
        <el-button type="primary" @click="showEnrollDialog">
          <el-icon><Plus /></el-icon>
          加入新课程
        </el-button>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table :data="filteredCourses" style="width: 100%" v-loading="loading">
        <el-table-column prop="courseName" label="课程名称" min-width="200">
          <template #default="{ row }">
            <div class="course-name-cell">
              <el-icon class="course-icon"><Reading /></el-icon>
              <span>{{ row.courseName || row.name }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="teacherName" label="授课教师" width="120" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="enrolledAt" label="加入时间" width="160">
          <template #default="{ row }">
            {{ formatDate(row.enrolledAt) }}
          </template>
        </el-table-column>
        <el-table-column label="进度" width="200">
          <template #default="{ row }">
            <el-progress :percentage="row.progress || 0" :status="getProgressStatus(row.progress)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="enterCourse(row)">
              进入学习
            </el-button>
            <el-button link type="danger" @click="handleDropCourse(row)">
              退课
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && courses.length === 0" description="还没有加入任何课程" />
    </el-card>

    <!-- 加入课程对话框 -->
    <el-dialog
      v-model="enrollDialogVisible"
      title="加入新课程"
      width="600px"
      destroy-on-close
    >
      <div class="available-courses">
        <h4>可加入的课程</h4>
        <el-table :data="availableCourses" size="small" v-loading="loadingAvailable">
          <el-table-column prop="name" label="课程名称" min-width="150" />
          <el-table-column prop="teacherName" label="授课教师" width="100" />
          <el-table-column prop="studentCount" label="学生数" width="80">
            <template #default="{ row }">
              {{ row.studentCount || 0 }} / {{ row.maxStudents || '不限' }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button 
                type="primary" 
                size="small" 
                @click="handleEnroll(row)"
                :loading="enrollingId === row.id"
              >
                加入
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Reading } from '@element-plus/icons-vue'
import { getMyCourses } from '@/api/student'
import { getPublishedCourses } from '@/api/course'
import { enrollCourse, dropCourse } from '@/api/enrollment'

const router = useRouter()

interface Course {
  id: number
  courseId?: number
  courseName?: string
  name?: string
  teacherName?: string
  status: string
  enrolledAt?: string
  progress?: number
}

const courses = ref<Course[]>([])
const availableCourses = ref<any[]>([])
const loading = ref(false)
const loadingAvailable = ref(false)
const searchQuery = ref('')
const enrollDialogVisible = ref(false)
const enrollingId = ref<number | null>(null)

const filteredCourses = computed(() => {
  if (!searchQuery.value) return courses.value
  const query = searchQuery.value.toLowerCase()
  return courses.value.filter(c => 
    (c.courseName || c.name || '').toLowerCase().includes(query) ||
    (c.teacherName || '').toLowerCase().includes(query)
  )
})

const loadMyCourses = async () => {
  loading.value = true
  try {
    const res = await getMyCourses()
    const resData = res as any
    courses.value = (resData?.data || resData || []) as Course[]
  } catch (e: any) {
    console.error('加载课程失败:', e)
    ElMessage.error(e.message || '加载课程失败')
  } finally {
    loading.value = false
  }
}

const loadAvailableCourses = async () => {
  loadingAvailable.value = true
  try {
    const res = await getPublishedCourses()
    const resData = res as any
    const allCourses = (resData?.data || resData || []) as any[]
    
    // 过滤掉已加入的课程
    const enrolledIds = new Set(courses.value.map(c => c.courseId || c.id))
    availableCourses.value = allCourses.filter(c => !enrolledIds.has(c.id))
  } catch (e: any) {
    console.error('加载可加入课程失败:', e)
    ElMessage.error(e.message || '加载课程失败')
  } finally {
    loadingAvailable.value = false
  }
}

const showEnrollDialog = async () => {
  enrollDialogVisible.value = true
  await loadAvailableCourses()
}

const handleEnroll = async (course: any) => {
  enrollingId.value = course.id
  try {
    await enrollCourse(course.id)
    ElMessage.success('成功加入课程')
    await loadMyCourses()
    await loadAvailableCourses()
  } catch (e: any) {
    console.error('加入课程失败:', e)
    ElMessage.error(e.message || '加入课程失败')
  } finally {
    enrollingId.value = null
  }
}

const handleDropCourse = async (course: Course) => {
  try {
    await ElMessageBox.confirm(
      `确定要退出课程"${course.courseName || course.name}"吗？`,
      '确认退课',
      {
        confirmButtonText: '退课',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const courseId = course.courseId || course.id
    await dropCourse(courseId)
    ElMessage.success('已退出课程')
    await loadMyCourses()
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error('退课失败:', e)
      ElMessage.error(e.message || '退课失败')
    }
  }
}

const enterCourse = (course: Course) => {
  const courseId = course.courseId || course.id
  router.push(`/student/courses/${courseId}`)
}

const getStatusType = (status: string) => {
  const types: Record<string, string> = {
    'active': 'success',
    'completed': 'info',
    'dropped': 'danger'
  }
  return types[status] || 'info'
}

const getStatusText = (status: string) => {
  const texts: Record<string, string> = {
    'active': '学习中',
    'completed': '已完成',
    'dropped': '已退课'
  }
  return texts[status] || status
}

const getProgressStatus = (progress?: number) => {
  if (!progress) return ''
  if (progress >= 100) return 'success'
  if (progress >= 60) return ''
  return 'exception'
}

const formatDate = (dateStr?: string) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN')
}

onMounted(() => {
  loadMyCourses()
})
</script>

<style scoped>
.my-courses {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
}

.header-right {
  display: flex;
  gap: 10px;
  align-items: center;
}

.table-card {
  border-radius: 8px;
}

.course-name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.course-icon {
  font-size: 18px;
  color: #409EFF;
}

.available-courses {
  padding: 10px 0;
}

.available-courses h4 {
  margin: 0 0 15px 0;
  font-size: 16px;
  color: #606266;
}
</style>
