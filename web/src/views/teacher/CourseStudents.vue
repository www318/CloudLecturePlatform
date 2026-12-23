<template>
  <div class="course-students-page">
    <el-page-header @back="goBack" :content="`课程学生管理 - ${courseInfo?.name || ''}`" />
    
    <el-card class="info-card" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>课程信息</span>
          <el-tag :type="courseInfo?.status === 'published' ? 'success' : 'info'">
            {{ courseInfo?.status === 'published' ? '已发布' : '未发布' }}
          </el-tag>
        </div>
      </template>
      
      <el-descriptions :column="3" border>
        <el-descriptions-item label="课程名称">{{ courseInfo?.name }}</el-descriptions-item>
        <el-descriptions-item label="选课人数">{{ students.length }}人</el-descriptions-item>
        <el-descriptions-item label="课程状态">
          <el-tag :type="courseInfo?.status === 'published' ? 'success' : 'info'">
            {{ courseInfo?.status === 'published' ? '已发布' : '未发布' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="课程描述" :span="3">{{ courseInfo?.description || '暂无描述' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card class="students-card">
      <template #header>
        <div class="card-header">
          <span>选课学生列表</span>
          <div class="header-actions">
            <el-input
              v-model="searchQuery"
              placeholder="搜索学生姓名/学号"
              style="width: 200px"
              clearable
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button type="primary" @click="showAddDialog">
              <el-icon><Plus /></el-icon>
              添加学生
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="filteredStudents" stripe v-loading="loadingStudents">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="studentId" label="学号" width="100" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column label="头像" width="80">
          <template #default="{ row }">
            <el-avatar :size="40" :src="row.avatar || '/default-avatar.png'" />
          </template>
        </el-table-column>
        <el-table-column label="选课时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.enrolledAt) }}
          </template>
        </el-table-column>
        <el-table-column label="进度" width="150">
          <template #default="{ row }">
            <el-progress :percentage="row.progress || 0" :stroke-width="8" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" link @click="removeStudent(row)">
              移除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="filteredStudents.length === 0 && !loadingStudents" description="暂无学生选课" />
    </el-card>

    <!-- 添加学生对话框 -->
    <el-dialog v-model="addDialog.visible" title="添加学生到课程" width="500px">
      <el-form :model="addDialog.form" label-width="100px">
        <el-form-item label="学生ID" required>
          <el-input-number v-model="addDialog.form.studentId" :min="1" style="width: 200px" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmAdd" :loading="addDialog.loading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyCourses } from '@/api/teacher'
import { getCourseStudents } from '@/api/course'

const route = useRoute()
const router = useRouter()
const courseId = computed(() => Number(route.params.courseId))

const loading = ref(false)
const loadingStudents = ref(false)
const courseInfo = ref<any>(null)
const students = ref<any[]>([])
const searchQuery = ref('')

const addDialog = ref({
  visible: false,
  loading: false,
  form: {
    studentId: null as number | null
  }
})

const filteredStudents = computed(() => {
  if (!searchQuery.value) return students.value
  const query = searchQuery.value.toLowerCase()
  return students.value.filter(s => 
    s.name?.toLowerCase().includes(query) ||
    s.username?.toLowerCase().includes(query) ||
    String(s.studentId).includes(query)
  )
})

const loadCourseInfo = async () => {
  try {
    const courses = await getMyCourses()
    courseInfo.value = courses.find((c: any) => c.id === courseId.value)
  } catch (error) {
    console.error('加载课程信息失败:', error)
  }
}

const loadStudents = async () => {
  loadingStudents.value = true
  try {
    const res = await getCourseStudents(courseId.value)
    students.value = res || []
  } catch (error) {
    console.error('加载学生列表失败:', error)
    ElMessage.error('加载学生列表失败')
  } finally {
    loadingStudents.value = false
  }
}

const goBack = () => {
  router.push('/teacher/courses')
}

const showAddDialog = () => {
  addDialog.value.form.studentId = null
  addDialog.value.visible = true
}

const confirmAdd = async () => {
  if (!addDialog.value.form.studentId) {
    ElMessage.warning('请输入学生ID')
    return
  }
  
  addDialog.value.loading = true
  try {
    // 使用已有的API添加学生到课程
    const { addStudentToCourse } = await import('@/api/teacher')
    await addStudentToCourse(courseId.value, addDialog.value.form.studentId)
    ElMessage.success('学生添加成功')
    addDialog.value.visible = false
    loadStudents()
  } catch (error) {
    console.error('添加学生失败:', error)
    ElMessage.error('添加学生失败')
  } finally {
    addDialog.value.loading = false
  }
}

const removeStudent = async (student: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要将 "${student.name}" 从课程中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '移除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    // 使用已有的API移除学生
    const { removeStudentFromCourse } = await import('@/api/teacher')
    await removeStudentFromCourse(courseId.value, student.studentId)
    ElMessage.success('学生已移除')
    loadStudents()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('移除学生失败:', error)
      ElMessage.error('移除学生失败')
    }
  }
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

onMounted(() => {
  loadCourseInfo()
  loadStudents()
})
</script>

<style scoped>
.course-students-page {
  padding: 20px;
}

.info-card {
  margin: 20px 0;
}

.students-card {
  margin-top: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}
</style>
