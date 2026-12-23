<template>
  <div class="course-detail-page">
    <div class="page-header">
      <el-button link @click="goBack" class="back-btn">
        <el-icon><ArrowLeft /></el-icon>
        返回课程列表
      </el-button>
    </div>

    <div class="course-info-card" v-loading="loading">
      <div class="course-header">
        <div class="course-avatar">
          <el-icon :size="40"><Reading /></el-icon>
        </div>
        <div class="course-info">
          <h1 class="course-title">{{ courseInfo.name || courseInfo.courseName }}</h1>
          <div class="course-meta">
            <span class="meta-item">
              <el-icon><User /></el-icon>
              {{ courseInfo.teacherName || '未知教师' }}
            </span>
            <span class="meta-item">
              <el-icon><Clock /></el-icon>
              加入时间: {{ formatDate(courseInfo.enrolledAt) }}
            </span>
            <el-tag :type="courseInfo.status === 'active' ? 'success' : 'info'">
              {{ courseInfo.status === 'active' ? '学习中' : '已完成' }}
            </el-tag>
          </div>
        </div>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="content-tabs">
      <el-tab-pane label="讲义资料" name="lectures">
        <div class="lectures-list" v-loading="loadingLectures">
          <div v-if="lectures.length === 0" class="empty-tip">
            <el-icon :size="48" color="#909399"><Document /></el-icon>
            <p>暂无讲义资料</p>
          </div>
          <el-card
            v-for="lecture in lectures"
            :key="lecture.id"
            class="lecture-card"
            shadow="hover"
            @click="viewLecture(lecture)"
          >
            <div class="lecture-item">
              <div class="lecture-icon">
                <el-icon :size="24"><Document /></el-icon>
              </div>
              <div class="lecture-info">
                <h3 class="lecture-title">{{ lecture.title }}</h3>
                <p class="lecture-desc">{{ lecture.content || '暂无描述' }}</p>
              </div>
              <div class="lecture-action">
                <el-button type="primary" size="small">开始学习</el-button>
              </div>
            </div>
          </el-card>
        </div>
      </el-tab-pane>

      <el-tab-pane label="作业" name="homework">
        <div class="homework-list" v-loading="loadingHomework">
          <div v-if="homeworks.length === 0" class="empty-tip">
            <el-icon :size="48" color="#909399"><Notebook /></el-icon>
            <p>暂无作业</p>
          </div>
          <el-card
            v-for="hw in homeworks"
            :key="hw.id"
            class="homework-card"
            shadow="hover"
            @click="viewHomework(hw)"
          >
            <div class="homework-item">
              <div class="homework-info">
                <h3 class="homework-title">{{ hw.title }}</h3>
                <p class="homework-desc">{{ hw.description }}</p>
                <div class="homework-meta">
                  <span class="deadline">
                    <el-icon><Clock /></el-icon>
                    截止: {{ formatDate(hw.deadline) }}
                  </span>
                  <span class="max-score">满分: {{ hw.maxScore }}分</span>
                </div>
              </div>
              <div class="homework-status">
                <el-tag v-if="hw.submissionStatus === 'submitted'" type="success" size="small">
                  已提交
                </el-tag>
                <el-tag v-else-if="hw.submissionStatus === 'graded'" type="warning" size="small">
                  已批改
                </el-tag>
                <el-tag v-else type="danger" size="small">
                  未提交
                </el-tag>
                <div v-if="hw.score !== null" class="score-display">
                  成绩: <span class="score">{{ hw.score }}</span>分
                </div>
              </div>
            </div>
          </el-card>
        </div>
      </el-tab-pane>

      <el-tab-pane label="成绩" name="grades">
        <div class="grades-list" v-loading="loadingGrades">
          <div v-if="grades.length === 0" class="empty-tip">
            <el-icon :size="48" color="#909399"><DataAnalysis /></el-icon>
            <p>暂无成绩记录</p>
          </div>
          <el-table v-else :data="grades" stripe>
            <el-table-column prop="homeworkTitle" label="作业" min-width="200" />
            <el-table-column prop="score" label="成绩" width="100">
              <template #default="{ row }">
                <span :class="getScoreClass(row.score)">{{ row.score !== null ? row.score + '分' : '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="comment" label="评语" min-width="200" />
            <el-table-column prop="gradedAt" label="批改时间" width="180">
              <template #default="{ row }">
                {{ formatDate(row.gradedAt) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Reading, User, Clock, Document, Notebook, DataAnalysis } from '@element-plus/icons-vue'
import { getMyCourses, getMyHomework } from '@/api/student'
import { getCourseLectures, getLectureById } from '@/api/lecture'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const loadingLectures = ref(false)
const loadingHomework = ref(false)
const loadingGrades = ref(false)
const activeTab = ref('lectures')

const courseId = computed(() => Number(route.params.id))
const courseInfo = ref<any>({})
const lectures = ref<any[]>([])
const homeworks = ref<any[]>([])
const grades = ref<any[]>([])

const goBack = () => {
  router.push('/student/courses')
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return date.split('T')[0]
}

const loadCourseInfo = async () => {
  loading.value = true
  try {
    const res = await getMyCourses()
    const courses = (res as any).data || []
    courseInfo.value = courses.find((c: any) => c.courseId === courseId.value || c.id === courseId.value) || {}
  } catch (error) {
    console.error('加载课程信息失败:', error)
  } finally {
    loading.value = false
  }
}

const loadLectures = async () => {
  loadingLectures.value = true
  try {
    const res = await getCourseLectures(courseId.value)
    lectures.value = (res as any).data || []
  } catch (error) {
    console.error('加载讲义失败:', error)
  } finally {
    loadingLectures.value = false
  }
}

const loadHomework = async () => {
  loadingHomework.value = true
  try {
    const res = await getMyHomework()
    const allHomework = ((res as any).data || {}).list || []
    // 过滤当前课程的作业
    const filtered = allHomework.filter((hw: any) => {
      // 需要根据课程ID过滤，这里简化处理
      return true
    })
    
    // 获取课程的所有作业
    const res2 = await fetch(`/api/homework/course/${courseId.value}`).then(r => r.json())
    const courseHomeworks = res2.data || []
    
    homeworks.value = courseHomeworks.map((hw: any) => {
      const submission = allHomework.find((s: any) => s.homeworkId === hw.id)
      return {
        ...hw,
        submissionStatus: submission?.status || null,
        score: submission?.score,
        submissionId: submission?.id
      }
    })
  } catch (error) {
    console.error('加载作业失败:', error)
  } finally {
    loadingHomework.value = false
  }
}

const loadGrades = async () => {
  loadingGrades.value = true
  try {
    const res = await getMyHomework()
    const allHomework = ((res as any).data || {}).list || []
    // 筛选已批改的作业
    grades.value = allHomework
      .filter((hw: any) => hw.status === 'graded' || hw.score !== null)
      .map((hw: any) => ({
        homeworkTitle: hw.homeworkTitle,
        score: hw.score,
        comment: hw.comment,
        gradedAt: hw.gradedAt
      }))
  } catch (error) {
    console.error('加载成绩失败:', error)
  } finally {
    loadingGrades.value = false
  }
}

const viewLecture = (lecture: any) => {
  router.push(`/student/lectures/${lecture.id}`)
}

const viewHomework = (homework: any) => {
  if (homework.submissionId) {
    router.push(`/student/homework/${homework.submissionId}`)
  } else {
    router.push(`/student/homework?id=${homework.id}`)
  }
}

const getScoreClass = (score: number) => {
  if (score === null) return ''
  if (score >= 90) return 'score-excellent'
  if (score >= 60) return 'score-good'
  return 'score-poor'
}

onMounted(() => {
  loadCourseInfo()
  loadLectures()
  loadHomework()
  loadGrades()
})
</script>

<style scoped>
.course-detail-page {
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #409eff;
}

.course-info-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  padding: 24px;
  margin-bottom: 20px;
}

.course-header {
  display: flex;
  gap: 20px;
}

.course-avatar {
  width: 80px;
  height: 80px;
  background: rgba(255,255,255,0.2);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.course-info {
  flex: 1;
  color: white;
}

.course-title {
  margin: 0 0 12px;
  font-size: 24px;
}

.course-meta {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  opacity: 0.9;
}

.content-tabs {
  background: white;
  border-radius: 12px;
  padding: 20px;
}

.empty-tip {
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

.empty-tip p {
  margin-top: 16px;
}

.lecture-card, .homework-card {
  margin-bottom: 12px;
  cursor: pointer;
}

.lecture-item, .homework-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.lecture-icon {
  width: 48px;
  height: 48px;
  background: #f0f2f5;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #409eff;
}

.lecture-info, .homework-info {
  flex: 1;
}

.lecture-title, .homework-title {
  margin: 0 0 8px;
  font-size: 16px;
  color: #303133;
}

.lecture-desc, .homework-desc {
  margin: 0;
  color: #909399;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 400px;
}

.homework-meta {
  display: flex;
  gap: 16px;
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
}

.deadline, .max-score {
  display: flex;
  align-items: center;
  gap: 4px;
}

.homework-status {
  text-align: right;
}

.score-display {
  margin-top: 8px;
  font-size: 14px;
}

.score {
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
}

.score-excellent { color: #67c23a; }
.score-good { color: #e6a23c; }
.score-poor { color: #f56c6c; }
</style>
