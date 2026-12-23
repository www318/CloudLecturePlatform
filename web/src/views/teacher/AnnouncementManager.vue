<template>
  <div class="announcement-manager-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>公告管理</span>
          <el-button type="primary" @click="showCreateDialog">
            <el-icon><Plus /></el-icon>
            发布公告
          </el-button>
        </div>
      </template>

      <el-table :data="announcements" stripe v-loading="loading">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="300" show-overflow-tooltip />
        <el-table-column label="优先级" width="100">
          <template #default="{ row }">
            <el-tag :type="getPriorityType(row.priority)">
              {{ getPriorityLabel(row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布范围" width="150">
          <template #default="{ row }">
            {{ row.courseId ? '课程公告' : '全局公告' }}
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发布时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="editAnnouncement(row)">编辑</el-button>
            <el-button type="danger" link @click="deleteAnnouncement(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="announcements.length === 0 && !loading" description="暂无公告" />
    </el-card>

    <!-- 创建/编辑公告对话框 -->
    <el-dialog 
      v-model="dialog.visible" 
      :title="dialog.isEdit ? '编辑公告' : '发布公告'" 
      width="600px"
    >
      <el-form :model="dialog.form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="标题" prop="title">
          <el-input v-model="dialog.form.title" placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input 
            v-model="dialog.form.content" 
            type="textarea" 
            :rows="6"
            placeholder="请输入公告内容"
          />
        </el-form-item>
        <el-form-item label="优先级">
          <el-radio-group v-model="dialog.form.priority">
            <el-radio label="low">低</el-radio>
            <el-radio label="normal">普通</el-radio>
            <el-radio label="high">高</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="发布范围">
          <el-radio-group v-model="dialog.form.scope">
            <el-radio label="global">全局公告</el-radio>
            <el-radio label="course">课程公告</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="选择课程" v-if="dialog.form.scope === 'course'">
          <el-select v-model="dialog.form.courseId" placeholder="选择课程" style="width: 100%">
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="course.name"
              :value="course.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitAnnouncement" :loading="dialog.loading">
          {{ dialog.isEdit ? '保存' : '发布' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { getMyCourses } from '@/api/teacher'
import { getCourseAnnouncements, createAnnouncement, updateAnnouncement, deleteAnnouncement as deleteAnnouncementApi } from '@/api/announcement'

const loading = ref(false)
const announcements = ref<any[]>([])
const courses = ref<any[]>([])
const formRef = ref<FormInstance>()

const dialog = ref({
  visible: false,
  loading: false,
  isEdit: false,
  form: {
    id: null as number | null,
    title: '',
    content: '',
    priority: 'normal',
    scope: 'global',
    courseId: null as number | null
  }
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

const loadAnnouncements = async () => {
  loading.value = true
  try {
    // 获取所有课程公告
    const allAnnouncements: any[] = []
    
    // 先获取所有课程
    const coursesList = await getMyCourses()
    
    // 对每个课程获取公告
    for (const course of coursesList || []) {
      try {
        const courseAnnouncements = await getCourseAnnouncements(course.id)
        if (courseAnnouncements && Array.isArray(courseAnnouncements)) {
          allAnnouncements.push(...courseAnnouncements)
        }
      } catch (e) {
        // 忽略单个课程的错误
      }
    }
    
    // 去重并排序
    const uniqueAnnouncements = allAnnouncements.filter((item, index, self) => 
      index === self.findIndex((t) => t.id === item.id)
    )
    uniqueAnnouncements.sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
    
    announcements.value = uniqueAnnouncements
  } catch (error) {
    console.error('加载公告失败:', error)
    ElMessage.error('加载公告失败')
  } finally {
    loading.value = false
  }
}

const loadCourses = async () => {
  try {
    const res = await getMyCourses()
    courses.value = res || []
  } catch (error) {
    console.error('加载课程失败:', error)
  }
}

const showCreateDialog = () => {
  dialog.value.isEdit = false
  dialog.value.form = {
    id: null,
    title: '',
    content: '',
    priority: 'normal',
    scope: 'global',
    courseId: null
  }
  dialog.value.visible = true
}

const editAnnouncement = (row: any) => {
  dialog.value.isEdit = true
  dialog.value.form = {
    id: row.id,
    title: row.title,
    content: row.content,
    priority: row.priority || 'normal',
    scope: row.courseId ? 'course' : 'global',
    courseId: row.courseId
  }
  dialog.value.visible = true
}

const submitAnnouncement = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    
    if (dialog.value.form.scope === 'course' && !dialog.value.form.courseId) {
      ElMessage.warning('请选择课程')
      return
    }
    
    dialog.value.loading = true
    try {
      const data = {
        title: dialog.value.form.title,
        content: dialog.value.form.content,
        priority: dialog.value.form.priority,
        courseId: dialog.value.form.scope === 'course' ? dialog.value.form.courseId : null
      }
      
      if (dialog.value.isEdit && dialog.value.form.id) {
        await updateAnnouncement(dialog.value.form.id, data)
        ElMessage.success('公告更新成功')
      } else {
        await createAnnouncement(data)
        ElMessage.success('公告发布成功')
      }
      
      dialog.value.visible = false
      loadAnnouncements()
    } catch (error) {
      console.error('保存公告失败:', error)
      ElMessage.error('保存公告失败')
    } finally {
      dialog.value.loading = false
    }
  })
}

const deleteAnnouncement = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除公告 "${row.title}" 吗？`,
      '确认删除',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteAnnouncementApi(row.id)
    ElMessage.success('公告已删除')
    loadAnnouncements()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除公告失败:', error)
      ElMessage.error('删除公告失败')
    }
  }
}

const getPriorityType = (priority: string) => {
  const types: Record<string, any> = {
    'low': 'info',
    'normal': 'warning',
    'high': 'danger'
  }
  return types[priority] || 'info'
}

const getPriorityLabel = (priority: string) => {
  const labels: Record<string, string> = {
    'low': '低',
    'normal': '普通',
    'high': '高'
  }
  return labels[priority] || priority
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

onMounted(() => {
  loadAnnouncements()
  loadCourses()
})
</script>

<style scoped>
.announcement-manager-page {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
