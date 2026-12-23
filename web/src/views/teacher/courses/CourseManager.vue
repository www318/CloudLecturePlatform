<template>
  <div class="course-mgmt">
    <div class="page-header">
      <h2 class="page-title">我的课程</h2>
      <div class="header-right">
        <el-input
          v-model="searchQuery"
          placeholder="搜索课程名称"
          :prefix-icon="Search"
          style="width: 240px"
          clearable
          @keyup.enter="refreshList"
        />
        <el-button type="primary" :icon="Plus" @click="showCreateDialog" class="ml-10">创建课程</el-button>
        <el-button :icon="Refresh" circle @click="refreshList" />
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table :data="paginatedCourses" style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="课程名称" min-width="200" />
        <el-table-column prop="description" label="课程描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="studentCount" label="学生数" width="100" sortable />
        <el-table-column prop="lectureCount" label="讲义数" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'published' ? 'success' : 'warning'" size="small">
              {{ row.status === 'published' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="380" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="showEditDialog(row)">编辑</el-button>
            <el-button link type="info" size="small" @click="showStudentManagement(row)">
              管理学生
            </el-button>
            <el-button link type="success" size="small" @click="showCourseStats(row)">
              数据统计
            </el-button>
            <el-button link type="warning" size="small" @click="handlePublish(row)" v-if="row.status !== 'published'">
              发布
            </el-button>
            <el-button link type="warning" size="small" @click="handleUnpublish(row)" v-else>
              下架
            </el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="refreshList"
        />
      </div>
    </el-card>

    <!-- 创建/编辑课程对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑课程' : '创建课程'"
      width="500px"
      destroy-on-close
    >
      <el-form :model="courseForm" label-width="100px" label-position="top">
        <el-form-item label="课程名称" required>
          <el-input v-model="courseForm.name" placeholder="请输入课程名称" />
        </el-form-item>
        <el-form-item label="课程描述">
          <el-input
            v-model="courseForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入课程描述"
          />
        </el-form-item>
        <el-form-item label="封面图片">
          <el-input v-model="courseForm.coverImage" placeholder="封面图片URL（可选）" />
        </el-form-item>
        <el-form-item label="最大学生数">
          <el-input-number v-model="courseForm.maxStudents" :min="0" :max="1000" placeholder="0表示不限" />
        </el-form-item>
        <el-form-item label="课程状态" v-if="isEdit">
          <el-switch
            v-model="courseForm.status"
            active-text="发布"
            inactive-text="草稿"
            active-value="published"
            inactive-value="draft"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          {{ isEdit ? '保存' : '创建' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 学生管理对话框 -->
    <el-dialog
      v-model="studentDialogVisible"
      :title="selectedCourse?.name + ' - 学生管理'"
      width="700px"
      destroy-on-close
    >
      <div class="student-management">
        <div class="add-student-section">
          <el-form :inline="true" :model="studentSearchForm">
            <el-form-item label="学生ID">
              <el-input v-model="studentSearchForm.studentId" placeholder="输入学生ID" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleAddStudent" :loading="addingStudent">
                添加学生
              </el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-divider />

        <div class="student-list">
          <h4>已加入学生 ({{ courseStudents.length }})</h4>
          <el-table :data="courseStudents" size="small" v-loading="loadingStudents">
            <el-table-column prop="studentId" label="学生ID" width="100" />
            <el-table-column prop="studentName" label="学生姓名" width="120" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'active' ? 'success' : 'info'" size="small">
                  {{ row.status === 'active' ? '学习中' : row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="enrolledAt" label="加入时间" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" size="small" @click="handleRemoveStudent(row)">
                  移除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-dialog>

    <!-- 课程统计对话框 -->
    <el-dialog
      v-model="statsDialogVisible"
      :title="selectedCourse?.name + ' - 课程统计'"
      width="700px"
      destroy-on-close
    >
      <div v-loading="loadingStats" class="stats-content">
        <el-row :gutter="20">
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ courseStats.studentCount || 0 }}</div>
              <div class="stat-label">学生数</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ courseStats.lectureCount || 0 }}</div>
              <div class="stat-label">讲义数</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ courseStats.homeworkCount || 0 }}</div>
              <div class="stat-label">作业数</div>
            </div>
          </el-col>
        </el-row>
        
        <el-row :gutter="20" style="margin-top: 20px">
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ courseStats.submissionRate || 0 }}%</div>
              <div class="stat-label">提交率</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ courseStats.gradingRate || 0 }}%</div>
              <div class="stat-label">批改率</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ courseStats.averageScore || 0 }}</div>
              <div class="stat-label">平均分</div>
            </div>
          </el-col>
        </el-row>

        <div class="score-distribution" style="margin-top: 30px">
          <h4>成绩分布</h4>
          <el-progress
            :text-inside="true"
            :stroke-width="20"
            :percentage="getExcellentPercent()"
            status="success"
          >
            优秀 (90+): {{ courseStats.scoreDistribution?.excellent || 0 }}人
          </el-progress>
          <el-progress
            :text-inside="true"
            :stroke-width="20"
            :percentage="getGoodPercent()"
            status="success"
            style="margin-top: 10px"
          >
            良好 (80-89): {{ courseStats.scoreDistribution?.good || 0 }}人
          </el-progress>
          <el-progress
            :text-inside="true"
            :stroke-width="20"
            :percentage="getMediumPercent()"
            style="margin-top: 10px"
          >
            中等 (60-79): {{ courseStats.scoreDistribution?.medium || 0 }}人
          </el-progress>
          <el-progress
            :text-inside="true"
            :stroke-width="20"
            :percentage="getPoorPercent()"
            status="exception"
            style="margin-top: 10px"
          >
            不及格 (<60): {{ courseStats.scoreDistribution?.poor || 0 }}人
          </el-progress>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { getMyCourses, createCourse, updateCourse, deleteCourse, publishCourse, unpublishCourse, getCourseEnrollments, addStudentToCourse, removeStudentFromCourse, getCourseStats } from '@/api/teacher'

