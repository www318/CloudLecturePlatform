<template>
  <div class="lecture-page">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle size="small" @click="router.back()" />
        <span class="lecture-name">{{ lectureTitle }}</span>
      </div>
      <div class="header-right">
        <el-button-group v-if="lectureVideos.length > 0">
          <el-button 
            :type="!showVideoPlayer ? 'primary' : 'default'" 
            size="small" 
            @click="showVideoPlayer = false"
          >
            <el-icon><Document /></el-icon> 讲义
          </el-button>
          <el-button 
            :type="showVideoPlayer ? 'primary' : 'default'" 
            size="small" 
            @click="showVideoPlayer = true"
          >
            <el-icon><VideoCamera /></el-icon> 视频
          </el-button>
        </el-button-group>
        <el-button :icon="Download" size="small" @click="downloadFile">下载讲义</el-button>
      </div>
    </div>

    <div class="page-content">
      <div class="preview-section">
        <div v-if="lectureFileUrl && !showVideoPlayer" class="preview-container">
          <DocumentViewer v-if="isPdfFile" :file-url="lectureFileUrl" :file-name="lectureFileName" />
          <OfficePreview v-else-if="isOfficeFile" :lecture-file-url="lectureFileUrl" :lecture-file-name="lectureFileName" />
          <div v-else-if="isImageFile" class="image-preview">
            <img :src="lectureFileUrl" :alt="lectureFileName" class="preview-image" @click="openFileInNewTab" />
          </div>
          <div v-else class="file-preview">
            <el-icon :size="64"><Document /></el-icon>
            <p>{{ lectureFileName || '文件' }}</p>
            <el-button type="primary" @click="downloadFile">下载文件</el-button>
          </div>
        </div>

        <div class="video-container" v-if="showVideoPlayer && lectureVideos.length > 0">
          <div class="video-wrapper">
            <video
              ref="videoPlayer"
              class="video-player"
              controls
              :src="currentVideoUrl"
            >
              您的浏览器不支持视频播放
            </video>
          </div>
          <div class="video-info">
            <el-icon><VideoCamera /></el-icon>
            <span>{{ currentVideoName }}</span>
          </div>
          <div class="video-playlist" v-if="lectureVideos.length > 1">
            <div 
              v-for="(video, index) in lectureVideos" 
              :key="index"
              class="playlist-item"
              :class="{ active: currentVideoIndex === index }"
              @click="selectVideo(index)"
            >
              <el-icon><VideoPlay /></el-icon>
              <span>{{ video.originalFilename || `视频${index + 1}` }}</span>
            </div>
          </div>
        </div>

        <div v-if="!lectureFileUrl && !showVideoPlayer" class="no-preview">
          <el-icon :size="64"><Document /></el-icon>
          <p>暂无文档预览</p>
        </div>

        <div v-if="showVideoPlayer && lectureVideos.length === 0" class="no-preview">
          <el-icon :size="64"><VideoCamera /></el-icon>
          <p>暂无可播放的视频</p>
        </div>
      </div>

      <div class="info-section">
        <div class="info-card">
          <div class="card-title">讲师</div>
          <div class="teacher-info" v-if="teacherName">
            <el-avatar :size="48" :src="teacherAvatarUrl" />
            <div class="teacher-detail">
              <div class="teacher-name">{{ teacherName }}</div>
              <div class="teacher-field" v-if="teacherField">{{ teacherField }}</div>
            </div>
          </div>
          <div v-else class="no-info">暂无讲师信息</div>
        </div>

        <div class="info-card">
          <div class="card-title">我的笔记 ({{ annotations.length }})</div>
          <div class="notes-list" v-if="annotations.length > 0">
            <div
              v-for="anno in annotations.slice(0, 5)"
              :key="anno.id"
              class="note-item"
            >
              <div class="note-page">第{{ anno.page }}页</div>
              <div class="note-content">{{ anno.content }}</div>
            </div>
          </div>
          <div v-else class="no-notes">
            <p>暂无笔记</p>
            <el-button type="primary" size="small" @click="annoDialogVisible = true">添加笔记</el-button>
          </div>
        </div>

        <div class="action-buttons">
          <el-button type="primary" @click="annoDialogVisible = true">添加笔记</el-button>
          <el-button @click="commentDialogVisible = true">发表评论</el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="annoDialogVisible" title="添加笔记" width="400px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="笔记内容">
          <el-input v-model="newAnnoContent" type="textarea" :rows="4" placeholder="记录你的学习心得..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="annoDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAnnotation">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="commentDialogVisible" title="发表评论" width="450px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="评分">
          <el-rate v-model="commentForm.rating" />
        </el-form-item>
        <el-form-item label="评论内容">
          <el-input v-model="commentForm.content" type="textarea" :rows="4" placeholder="分享你的学习体验..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="commentDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitComment">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as LectureAPI from '@/api/lecture'
