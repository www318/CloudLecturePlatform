<template>
  <div class="course-mgmt">
    <div class="page-header">
      <h2 class="page-title">课程管理</h2>
      <div class="header-right">
        <el-input
          v-model="searchQuery"
          placeholder="搜索课程名称或教师"
          :prefix-icon="Search"
          style="width: 240px"
          clearable
          @keyup.enter="refreshList"
        />
        <el-button type="primary" :icon="Plus" @click="showCreateDialog" class="ml-10">创建课程</el-button>
        <el-button :icon="Refresh" circle @click="refreshList" />
      </div>
    </div>

    <el-tabs v-model="activeTab" class="course-tabs">
      <el-tab-pane label="课程列表" name="list">
        <el-card shadow="never" class="table-card">
          <el-table :data="paginatedCourses" style="width: 100%" v-loading="loading">
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="name" label="课程名称" min-width="200" />
            <el-table-column prop="description" label="课程描述" min-width="200" show-overflow-tooltip />
            <el-table-column prop="teacherName" label="授课教师" width="120" />
            <el-table-column prop="studentCount" label="学生数" width="100" sortable />
            <el-table-column prop="lectureCount" label="讲义数" width="100" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)" size="small">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="创建时间" width="160" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="showEditDialog(row)">编辑</el-button>
                <el-button link type="warning" size="small" @click="handleToggleStatus(row)">
                  {{ row.status === 'published' ? '下架' : '发布' }}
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
      </el-tab-pane>

      <el-tab-pane label="待审核课程" name="pending">
        <el-card shadow="never" class="table-card" v-loading="pendingLoading">
          <div v-if="pendingCourses.length === 0" class="empty-state">
            <el-icon :size="64" color="#909399"><CircleCheck /></el-icon>
            <p>暂无待审核课程</p>
          </div>
          <el-table v-else :data="pendingCourses" style="width: 100%">
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="name" label="课程名称" min-width="200" />
            <el-table-column prop="description" label="课程描述" min-width="200" show-overflow-tooltip />
            <el-table-column prop="teacherName" label="授课教师" width="120" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag type="warning" size="small">{{ row.status === 'pending' ? '待审核' : '草稿' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button type="success" size="small" @click="handleApproveCourse(row)">
                  <el-icon><Check /></el-icon> 通过
                </el-button>
                <el-button type="danger" size="small" @click="showRejectCourseDialog(row)">
                  <el-icon><Close /></el-icon> 拒绝
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 拒绝对话框 -->
    <el-dialog v-model="rejectDialogVisible" title="拒绝课程" width="400px">
      <el-form :model="rejectForm" label-width="80px">
        <el-form-item label="拒绝原因">
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            :rows="3"
            placeholder="请输入拒绝原因（必填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="handleRejectCourse" :loading="submitting">确认拒绝</el-button>
      </template>
    </el-dialog>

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
        <el-form-item label="授课教师" required>
          <el-select v-model="courseForm.teacherId" placeholder="请选择授课教师" style="width: 100%">
            <el-option
              v-for="teacher in teachers"
              :key="teacher.id"
              :label="teacher.name"
              :value="teacher.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="课程状态">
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
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { Search, Plus, Refresh, CircleCheck, Check, Close } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as AdminAPI from '@/api/admin'

interface Course {
  id: number
  name: string
  description: string
  teacherName: string
  teacherId?: number
  studentCount: number
  lectureCount: number
  status: string
  createdAt: string
}

interface Teacher {
  id: number
  name: string
}

const activeTab = ref('list')
const loading = ref(false)
const pendingLoading = ref(false)
const searchQuery = ref('')
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const courses = ref<Course[]>([])
const teachers = ref<Teacher[]>([])
const pendingCourses = ref<Course[]>([])

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const rejectDialogVisible = ref(false)
const selectedCourse = ref<Course | null>(null)
const rejectForm = ref({ reason: '' })

const courseForm = ref({
  id: 0,
  name: '',
  description: '',
  teacherId: 0 as number | undefined,
  status: 'draft'
})

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    published: 'success',
    draft: 'info',
    pending: 'warning',
    rejected: 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    published: '已发布',
    draft: '草稿',
    pending: '待审核',
    rejected: '已拒绝'
  }
  return map[status] || status
}

const loadPendingCourses = async () => {
  pendingLoading.value = true
  try {
    const res = await AdminAPI.getPendingCourses() as any
    pendingCourses.value = res || []
  } catch (error) {
    console.error('获取待审核课程失败:', error)
    ElMessage.error('获取待审核课程失败')
  } finally {
    pendingLoading.value = false
  }
}

