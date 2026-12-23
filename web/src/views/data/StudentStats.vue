<template>
  <div class="stats-container">
    <div class="stats-header">
      <h2 class="title">学生学习统计</h2>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="fetchData">刷新</el-button>
      </div>
    </div>

    <div class="stats-layout">
      <div class="stats-sidebar">
        <div class="sidebar-search">
          <el-input v-model="searchQuery" placeholder="搜索学生..." :prefix-icon="Search" clearable />
        </div>
        <div class="list-header">
          <span>学生列表 ({{ filteredStudents.length }})</span>
        </div>
        <el-scrollbar class="student-list-scroll">
          <div
            v-for="s in filteredStudents"
            :key="s.id"
            class="student-item"
            :class="{ active: selectedStudent?.id === s.id }"
            @click="handleStudentChange(s)"
          >
            <el-avatar :size="36" src="https://api.dicebear.com/7.x/avataaars/svg?seed=Student" />
            <div class="student-info">
              <div class="name-row">
                <span class="name">{{ s.name }}</span>
              </div>
              <div class="meta-row">
                <span>平均分: {{ s.averageScore || 0 }}</span>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </div>

      <div class="stats-detail" v-loading="loadingDetail">
        <el-scrollbar v-if="selectedStudent">
          <div class="detail-content">
            <el-row :gutter="20">
              <el-col :span="6" v-for="card in detailStats" :key="card.label">
                <div class="data-mini-card">
                  <div class="card-icon" :style="{ color: card.color }">
                    <el-icon :size="20"><component :is="card.icon" /></el-icon>
                  </div>
                  <div class="card-info">
                    <div class="card-val">{{ card.value }}</div>
                    <div class="card-lab">{{ card.label }}</div>
                  </div>
                </div>
              </el-col>
            </el-row>

            <el-card shadow="never" class="mt-20" header="学生详情">
              <el-descriptions :column="2" border>
                <el-descriptions-item label="姓名">{{ selectedStudent.name }}</el-descriptions-item>
                <el-descriptions-item label="已选课程">{{ selectedStudent.enrolledCourses || 0 }}门</el-descriptions-item>
                <el-descriptions-item label="平均成绩">{{ selectedStudent.averageScore || 0 }}分</el-descriptions-item>
                <el-descriptions-item label="等级">LV.{{ selectedStudent.level || 1 }}</el-descriptions-item>
              </el-descriptions>
            </el-card>

            <el-card shadow="never" class="mt-20" header="成绩列表">
              <el-table :data="studentGrades" style="width: 100%" size="small">
                <el-table-column prop="homeworkTitle" label="作业" />
                <el-table-column prop="courseName" label="课程" />
                <el-table-column prop="score" label="成绩">
                  <template #default="{ row }">
                    <el-tag :type="row.score >= 60 ? 'success' : 'danger'">{{ row.score }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="comment" label="评语" />
              </el-table>
            </el-card>
          </div>
        </el-scrollbar>

        <div v-else class="empty-placeholder">
          <el-icon :size="80" color="#E4E7ED"><User /></el-icon>
          <h3>请选择一名学生查看详情</h3>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, markRaw } from 'vue'
import { Search, Refresh, User, Timer, View, Trophy } from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'

interface Grade {
  homeworkTitle: string;
  courseName: string;
  score: number;
  comment?: string;
}

interface Student {
  id: number;
  name: string;
  avatar?: string;
  averageScore?: number;
  enrolledCourses?: number;
  level?: number;
  grades?: Grade[];
}

const searchQuery = ref('')
const selectedStudent = ref<Student | null>(null)
const students = ref<Student[]>([])
const studentGrades = ref<Grade[]>([])

const filteredStudents = computed(() => {
  if (!searchQuery.value) return students.value
  const q = searchQuery.value.toLowerCase()
  return students.value.filter(s => s.name?.toLowerCase().includes(q))
})

const detailStats = computed(() => [
  { label: '已选课程', value: selectedStudent.value?.enrolledCourses || 0, icon: markRaw(View), color: '#409EFF' },
  { label: '平均成绩', value: selectedStudent.value?.averageScore || 0, icon: markRaw(Trophy), color: '#67C23A' },
  { label: '作业数', value: studentGrades.value.length, icon: markRaw(Timer), color: '#E6A23C' },
  { label: '等级', value: `LV.${selectedStudent.value?.level || 1}`, icon: markRaw(User), color: '#F56C6C' }
])

onMounted(async () => {
  await fetchData()
})

async function fetchData() {
  try {
    const res = await UserAPI.getStudentStats()
    students.value = (res as unknown as Student[]) || []
    if (students.value.length > 0 && students.value[0]) {
      handleStudentChange(students.value[0])
    }
  } catch (error) {
    console.error('获取学生数据失败:', error)
  }
}

const loadingDetail = ref(false)

async function handleStudentChange(student: Student) {
  selectedStudent.value = student
  try {
    loadingDetail.value = true
    // 💡 提示：在实际生产环境中，这里应当调用 API 获取该学生的详细成绩
    // 目前根据接口返回的 student 对象直接展示基础信息，成绩列表设为空或从 student.grades 中提取
    studentGrades.value = student.grades || []
  } finally {
    loadingDetail.value = false
  }
}
</script>

<style scoped>
.stats-container { height: calc(100vh - 120px); display: flex; flex-direction: column; }

.stats-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 0 20px 0;
}
.title { margin: 0; font-size: 20px; font-weight: 600; }

.stats-layout {
  flex: 1;
  display: flex;
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 12px;
  overflow: hidden;
}

.stats-sidebar { width: 280px; border-right: 1px solid #f0f0f0; display: flex; flex-direction: column; }
.sidebar-search { padding: 16px; border-bottom: 1px solid #f9f9f9; }
.list-header { padding: 12px 16px; font-size: 13px; color: #909399; }

.student-list-scroll { flex: 1; }

.student-item {
  padding: 12px 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  transition: all 0.2s;
  border-bottom: 1px solid #fcfcfc;
}

.student-item:hover { background: #f8f9fb; }
.student-item.active { background: #f0f7ff; }
.student-item.active::before {
  content: '';
  position: absolute;
  left: 0; top: 0; bottom: 0; width: 3px;
  background: #409EFF;
}

.student-info { flex: 1; min-width: 0; }
.name-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.name { font-weight: 600; font-size: 14px; }
.meta-row { display: flex; justify-content: space-between; font-size: 12px; color: #909399; }

.stats-detail { flex: 1; background: #fafafa; }
.detail-content { padding: 24px; }

.data-mini-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  border: 1px solid #f0f0f0;
}

.card-icon {
  width: 40px; height: 40px; border-radius: 8px;
  background: #f8f9fb; display: flex; align-items: center; justify-content: center;
}

.card-val { font-size: 18px; font-weight: bold; color: #262626; }
.card-lab { font-size: 12px; color: #8c8c8c; }

.empty-placeholder {
  height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #bfbfbf;
}
.empty-placeholder h3 { margin: 16px 0 0 0; color: #595959; }

.mt-20 { margin-top: 20px; }
</style>