import * as HistoryAPI from '@/api/history'
import DocumentViewer from './DocumentViewer.vue'
import OfficePreview from '@/components/OfficePreview.vue'
import { ArrowLeft, Download, Document, VideoCamera, VideoPlay } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const lectureId = route.params.id as string

const lectureTitle = ref('')
const teacherName = ref('')
const teacherAvatar = ref('')
const teacherField = ref('')
const lectureFileUrl = ref('')
const lectureFileName = ref('')
const lectureVideos = ref<{ videoUrl: string; videoType?: string; originalFilename?: string }[]>([])
const currentVideoIndex = ref(0)
const videoPlayer = ref<HTMLVideoElement | null>(null)
const showVideoPlayer = ref(false)

const annoDialogVisible = ref(false)
const newAnnoContent = ref('')
const commentDialogVisible = ref(false)
const commentForm = reactive({ content: '', rating: 5 })

interface Annotation {
  id: string
  page: number
  type: string
  content: string
  x: number
  y: number
}

const annotations = ref<Annotation[]>([])

const currentVideoUrl = computed(() => {
  return lectureVideos.value[currentVideoIndex.value]?.videoUrl || ''
})

const currentVideoName = computed(() => {
  const video = lectureVideos.value[currentVideoIndex.value]
  return video?.originalFilename || `视频${currentVideoIndex.value + 1}`
})

const selectVideo = (index: number) => {
  currentVideoIndex.value = index
}

const isPdfFile = computed(() => {
  const ext = lectureFileName.value?.toLowerCase().split('.').pop() || ''
  return ['pdf'].includes(ext)
})

const isOfficeFile = computed(() => {
  const ext = lectureFileName.value?.toLowerCase().split('.').pop() || ''
  return ['ppt', 'pptx', 'doc', 'docx', 'xls', 'xlsx'].includes(ext)
})

const isImageFile = computed(() => {
  const ext = lectureFileName.value?.toLowerCase().split('.').pop() || ''
  return ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp'].includes(ext)
})

const teacherAvatarUrl = computed(() => {
  if (teacherAvatar.value) return teacherAvatar.value
  return `https://api.dicebear.com/7.x/avataaars/svg?seed=${encodeURIComponent(teacherName.value)}`
})

onMounted(() => {
  fetchLectureInfo()
  fetchAnnotations()
  recordHistory()
})

async function recordHistory() {
  try {
    const numericId = parseInt(lectureId)
    if (!isNaN(numericId)) await HistoryAPI.addHistory(numericId)
  } catch (e) {
    console.error('Record history error:', e)
  }
}

async function fetchLectureInfo() {
  try {
    const res = await LectureAPI.getLectureById(parseInt(lectureId)) as any
    lectureTitle.value = res.name || ''
    teacherName.value = res.teacherName || ''
    teacherAvatar.value = res.teacherAvatar || ''
    teacherField.value = res.teacherField || ''
    lectureFileUrl.value = res.fileUrl || ''
    lectureFileName.value = res.originalFilename || (res.fileUrl ? res.fileUrl.split('/').pop() || '' : '')
    
    if (res.videos && Array.isArray(res.videos)) {
      lectureVideos.value = res.videos
      currentVideoIndex.value = 0
    } else if (res.videoUrl) {
      lectureVideos.value = [{ videoUrl: res.videoUrl, videoType: res.videoType, originalFilename: res.originalVideoFilename }]
    } else {
      lectureVideos.value = []
    }
  } catch (error) {
    console.error('Fetch lecture info error:', error)
  }
}