const router = useRouter()

interface Course {
  id: number
  name: string
  description?: string
  coverImage?: string
  status: string
  maxStudents?: number
  studentCount?: number
  lectureCount?: number
  createdAt?: string
}

const courses = ref<Course[]>([])
const loading = ref(false)
const searchQuery = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)

const courseForm = ref<Partial<Course>>({
  name: '',
  description: '',
  coverImage: '',
  maxStudents: 0,
  status: 'draft'
})

// 学生管理
const studentDialogVisible = ref(false)
const selectedCourse = ref<Course | null>(null)
const courseStudents = ref<any[]>([])
const loadingStudents = ref(false)
const addingStudent = ref(false)
const studentSearchForm = ref({
  studentId: ''
})

// 课程统计
const statsDialogVisible = ref(false)
const loadingStats = ref(false)
const courseStats = ref<any>({})

const paginatedCourses = computed(() => {
  let filtered = courses.value
  if (searchQuery.value) {
    const query = searchQuery.value.toLowerCase()
    filtered = filtered.filter(c => 
      c.name?.toLowerCase().includes(query) ||
      c.description?.toLowerCase().includes(query)
    )
  }
  total.value = filtered.length
  const start = (currentPage.value - 1) * pageSize.value
  return filtered.slice(start, start + pageSize.value)
})

const loadCourses = async () => {
  loading.value = true
  try {
    const res = await getMyCourses()
    const resData = res as any
    courses.value = (resData?.data || resData || []) as Course[]
    total.value = courses.value.length
  } catch (e: any) {
    console.error('加载课程失败:', e)
    ElMessage.error(e.message || '加载课程失败')
  } finally {
    loading.value = false
  }
}

const refreshList = () => {
  currentPage.value = 1
  loadCourses()
}

const showCreateDialog = () => {
  isEdit.value = false
  courseForm.value = {
    name: '',
    description: '',
    coverImage: '',
    maxStudents: 0,
    status: 'draft'
  }
  dialogVisible.value = true
}

