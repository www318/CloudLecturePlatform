<template>
  <div class="class-students-page">
    <el-page-header @back="goBack" :content="`班级学生管理 - ${classInfo?.name || ''}`" />
    
    <el-card class="info-card" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>班级信息</span>
          <div class="header-actions">
            <el-tag :type="classInfo?.status === 'active' ? 'success' : 'info'">
              {{ classInfo?.status === 'active' ? '进行中' : '已结束' }}
            </el-tag>
          </div>
        </div>
      </template>
      
      <el-descriptions :column="3" border>
        <el-descriptions-item label="班级名称">{{ classInfo?.name }}</el-descriptions-item>
        <el-descriptions-item label="班级人数">{{ students.length }}人</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatTime(classInfo?.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="班级描述" :span="3">{{ classInfo?.description || '暂无描述' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card class="students-card">
      <template #header>
        <div class="card-header">
          <span>学生列表</span>
          <div class="header-actions">
            <el-input
              v-model="searchQuery"
              placeholder="搜索学生姓名/学号"
              style="width: 200px"
              clearable
              @input="handleSearch"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button type="primary" @click="showAddDialog">
              <el-icon><Plus /></el-icon>
              添加学生
            </el-button>
            <el-button type="success" @click="showImportDialog">
              <el-icon><Upload /></el-icon>
              批量导入
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="filteredStudents" stripe v-loading="loadingStudents">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="studentId" label="学号" width="100" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column label="头像" width="80">
          <template #default="{ row }">
            <el-avatar :size="40" :src="row.avatar || '/default-avatar.png'" />
          </template>
        </el-table-column>
        <el-table-column prop="level" label="等级" width="100">
          <template #default="{ row }">
            <el-tag size="small">LV.{{ row.level || 1 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="加入时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.joinedAt) }}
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

      <el-empty v-if="filteredStudents.length === 0 && !loadingStudents" description="暂无学生" />
    </el-card>

    <!-- 添加学生对话框 -->
    <el-dialog v-model="addDialog.visible" title="添加学生到班级" width="500px">
      <el-form :model="addDialog.form" label-width="100px">
        <el-form-item label="学生ID" required>
          <el-input-number v-model="addDialog.form.studentId" :min="1" style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-alert
            title="提示"
            type="info"
            :closable="false"
            show-icon
          >
            <template #default>
              输入学生ID后点击确定，系统会将该学生添加到班级。您可以在用户管理页面查看学生ID。
            </template>
          </el-alert>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmAdd" :loading="addDialog.loading">确定</el-button>
      </template>
    </el-dialog>

    <!-- 批量导入学生对话框 -->
    <el-dialog v-model="importDialog.visible" title="批量导入学生" width="600px">
      <el-alert
        title="导入说明"
        type="info"
        :closable="false"
        show-icon
        style="margin-bottom: 15px"
      >
        <template #default>
          请输入学生用户名，每行一个。系统会根据用户名查找学生并添加到班级中。
        </template>
      </el-alert>
      <el-input
        v-model="importDialog.usernames"
        type="textarea"
        :rows="10"
        placeholder="student001&#10;student002&#10;student003"
      />
      <template #footer>
        <el-button @click="importDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmImport" :loading="importDialog.loading">
          导入
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Plus, Search, Upload } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getClassStudents, addStudentToClass, removeStudentFromClass, importStudentsToClass } from '@/api/class'
import { getClasses } from '@/api/class'

const route = useRoute()
const router = useRouter()
const classId = computed(() => Number(route.params.classId))

const loading = ref(false)
const loadingStudents = ref(false)
const classInfo = ref<any>(null)
const students = ref<any[]>([])
const searchQuery = ref('')

const addDialog = ref({
  visible: false,
  loading: false,
  form: {
    studentId: null as number | null
  }
})

const importDialog = ref({
  visible: false,
  loading: false,
  usernames: ''
})

const filteredStudents = computed(() => {
  if (!searchQuery.value) return students.value
  const query = searchQuery.value.toLowerCase()
  return students.value.filter(s => 
    s.studentName?.toLowerCase().includes(query) ||
    s.username?.toLowerCase().includes(query) ||
    String(s.studentId).includes(query)
  )
})

const loadClassInfo = async () => {
  try {
    const classes = await getClasses()
    classInfo.value = classes.find((c: any) => c.id === classId.value)
  } catch (error) {
    console.error('加载班级信息失败:', error)
  }
}

const loadStudents = async () => {
  loadingStudents.value = true
  try {
    const res = await getClassStudents(classId.value)
    students.value = res || []
  } catch (error) {
    console.error('加载学生列表失败:', error)
    ElMessage.error('加载学生列表失败')
  } finally {
    loadingStudents.value = false
  }
}

const goBack = () => {
  router.push('/teacher/class-mgmt')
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
    await addStudentToClass(classId.value, addDialog.value.form.studentId)
    ElMessage.success('学生添加成功')
    addDialog.value.visible = false
    loadStudents()
    loadClassInfo()
  } catch (error) {
    console.error('添加学生失败:', error)
    ElMessage.error('添加学生失败')
  } finally {
    addDialog.value.loading = false
  }
}

const showImportDialog = () => {
  importDialog.value.usernames = ''
  importDialog.value.visible = true
}

const confirmImport = async () => {
  if (!importDialog.value.usernames.trim()) {
    ElMessage.warning('请输入学生用户名')
    return
  }
  
  const usernames = importDialog.value.usernames
    .split('\n')
    .map(s => s.trim())
    .filter(s => s.length > 0)
  
  if (usernames.length === 0) {
    ElMessage.warning('请输入有效的用户名')
    return
  }
  
  importDialog.value.loading = true
  try {
    const res = await importStudentsToClass(classId.value, usernames) as any
    ElMessage.success(res.message || '导入完成')
    if (res.successCount > 0) {
      importDialog.value.visible = false
      loadStudents()
      loadClassInfo()
    }
  } catch (error: any) {
    console.error('导入失败:', error)
    ElMessage.error(error.response?.data?.message || '导入失败')
  } finally {
    importDialog.value.loading = false
  }
}

const removeStudent = async (student: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要将 "${student.studentName}" 从班级中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '移除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await removeStudentFromClass(classId.value, student.studentId)
    ElMessage.success('学生已移除')
    loadStudents()
    loadClassInfo()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('移除学生失败:', error)
      ElMessage.error('移除学生失败')
    }
  }
}

const handleSearch = () => {
  // 搜索由computed属性自动处理
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

onMounted(() => {
  loadClassInfo()
  loadStudents()
})
</script>

<style scoped>
.class-students-page {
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
