<template>
  <div class="medal-page">
    <el-card class="stats-card">
      <template #header>
        <div class="card-header">
          <span>我的勋章</span>
          <el-button type="primary" @click="checkAchievements" :loading="checking">
            <el-icon><Refresh /></el-icon>
            检查成就
          </el-button>
        </div>
      </template>
      
      <div class="stats-overview">
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalMedals || 0 }}</div>
          <div class="stat-label">总勋章数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.homeworkMedals || 0 }}</div>
          <div class="stat-label">作业勋章</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.lectureMedals || 0 }}</div>
          <div class="stat-label">讲义勋章</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.studyMedals || 0 }}</div>
          <div class="stat-label">学习勋章</div>
        </div>
      </div>
    </el-card>

    <el-card class="medals-card">
      <template #header>
        <div class="card-header">
          <span>勋章列表</span>
          <el-radio-group v-model="filterType" size="small">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="homework">作业</el-radio-button>
            <el-radio-button label="lecture">讲义</el-radio-button>
            <el-radio-button label="study">学习</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="5" animated />
      </div>

      <div v-else-if="filteredMedals.length === 0" class="empty-container">
        <el-empty description="暂无勋章">
          <template #description>
            <p>暂无勋章，快去完成任务获得勋章吧！</p>
            <p class="hint">提示：完成作业、上传讲义、学习课程都可以获得勋章</p>
          </template>
        </el-empty>
      </div>

      <div v-else class="medals-grid">
        <div 
          v-for="medal in filteredMedals" 
          :key="medal.id" 
          class="medal-item"
          :class="`type-${medal.type}`"
        >
          <div class="medal-icon">{{ medal.icon || '🏆' }}</div>
          <div class="medal-info">
            <div class="medal-name">{{ medal.name }}</div>
            <div class="medal-description">{{ medal.description }}</div>
            <div class="medal-time">获得于 {{ formatTime(medal.createdAt) }}</div>
          </div>
          <el-tag size="small" :type="getTypeTagType(medal.type)">
            {{ getTypeLabel(medal.type) }}
          </el-tag>
        </div>
      </div>
    </el-card>

    <!-- 成就达成提示 -->
    <el-dialog v-model="achievementDialog.visible" title="恭喜获得新勋章！" width="400px" center>
      <div class="achievement-dialog-content">
        <div class="achievement-icon">{{ achievementDialog.medal?.icon || '🏆' }}</div>
        <div class="achievement-name">{{ achievementDialog.medal?.name }}</div>
        <div class="achievement-description">{{ achievementDialog.medal?.description }}</div>
      </div>
      <template #footer>
        <el-button type="primary" @click="achievementDialog.visible = false">太棒了！</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getMyMedals, getMyMedalStats, checkAchievements, getMyMedalsByType } from '@/api/medal'
import { getMyProgress } from '@/api/student'

const loading = ref(false)
const checking = ref(false)
const medals = ref<any[]>([])
const stats = ref<any>({})
const filterType = ref('')
const progress = ref<any>({})

const achievementDialog = ref({
  visible: false,
  medal: null as any
})

const filteredMedals = computed(() => {
  if (!filterType.value) return medals.value
  return medals.value.filter(m => m.type === filterType.value)
})

const loadData = async () => {
  loading.value = true
  try {
    const [medalsRes, statsRes] = await Promise.all([
      getMyMedals(),
      getMyMedalStats()
    ])
    medals.value = medalsRes || []
    stats.value = statsRes || {}
  } catch (error) {
    console.error('加载勋章数据失败:', error)
    ElMessage.error('加载勋章数据失败')
  } finally {
    loading.value = false
  }
}

const loadProgress = async () => {
  try {
    const res = await getMyProgress()
    progress.value = res || {}
  } catch (error) {
    console.error('加载学习进度失败:', error)
  }
}

const checkAchievements = async () => {
  checking.value = true
  try {
    // 加载最新的进度数据
    await loadProgress()
    
    // 这里假设我们可以通过其他API获取作业和讲义数量
    // 简化起见，使用0作为默认值
    const res = await checkAchievements({
      completedHomeworks: progress.value.completedCourses || 0,
      submittedLectures: 0, // 需要额外的API获取
      studyHours: progress.value.studyHours || 0
    })
    
    ElMessage.success('成就检查完成！')
    
    // 刷新勋章列表
    await loadData()
  } catch (error) {
    console.error('检查成就失败:', error)
    ElMessage.error('检查成就失败')
  } finally {
    checking.value = false
  }
}

const formatTime = (time: string) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleDateString('zh-CN')
}

const getTypeLabel = (type: string) => {
  const labels: Record<string, string> = {
    'homework': '作业',
    'lecture': '讲义',
    'study': '学习',
    'achievement': '成就'
  }
  return labels[type] || '其他'
}

const getTypeTagType = (type: string) => {
  const types: Record<string, any> = {
    'homework': 'success',
    'lecture': 'warning',
    'study': 'primary',
    'achievement': 'danger'
  }
  return types[type] || 'info'
}

onMounted(() => {
  loadData()
  loadProgress()
})
</script>

<style scoped>
.medal-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.stats-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stats-overview {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  padding: 20px 0;
}

.stat-item {
  text-align: center;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  color: white;
}

.stat-value {
  font-size: 36px;
  font-weight: bold;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

.medals-card {
  min-height: 400px;
}

.loading-container {
  padding: 40px;
}

.empty-container {
  padding: 60px 20px;
  text-align: center;
}

.hint {
  color: #909399;
  font-size: 13px;
  margin-top: 10px;
}

.medals-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
  padding: 10px;
}

.medal-item {
  display: flex;
  align-items: center;
  padding: 16px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fff;
  transition: all 0.3s;
}

.medal-item:hover {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.medal-icon {
  font-size: 48px;
  margin-right: 16px;
  flex-shrink: 0;
}

.medal-info {
  flex: 1;
  min-width: 0;
}

.medal-name {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
}

.medal-description {
  font-size: 13px;
  color: #606266;
  margin-bottom: 4px;
}

.medal-time {
  font-size: 12px;
  color: #909399;
}

/* 勋章类型样式 */
.type-homework {
  border-left: 4px solid #67c23a;
}

.type-lecture {
  border-left: 4px solid #e6a23c;
}

.type-study {
  border-left: 4px solid #409eff;
}

.type-achievement {
  border-left: 4px solid #f56c6c;
}

/* 成就对话框样式 */
.achievement-dialog-content {
  text-align: center;
  padding: 20px;
}

.achievement-icon {
  font-size: 80px;
  margin-bottom: 20px;
}

.achievement-name {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 10px;
}

.achievement-description {
  font-size: 14px;
  color: #606266;
}

@media (max-width: 768px) {
  .stats-overview {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .medals-grid {
    grid-template-columns: 1fr;
  }
}
</style>
