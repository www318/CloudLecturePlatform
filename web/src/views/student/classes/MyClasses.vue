<template>
  <div class="my-classes-page">
    <div class="page-header">
      <h1 class="page-title">我的班级</h1>
      <p class="page-subtitle">查看您所在的班级信息和课程资料</p>
      <div class="header-actions" v-if="totalLectures > 0">
        <el-button type="primary" :icon="Collection" @click="goToAllLectures">
          查看全部讲义 ({{ totalLectures }})
        </el-button>
      </div>
    </div>

    <div class="classes-grid" v-loading="loading">
      <div v-if="classes.length === 0 && !loading" class="empty-state">
        <el-icon :size="64" color="#909399"><School /></el-icon>
        <p>您还没有加入任何班级</p>
      </div>

      <el-card
        v-for="cls in classes"
        :key="cls.id"
        class="class-card"
        shadow="hover"
      >
        <div class="class-header">
          <div class="class-avatar">
            <el-icon :size="32"><School /></el-icon>
          </div>
          <div class="class-info">
            <h3 class="class-name">{{ cls.name }}</h3>
            <el-tag :type="cls.status === 'active' ? 'success' : 'info'" size="small">
              {{ cls.status === 'active' ? '进行中' : '已结束' }}
            </el-tag>
          </div>
        </div>

        <div class="class-details">
          <div class="detail-item">
            <span class="label">班级人数</span>
            <span class="value">{{ cls.studentCount || 0 }} 人</span>
          </div>
          <div class="detail-item">
            <span class="label">授课老师</span>
            <span class="value">{{ cls.teacherName || '未分配' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">加入时间</span>
            <span class="value">{{ formatTime(cls.joinedAt) }}</span>
          </div>
        </div>

        <div class="course-info" v-if="cls.courseName">
          <div class="section-title">
            <el-icon><Reading /></el-icon>
            <span>课程：{{ cls.courseName }}</span>
          </div>
          <p class="course-desc" v-if="cls.courseDescription">{{ cls.courseDescription }}</p>
        </div>

        <el-tabs v-if="(cls.lectures && cls.lectures.length > 0) || (cls.videos && cls.videos.length > 0)" class="class-materials-tabs">
          <el-tab-pane label="讲义" v-if="cls.lectures && cls.lectures.length > 0">
            <div class="materials-section">
              <div class="material-list">
                <div 
                  v-for="(lecture, idx) in cls.lectures" 
                  :key="idx" 
                  class="material-item"
                  @click="openLecture(lecture, cls)"
                >
                  <el-icon><Document /></el-icon>
                  <span class="material-name">{{ lecture.title || lecture.name || `讲义${idx + 1}` }}</span>
                  <el-tag size="small" type="info">{{ lecture.type || '文档' }}</el-tag>
                </div>
              </div>
            </div>
          </el-tab-pane>
          
          <el-tab-pane label="视频" v-if="cls.videos && cls.videos.length > 0">
            <div class="materials-section">
              <div class="material-list">
                <div 
                  v-for="(video, idx) in cls.videos" 
                  :key="idx" 
                  class="material-item"
                  @click="openVideo(video)"
                >
                  <el-icon><VideoCamera /></el-icon>
                  <span class="material-name">{{ video.title || video.name || `视频${idx + 1}` }}</span>
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>

        <div class="no-materials" v-else>
          <el-empty description="暂无课程资料" :image-size="60" />
        </div>

        <div class="class-description" v-if="cls.description">
          {{ cls.description }}
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { School, Reading, Document, VideoCamera, Collection } from '@element-plus/icons-vue'
import { getMyClasses, recordDownload } from '@/api/student'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const classes = ref<any[]>([])

const totalLectures = computed(() => {
  return classes.value.reduce((sum, cls) => {
    return sum + (cls.lectures?.length || 0)
  }, 0)
})

const loadClasses = async () => {
  loading.value = true
  try {
    const res: any = await getMyClasses()
    classes.value = res?.data || res || []
  } catch (error) {
    console.error('获取班级信息失败:', error)
    ElMessage.error('获取班级信息失败')
  } finally {
    loading.value = false
  }
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return time.split('T')[0]
}

const goToAllLectures = () => {
  router.push('/student/classes/lectures')
}

const openLecture = async (lecture: any, cls: any) => {
  if (lecture.id || lecture.url) {
    try {
      await recordDownload({
        fileType: 'lecture',
        fileId: lecture.id || 1,
        fileName: lecture.title || lecture.name || '讲义',
        fileUrl: lecture.url || ''
      })
    } catch (e) {
      console.log('记录下载失败', e)
    }
    
    if (lecture.id) {
      window.open(`/student/lectures/preview/${lecture.id}`, '_blank')
    } else if (lecture.url) {
      window.open(lecture.url, '_blank')
    }
  } else {
    ElMessage.info('讲义链接不可用')
  }
}

const openVideo = (video: any) => {
  if (video.url || video.videoUrl) {
    ElMessage.info('视频播放功能开发中')
  } else {
    ElMessage.info('视频链接不可用')
  }
}

onMounted(() => {
  loadClasses()
})
</script>

<style scoped>
.my-classes-page {
  padding: 24px;
}

.page-header {
  margin-bottom: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px;
}

.page-subtitle {
  color: #909399;
  margin: 0;
}

.classes-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 20px;
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

.empty-state p {
  margin-top: 16px;
  font-size: 16px;
}

.class-card {
  border-radius: 12px;
}

.class-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.class-avatar {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.class-info {
  flex: 1;
}

.class-name {
  margin: 0 0 8px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.class-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 16px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.detail-item {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
}

.detail-item .label {
  color: #909399;
}

.detail-item .value {
  color: #303133;
  font-weight: 500;
}

.course-info {
  padding: 12px;
  background: #f0f9eb;
  border-radius: 8px;
  margin-bottom: 12px;
}

.course-info .section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #67c23a;
  font-weight: 500;
  margin-bottom: 8px;
}

.course-desc {
  color: #606266;
  font-size: 13px;
  margin: 0;
}

.class-materials-tabs {
  margin-top: 12px;
}

.materials-section {
  padding: 8px 0;
}

.material-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.material-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 13px;
  color: #606266;
}

.material-item:hover {
  background: #ecf5ff;
  color: #409eff;
}

.material-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.no-materials {
  padding: 20px 0;
}

.class-description {
  color: #606266;
  font-size: 14px;
  line-height: 1.6;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}
</style>