async function fetchAnnotations() {
  try {
    const res = await LectureAPI.getLectureAnnotations(lectureId) as any
    annotations.value = res?.data || []
  } catch (error) {
    console.error('Fetch annotations error:', error)
  }
}

function openFileInNewTab() {
  if (lectureFileUrl.value) {
    const url = lectureFileUrl.value
    const filename = lectureFileName.value || 'file'
    const separator = url.includes('?') ? '&' : '?'
    window.open(url + separator + 'name=' + encodeURIComponent(filename), '_blank')
  }
}

function downloadFile() {
  if (lectureFileUrl.value) {
    const filename = lectureFileName.value || 'download'
    const separator = lectureFileUrl.value.includes('?') ? '&' : '?'
    const downloadUrl = lectureFileUrl.value + separator + 'name=' + encodeURIComponent(filename)

    const link = document.createElement('a')
    link.href = downloadUrl
    link.download = filename
    link.target = '_blank'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
  }
}

async function saveAnnotation() {
  if (!newAnnoContent.value.trim()) {
    ElMessage.warning('请输入笔记内容')
    return
  }
  try {
    await LectureAPI.saveAnnotation(lectureId, { page: 1, type: '笔记', content: newAnnoContent.value, x: 0, y: 0 })
    ElMessage.success('笔记已保存')
    annoDialogVisible.value = false
    fetchAnnotations()
  } catch {
    ElMessage.error('保存失败')
  }
}

async function submitComment() {
  if (!commentForm.content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  try {
    await LectureAPI.addComment(lectureId, commentForm)
    ElMessage.success('评论已提交')
    commentDialogVisible.value = false
    commentForm.content = ''
    commentForm.rating = 5
  } catch {
    ElMessage.error('提交失败')
  }
}
</script>

<style scoped>
.lecture-page {
  min-height: 100vh;
  background: #f5f7fa;
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  padding: 16px 24px;
  border-radius: 12px;
  margin-bottom: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.lecture-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.header-right {
  display: flex;
  gap: 12px;
}

.page-content {
  display: flex;
  gap: 20px;
}

.preview-section {
  flex: 1;
}

.preview-container {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.info-section {
  width: 360px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.info-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}

.teacher-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.teacher-detail {
  flex: 1;
}

.teacher-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.teacher-field {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}

.no-info {
  color: #909399;
  text-align: center;
  padding: 20px 0;
}

.notes-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.note-item {
  background: #f5f7fa;
  padding: 12px;
  border-radius: 8px;
}

.note-page {
  font-size: 12px;
  color: #409EFF;
  font-weight: 600;
  margin-bottom: 6px;
}

.note-content {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

.no-notes {
  text-align: center;
  color: #909399;
  padding: 20px 0;
}

.action-buttons {
  display: flex;
  gap: 12px;
}

.action-buttons .el-button {
  flex: 1;
}

.video-container {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.video-wrapper {
  width: 100%;
  background: #000;
}

.video-player {
  width: 100%;
  max-height: 500px;
}

.video-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: #f5f7fa;
  font-size: 14px;
  color: #606266;
}

.video-playlist {
  border-top: 1px solid #ebeef5;
}

.playlist-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  cursor: pointer;
  transition: all 0.2s;
  border-bottom: 1px solid #f5f7fa;
}

.playlist-item:hover {
  background: #f5f7fa;
}

.playlist-item.active {
  background: #ecf5ff;
  color: #409EFF;
}

.no-preview {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
  background: #fff;
  border-radius: 12px;
  color: #909399;
  gap: 12px;
}

.image-preview {
  width: 100%;
  height: 600px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  padding: 20px;
  border-radius: 12px;
}

.preview-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  cursor: pointer;
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  transition: transform 0.2s;
}

.preview-image:hover {
  transform: scale(1.02);
}

.file-preview {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
  background: #fff;
  border-radius: 12px;
  color: #909399;
  gap: 12px;
}

.file-preview .el-icon {
  color: #409EFF;
}

.file-preview p {
  font-size: 16px;
  color: #303133;
}
</style>