const showEditDialog = (course: Course) => {
  isEdit.value = true
  courseForm.value = { ...course }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!courseForm.value.name?.trim()) {
    ElMessage.warning('请输入课程名称')
    return
  }

  submitting.value = true
  try {
    if (isEdit.value && courseForm.value.id) {
      await updateCourse(courseForm.value.id, {
        name: courseForm.value.name,
        description: courseForm.value.description,
        coverImage: courseForm.value.coverImage,
        maxStudents: courseForm.value.maxStudents,
        status: courseForm.value.status
      })
      ElMessage.success('保存成功')
    } else {
      await createCourse({
        name: courseForm.value.name,
        description: courseForm.value.description,
        coverImage: courseForm.value.coverImage,
        maxStudents: courseForm.value.maxStudents
      })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadCourses()
  } catch (e: any) {
    console.error('创建/保存课程失败:', e)
    ElMessage.error(e.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

const handlePublish = async (course: Course) => {
  try {
    await ElMessageBox.confirm(`确定要发布课程"${course.name}"吗？`, '确认发布', {
      confirmButtonText: '发布',
      cancelButtonText: '取消',
      type: 'success'
    })
    await publishCourse(course.id)
    ElMessage.success('发布成功')
    loadCourses()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '发布失败')
    }
  }
}

const handleUnpublish = async (course: Course) => {
  try {
    await ElMessageBox.confirm(`确定要下架课程"${course.name}"吗？`, '确认下架', {
      confirmButtonText: '下架',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await unpublishCourse(course.id)
    ElMessage.success('下架成功')
    loadCourses()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '下架失败')
    }
  }
}

const handleDelete = async (course: Course) => {
  try {
    await ElMessageBox.confirm(`确定要删除课程 "${course.name}" 吗？`, '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await deleteCourse(course.id)
    ElMessage.success('删除成功')
    refreshList()
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error('删除失败:', e)
      ElMessage.error(e.message || '删除失败')
    }
  }
}

// ========== 课程统计方法 ==========

const showCourseStats = async (course: Course) => {
  selectedCourse.value = course
  statsDialogVisible.value = true
  loadingStats.value = true
  try {
    const res = await getCourseStats(course.id)
    const resData = res as any
    courseStats.value = resData?.data || resData || {}
  } catch (e: any) {
    console.error('加载统计数据失败:', e)
    ElMessage.error(e.message || '加载统计数据失败')
  } finally {
    loadingStats.value = false
  }
}

const getExcellentPercent = () => {
  const total = (courseStats.value.scoreDistribution?.excellent || 0) +
    (courseStats.value.scoreDistribution?.good || 0) +
    (courseStats.value.scoreDistribution?.medium || 0) +
    (courseStats.value.scoreDistribution?.poor || 0)
  return total > 0 ? Math.round((courseStats.value.scoreDistribution?.excellent || 0) / total * 100) : 0
}

const getGoodPercent = () => {
  const total = (courseStats.value.scoreDistribution?.excellent || 0) +
    (courseStats.value.scoreDistribution?.good || 0) +
    (courseStats.value.scoreDistribution?.medium || 0) +
    (courseStats.value.scoreDistribution?.poor || 0)
  return total > 0 ? Math.round((courseStats.value.scoreDistribution?.good || 0) / total * 100) : 0
}

const getMediumPercent = () => {
  const total = (courseStats.value.scoreDistribution?.excellent || 0) +
    (courseStats.value.scoreDistribution?.good || 0) +
    (courseStats.value.scoreDistribution?.medium || 0) +
    (courseStats.value.scoreDistribution?.poor || 0)
  return total > 0 ? Math.round((courseStats.value.scoreDistribution?.medium || 0) / total * 100) : 0
}

const getPoorPercent = () => {
  const total = (courseStats.value.scoreDistribution?.excellent || 0) +
    (courseStats.value.scoreDistribution?.good || 0) +
    (courseStats.value.scoreDistribution?.medium || 0) +
    (courseStats.value.scoreDistribution?.poor || 0)
  return total > 0 ? Math.round((courseStats.value.scoreDistribution?.poor || 0) / total * 100) : 0
}

const enterCourse = (course: Course) => {
  router.push(`/teacher/lectures?courseId=${course.id}`)
}

// ========== 学生管理方法 ==========
const showStudentManagement = async (course: Course) => {
  selectedCourse.value = course
  studentDialogVisible.value = true
  await loadCourseStudents(course.id)
}

const loadCourseStudents = async (courseId: number) => {
  loadingStudents.value = true
  try {
    const res = await getCourseEnrollments(courseId)
    const resData = res as any
    courseStudents.value = (resData?.data || resData || []) as any[]
  } catch (e: any) {
    console.error('加载学生列表失败:', e)
    ElMessage.error(e.message || '加载学生列表失败')
  } finally {
    loadingStudents.value = false
  }
}

const handleAddStudent = async () => {
  if (!studentSearchForm.value.studentId) {
    ElMessage.warning('请输入学生ID')
    return
  }
  
  const studentId = parseInt(studentSearchForm.value.studentId)
  if (isNaN(studentId)) {
    ElMessage.warning('学生ID必须是数字')
    return
  }
  
  if (!selectedCourse.value) return
  
  addingStudent.value = true
  try {
    await addStudentToCourse(selectedCourse.value.id, studentId)
    ElMessage.success('学生添加成功')
    studentSearchForm.value.studentId = ''
    await loadCourseStudents(selectedCourse.value.id)
  } catch (e: any) {
    console.error('添加学生失败:', e)
    ElMessage.error(e.message || '添加学生失败')
  } finally {
    addingStudent.value = false
  }
}

const handleRemoveStudent = async (student: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要将学生"${student.studentName || student.studentId}"从课程中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '移除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    if (!selectedCourse.value) return
    
    await removeStudentFromCourse(selectedCourse.value.id, student.studentId)
    ElMessage.success('学生已移除')
    await loadCourseStudents(selectedCourse.value.id)
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error('移除学生失败:', e)
      ElMessage.error(e.message || '移除学生失败')
    }
  }
}

onMounted(() => {
  loadCourses()
})
</script>

<style scoped>
.course-mgmt {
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

.pagination-bar {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.ml-10 {
  margin-left: 10px;
}

.student-management {
  padding: 10px 0;
}

.add-student-section {
  margin-bottom: 20px;
}

.student-list h4 {
  margin: 10px 0;
}

.stat-card {
  text-align: center;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
}

.stat-card .stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #409eff;
}

.stat-card .stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 8px;
}

.score-distribution h4 {
  margin-bottom: 15px;
}
</style>
