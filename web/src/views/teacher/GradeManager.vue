<template>
  <div class="grade-manager-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>成绩管理</span>
          <div class="header-actions">
            <el-select v-model="selectedCourse" placeholder="选择课程" clearable style="width: 200px">
              <el-option
                v-for="course in courses"
                :key="course.id"
                :label="course.name"
                :value="course.id"
              />
            </el-select>
            <el-button type="primary" @click="exportGrades">
              <el-icon><Download /></el-icon>
              导出成绩
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="grades" stripe v-loading="loading" v-if="selectedCourse">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="studentId" label="学号" width="100" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="homeworkTitle" label="作业名称" min-width="200" show-overflow-tooltip />
        <el-table-column label="成绩" width="120" sortable>
          <template #default="{ row }">
            <el-tag :type="getScoreType(row.score, row.maxScore)">
              {{ row.score }} / {{ row.maxScore }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="百分比" width="100" sortable>
          <template #default="{ row }">
            {{ Math.round((row.score / row.maxScore) * 100) }}%
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.score >= row.maxScore * 0.6 ? 'success' : 'danger'">
              {{ row.score >= row.maxScore * 0.6 ? '及格' : '不及格' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="gradedAt" label="批改时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.gradedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="editGrade(row)">修改</el-button>
            <el-button type="danger" link @click="deleteGrade(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else class="course-select-tip">
        <el-empty description="请先选择课程查看成绩">
          <el-select v-model="selectedCourse" placeholder="选择课程" style="width: 200px; margin-top: 20px">
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="course.name"
              :value="course.id"
            />
          </el-select>
        </el-empty>
      </div>
    </el-card>

    <!-- 修改成绩对话框 -->
    <el-dialog v-model="editDialog.visible" title="修改成绩" width="500px">
      <el-form :model="editDialog.form" label-width="100px">
        <el-form-item label="学生姓名">
          <el-input v-model="editDialog.form.studentName" disabled />
        </el-form-item>
        <el-form-item label="作业名称">
          <el-input v-model="editDialog.form.homeworkTitle" disabled />
        </el-form-item>
        <el-form-item label="成绩" required>
          <el-input-number 
            v-model="editDialog.form.score" 
            :min="0" 
            :max="editDialog.form.maxScore"
            style="width: 200px"
          />
          <span style="margin-left: 10px">/ {{ editDialog.form.maxScore }}</span>
        </el-form-item>
        <el-form-item label="评语">
          <el-input 
            v-model="editDialog.form.comment" 
            type="textarea" 
            :rows="3"
            placeholder="请输入评语（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmEdit" :loading="editDialog.loading">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { Download } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyCourses } from '@/api/teacher'
import { getCourseGrades, updateGrade, deleteGrade } from '@/api/grade'

const loading = ref(false)
const courses = ref<any[]>([])
const selectedCourse = ref<number | null>(null)
const grades = ref<any[]>([])

const editDialog = ref({
  visible: false,
  loading: false,
  form: {
    id: null as number | null,
    studentName: '',
    homeworkTitle: '',
    score: 0,
    maxScore: 100,
    comment: ''
  }
})

const loadCourses = async () => {
  try {
    const res = await getMyCourses()
    courses.value = res || []
  } catch (error) {
    console.error('加载课程失败:', error)
  }
}

const loadGrades = async () => {
  if (!selectedCourse.value) return
  
  loading.value = true
  try {
    const res = await getCourseGrades(selectedCourse.value)
    grades.value = res || []
  } catch (error) {
    console.error('加载成绩失败:', error)
    ElMessage.error('加载成绩失败')
  } finally {
    loading.value = false
  }
}

const getScoreType = (score: number, maxScore: number) => {
  const percentage = score / maxScore
  if (percentage >= 0.9) return 'success'
  if (percentage >= 0.6) return 'warning'
  return 'danger'
}

const editGrade = (row: any) => {
  editDialog.value.form = {
    id: row.id,
    studentName: row.studentName,
    homeworkTitle: row.homeworkTitle,
    score: row.score,
    maxScore: row.maxScore,
    comment: row.comment || ''
  }
  editDialog.value.visible = true
}

const confirmEdit = async () => {
  editDialog.value.loading = true
  try {
    await updateGrade(editDialog.value.form.id!, {
      score: editDialog.value.form.score,
      comment: editDialog.value.form.comment
    })
    ElMessage.success('成绩修改成功')
    editDialog.value.visible = false
    loadGrades()
  } catch (error) {
    console.error('修改成绩失败:', error)
    ElMessage.error('修改成绩失败')
  } finally {
    editDialog.value.loading = false
  }
}

const deleteGrade = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除 "${row.studentName}" 的 "${row.homeworkTitle}" 成绩吗？`,
      '确认删除',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteGrade(row.id)
    ElMessage.success('成绩已删除')
    loadGrades()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除成绩失败:', error)
      ElMessage.error('删除成绩失败')
    }
  }
}

const exportGrades = () => {
  if (!grades.value.length) {
    ElMessage.warning('暂无成绩数据可导出')
    return
  }
  
  // 简单的CSV导出
  const headers = ['学号', '姓名', '作业名称', '成绩', '满分', '百分比', '批改时间']
  const rows = grades.value.map(g => [
    g.studentId,
    g.studentName,
    g.homeworkTitle,
    g.score,
    g.maxScore,
    Math.round((g.score / g.maxScore) * 100) + '%',
    g.gradedAt
  ])
  
  const csvContent = [headers, ...rows].map(row => row.join(',')).join('\n')
  const blob = new Blob(['\ufeff' + csvContent], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `成绩表_${selectedCourse.value}_${new Date().toISOString().split('T')[0]}.csv`
  link.click()
  
  ElMessage.success('成绩导出成功')
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

watch(selectedCourse, () => {
  loadGrades()
})

onMounted(() => {
  loadCourses()
})
</script>

<style scoped>
.grade-manager-page {
  padding: 20px;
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

.course-select-tip {
  padding: 40px;
}
</style>