const handleApproveCourse = async (course: Course) => {
  try {
    await AdminAPI.approveCourse(course.id)
    ElMessage.success(`课程 "${course.name}" 已通过审核`)
    loadPendingCourses()
  } catch (error) {
    console.error('审核失败:', error)
    ElMessage.error('审核失败')
  }
}

const showRejectCourseDialog = (course: Course) => {
  selectedCourse.value = course
  rejectForm.value.reason = ''
  rejectDialogVisible.value = true
}

const handleRejectCourse = async () => {
  if (!selectedCourse.value) return

  if (!rejectForm.value.reason.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }

  submitting.value = true
  try {
    await AdminAPI.rejectCourse(selectedCourse.value.id, rejectForm.value.reason)
    ElMessage.success(`课程 "${selectedCourse.value.name}" 已拒绝`)
    rejectDialogVisible.value = false
    loadPendingCourses()
  } catch (error) {
    console.error('拒绝失败:', error)
    ElMessage.error('拒绝失败')
  } finally {
    submitting.value = false
  }
}

const filteredCourses = computed(() => {
  if (!searchQuery.value) return courses.value
  const q = searchQuery.value.toLowerCase()
  return courses.value.filter(c =>
    c.name.toLowerCase().includes(q) ||
    (c.teacherName || '').toLowerCase().includes(q)
  )
})

const paginatedCourses = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredCourses.value.slice(start, start + pageSize.value)
})

const refreshList = async () => {
  loading.value = true
  try {
    const res = await AdminAPI.getAllCourses() as any
    courses.value = res || []
    total.value = courses.value.length
  } catch (error) {
    console.error('获取课程列表失败:', error)
    ElMessage.error('获取课程列表失败')
  } finally {
    loading.value = false
  }
}

const loadTeachers = async () => {
  try {
    const res = await AdminAPI.getAllTeachers() as any
    teachers.value = res || []
  } catch (error) {
    console.error('获取教师列表失败:', error)
  }
}

const showCreateDialog = () => {
  isEdit.value = false
  courseForm.value = {
    id: 0,
    name: '',
    description: '',
    teacherId: undefined,
    status: 'draft'
  }
  dialogVisible.value = true
}

const showEditDialog = (row: Course) => {
  isEdit.value = true
  courseForm.value = {
    id: row.id,
    name: row.name,
    description: row.description || '',
    teacherId: row.teacherId,
    status: row.status
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!courseForm.value.name || !courseForm.value.teacherId) {
    ElMessage.warning('请填写课程名称和选择授课教师')
    return
  }

  submitting.value = true
  try {
    if (isEdit.value) {
      await AdminAPI.updateCourse(courseForm.value.id, {
        name: courseForm.value.name,
        description: courseForm.value.description,
        teacherId: courseForm.value.teacherId,
        status: courseForm.value.status
      } as any)
      ElMessage.success('课程更新成功')
    } else {
      await AdminAPI.createCourse({
        name: courseForm.value.name,
        description: courseForm.value.description,
        teacherId: courseForm.value.teacherId,
        status: courseForm.value.status
      } as any)
      ElMessage.success('课程创建成功')
    }
    dialogVisible.value = false
    refreshList()
  } catch (error) {
    console.error('保存课程失败:', error)
    ElMessage.error('保存课程失败')
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (row: Course) => {
  const newStatus = row.status === 'published' ? 'draft' : 'published'
  try {
    await AdminAPI.updateCourse(row.id, { status: newStatus } as any)
    ElMessage.success(`课程已${newStatus === 'published' ? '发布' : '下架'}`)
    refreshList()
  } catch (error) {
    console.error('更新状态失败:', error)
    ElMessage.error('更新状态失败')
  }
}

const handleDelete = async (row: Course) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除课程 "${row.name}" 吗？删除后无法恢复。`,
      '危险操作',
      { type: 'error', confirmButtonText: '确定删除' }
    )
    try {
      await AdminAPI.deleteCourse(row.id)
      ElMessage.success('课程已删除')
      refreshList()
    } catch (error) {
      ElMessage.error('删除失败，该课程可能有关联数据')
    }
  } catch {
    // User cancelled
  }
}

watch(searchQuery, () => {
  currentPage.value = 1
})

watch(activeTab, (newTab) => {
  if (newTab === 'pending') {
    loadPendingCourses()
  }
})

onMounted(() => {
  refreshList()
  loadTeachers()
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
  font-size: 20px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.table-card {
  border-radius: 12px;
}

.pagination-bar {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
}

.ml-10 {
  margin-left: 10px;
}
</style>
