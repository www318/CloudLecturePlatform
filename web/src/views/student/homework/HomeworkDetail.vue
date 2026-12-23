<template>
  <div class="homework-detail-page">
    <div class="page-header">
      <div class="header-content">
        <el-button type="primary" plain @click="goBack" class="back-btn">
          <el-icon><ArrowLeft /></el-icon>
          返回作业列表
        </el-button>
        <h1 class="page-title">作业详情</h1>
      </div>
    </div>

    <div v-if="homework" class="homework-detail-content">
      <!-- 作业详情容器 -->
      <div class="homework-detail-container">
        <!-- 作业基本信息 -->
        <div class="detail-header">
          <div class="detail-title-section">
            <h2 class="detail-title">{{ homework.title }}</h2>
            <el-tag :type="getStatusType(homework.status)" size="small" class="status-badge">
              {{ getStatusLabel(homework.status) }}
            </el-tag>
          </div>
          <div class="detail-meta">
            <div class="meta-item">
              <el-icon class="meta-icon"><Document /></el-icon>
              <span>{{ homework.courseName }}</span>
            </div>
            <div class="meta-item">
              <el-icon class="meta-icon"><Timer /></el-icon>
              <span>{{ formatDate(homework.deadline) }} 截止</span>
            </div>
          </div>
        </div>

        <!-- 任务要求 -->
        <div class="detail-subsection">
          <div class="section-header">
            <el-icon class="section-icon"><Document /></el-icon>
            <h3 class="section-title">任务要求</h3>
          </div>
          <div class="detail-content-box">
            {{ homework.description || '暂无描述' }}
          </div>
        </div>

        <!-- 老师上传的参考图片 -->
        <div v-if="homework.teacherImageUrls || homework.imageUrls" class="detail-subsection">
          <div class="section-header">
            <el-icon class="section-icon"><Picture /></el-icon>
            <h3 class="section-title">参考图片</h3>
          </div>
          <div class="detail-content-box">
            <div class="teacher-images">
              <div
                v-for="(url, index) in (homework.teacherImageUrls || homework.imageUrls || '').split(',').filter((u: string) => u.trim())"
                :key="index"
                class="teacher-image-item"
              >
                <el-image :src="url" fit="cover" class="teacher-image" :preview-src-list="(homework.teacherImageUrls || homework.imageUrls || '').split(',')" />
              </div>
            </div>
          </div>
        </div>

          <!-- 老师上传的参考附件 -->
        <div v-if="homework.teacherAttachmentUrls || homework.attachmentUrls" class="detail-subsection">
          <div class="section-header">
            <el-icon class="section-icon"><Upload /></el-icon>
            <h3 class="section-title">参考附件</h3>
          </div>
          <div class="detail-content-box">
            <div class="teacher-attachments">
              <div
                v-for="(url, index) in (homework.teacherAttachmentUrls || homework.attachmentUrls || '').split(',').filter((u: string) => u.trim())"
                :key="index"
                class="teacher-attachment-item"
              >
                <template v-if="isVideo(url)">
                  <div class="video-container">
                    <video :src="url" controls class="video-player">
                      您的浏览器不支持视频播放
                    </video>
                  </div>
                  <span class="attachment-name">{{ getOriginalFileName(homework.teacherAttachmentUrls || homework.attachmentUrls, homework.teacherAttachmentOriginalNames || homework.attachmentOriginalNames, index) || getFileName(url) }}</span>
                  <el-link type="primary" :href="url" target="_blank" class="attachment-link">
                    <el-icon><Download /></el-icon> 下载
                  </el-link>
                </template>
                <template v-else>
                  <el-icon class="attachment-icon"><Document /></el-icon>
                  <span class="attachment-name">{{ getOriginalFileName(homework.teacherAttachmentUrls || homework.attachmentUrls, homework.teacherAttachmentOriginalNames || homework.attachmentOriginalNames, index) || getFileName(url) }}</span>
                  <el-link type="primary" :href="url + (getOriginalFileName(homework.teacherAttachmentUrls || homework.attachmentUrls, homework.teacherAttachmentOriginalNames || homework.attachmentOriginalNames, index) ? '?name=' + encodeURIComponent(getOriginalFileName(homework.teacherAttachmentUrls || homework.attachmentUrls, homework.teacherAttachmentOriginalNames || homework.attachmentOriginalNames, index)!) : '')" target="_blank" class="attachment-link">
                    <el-icon><Download /></el-icon> 下载
                  </el-link>
                </template>
              </div>
            </div>
          </div>
        </div>

        <!-- 我的提交 -->
        <div class="detail-subsection">
          <div class="section-header">
            <el-icon class="section-icon"><Edit /></el-icon>
            <h3 class="section-title">我的提交</h3>
          </div>
          <div class="detail-content-box submission">
            {{ homework.submissionContent || '未填写内容' }}
          </div>

          <!-- 显示已提交的图片 -->
          <div v-if="homework.imageUrls" class="submitted-images">
            <div
              v-for="(url, index) in homework.imageUrls.split(',').filter((u: string) => u.trim())"
              :key="index"
              class="submitted-image-item"
            >
              <el-image :src="url" fit="cover" class="submitted-image" :preview-src-list="homework.imageUrls.split(',')" />
            </div>
          </div>

          <!-- 显示已提交的附件 -->
          <div v-if="homework.attachmentUrls" class="submitted-attachments">
            <div
              v-for="(url, index) in homework.attachmentUrls.split(',').filter((u: string) => u.trim())"
              :key="index"
              class="submitted-attachment-item"
            >
              <template v-if="isVideo(url)">
                <div class="video-container">
                  <video :src="url" controls class="video-player">
                    您的浏览器不支持视频播放
                  </video>
                </div>
                <span class="attachment-name">{{ getOriginalFileName(homework.attachmentUrls, homework.originalAttachmentNames, index) || getFileName(url) }}</span>
                <el-link type="primary" :href="url" target="_blank" class="attachment-link">
                  <el-icon><Download /></el-icon> 下载
                </el-link>
              </template>
              <template v-else>
                <el-icon class="attachment-icon"><Document /></el-icon>
                <span class="attachment-name">{{ getOriginalFileName(homework.attachmentUrls, homework.originalAttachmentNames, index) || getFileName(url) }}</span>
                <el-link type="primary" :href="url" target="_blank" class="attachment-link">
                  <el-icon><Download /></el-icon> 下载
                </el-link>
              </template>
            </div>
          </div>

          <div v-if="homework.fileUrl && !homework.attachmentUrls" class="attachment-section">
            <el-link type="primary" :href="homework.fileUrl" target="_blank" class="attachment-link">
              <el-icon><Link /></el-icon> 查看附件
            </el-link>
          </div>
        </div>

        <!-- 导师评价 -->
        <template v-if="homework.status === 'graded'">
          <div class="detail-subsection evaluation-subsection">
            <div class="section-header">
              <el-icon class="section-icon"><Star /></el-icon>
              <h3 class="section-title">导师评价</h3>
            </div>
            <div class="evaluation-content">
              <div class="score-section">
                <div 
                  class="score-circle" 
                  :style="{
                    background: `linear-gradient(135deg, ${getScoreColor(homework.score || 0)}, ${getScoreColor(homework.score || 0)}99)`
                  }"
                >
                  <span class="score-number">{{ homework.score }}</span>
                  <span class="score-label">分</span>
                </div>
                <div class="score-info">
                  <div 
                    class="score-grade" 
                    :style="{
                      color: getScoreColor(homework.score || 0)
                    }"
                  >
                    {{ getGradeLevel(homework.score || 0) }}
                  </div>
                  <div class="score-desc">{{ getGradeDescription(homework.score || 0) }}</div>
                </div>
              </div>
              <div class="comment-section">
                <h4>评价内容</h4>
                <div class="comment-content-box">
                  {{ homework.comment || '导师觉得你的表现很棒！' }}
                </div>
              </div>
            </div>
          </div>
        </template>

        <!-- 提交状态信息 -->
        <div class="detail-subsection status-info-subsection">
          <div class="section-header">
            <el-icon class="section-icon"><InfoFilled /></el-icon>
            <h3 class="section-title">状态信息</h3>
          </div>
          <div class="status-info-grid">
            <div class="status-info-item">
              <span class="info-label">当前状态</span>
              <span class="info-value">{{ getStatusLabel(homework.status) }}</span>
            </div>
            <div class="status-info-item">
              <span class="info-label">截止时间</span>
              <span class="info-value">{{ formatDate(homework.deadline) }}</span>
            </div>
            <div class="status-info-item">
              <span class="info-label">是否激活</span>
              <span class="info-value">{{ homework.isActive ? '是' : '否' }}</span>
            </div>
            <div class="status-info-item">
              <span class="info-label">是否截止</span>
              <span class="info-value">{{ isExpired(homework) ? '是' : '否' }}</span>
            </div>
          </div>
        </div>

        <!-- 重新提交功能 - 仅限已提交但未批改的作业 -->
        <div class="detail-subsection resubmit-subsection" v-if="homework.status === 'submitted'">
          <div class="section-header">
            <el-icon class="section-icon"><Refresh /></el-icon>
            <h3 class="section-title">重新提交</h3>
          </div>
          <div class="resubmit-content">
            <p class="resubmit-hint">如果需要修改作业内容，可以在此重新提交</p>
            <el-button type="primary" @click="openResubmitDialog(homework)">
              <el-icon><Edit /></el-icon> 重新提交
            </el-button>
          </div>
        </div>

        <!-- 已批改提示 -->
        <div class="detail-subsection resubmit-subsection" v-if="homework.status === 'graded'" style="border-left-color: #67C23A;">
          <div class="section-header">
            <el-icon class="section-icon" style="color: #67C23A;"><Check /></el-icon>
            <h3 class="section-title" style="color: #67C23A;">作业已批改</h3>
          </div>
          <div class="resubmit-content">
            <p class="resubmit-hint" style="color: #67C23A;">您的作业已批改完成，无法重新提交。如有疑问，请联系老师。</p>
          </div>
        </div>

        <!-- 已批改显示评分信息 -->
        <div class="detail-subsection graded-subsection" v-if="homework.status === 'graded'">
          <div class="section-header">
            <el-icon class="section-icon"><Check /></el-icon>
            <h3 class="section-title">评分信息</h3>
          </div>
          <div class="graded-content">
            <div class="graded-score">
              <span class="score-label">得分：</span>
              <span class="score-value">{{ homework.score }} 分</span>
            </div>
            <div class="graded-comment" v-if="homework.comment">
              <span class="comment-label">评语：</span>
              <span class="comment-value">{{ homework.comment }}</span>
            </div>
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <el-button 
            type="success" 
            v-if="homework.status === 'pending' && !isExpired(homework)"
            @click="openSubmitDialog(homework)"
          >
            <el-icon><Edit /></el-icon> 提交作业
          </el-button>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-else class="loading-state">
      <el-skeleton :rows="10" animated />
    </div>

    <!-- 提交作业对话框 -->
    <el-dialog v-model="submitVisible" :title="`提交作业：${homework?.title}`" width="500px" class="homework-submit-dialog">
      <div v-if="homework" class="submit-dialog-content">
        <!-- 作业信息 -->
        <div class="submit-header">
          <div class="submit-course-info">
            <el-icon class="course-icon"><Document /></el-icon>
            <span>{{ homework.courseName }}</span>
          </div>
          <div class="submit-deadline-info">
            <el-icon class="deadline-icon"><Timer /></el-icon>
            <span>{{ formatDate(homework.deadline) }} 截止</span>
          </div>
        </div>

        <!-- 任务说明 -->
        <div class="task-description">
          <div class="section-header">
            <el-icon class="section-icon"><Document /></el-icon>
            <h4 class="section-title">任务说明</h4>
          </div>
          <div class="description-content">
            {{ homework.description || '无具体描述' }}
          </div>
        </div>

        <!-- 老师上传的参考附件 -->
        <div v-if="homework.attachmentUrl" class="task-description" style="margin-top: 16px;">
          <div class="section-header">
            <el-icon class="section-icon"><Download /></el-icon>
            <h4 class="section-title">老师参考附件</h4>
          </div>
          <div class="description-content">
            <el-link type="primary" :href="homework.attachmentUrl + (homework.attachmentOriginalName ? '?name=' + encodeURIComponent(homework.attachmentOriginalName) : '')" target="_blank" class="attachment-link">
              <el-icon><Document /></el-icon> {{ homework.attachmentOriginalName || '点击下载老师上传的参考附件' }}
            </el-link>
          </div>
        </div>

        <!-- 提交表单 -->
        <el-form :model="submitForm" label-position="top" class="submit-form">
          <el-form-item label="提交内容" required>
            <el-input
              v-model="submitForm.content"
              type="textarea"
              :rows="5"
              placeholder="请输入你的作业答案..."
              class="submit-textarea"
              resize="vertical"
            />
          </el-form-item>

          <!-- 图片上传 -->
          <el-form-item label="上传图片 (可选)">
            <el-upload
              class="image-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="5"
              :file-list="submitImageFiles"
              :on-success="handleSubmitImageSuccess"
              :on-error="handleSubmitImageError"
              :before-upload="beforeImageUpload"
              accept="image/*"
              name="file"
            >
              <el-button type="primary" :icon="PictureFilled">选择图片</el-button>
              <template #tip>
                <div class="upload-tip">
                  支持上传最多5张图片，单张不超过10MB，格式：JPG、PNG、GIF、WEBP
                </div>
              </template>
            </el-upload>
            <!-- 图片预览 -->
            <div v-if="submitImageUrls.length > 0" class="image-preview-list">
              <div v-for="(url, index) in submitImageUrls" :key="index" class="image-preview-item">
                <el-image :src="url" fit="cover" class="image-preview" />
                <el-icon class="image-remove" @click="removeSubmitImage(index)"><Close /></el-icon>
              </div>
            </div>
          </el-form-item>

          <!-- 附件上传 -->
          <el-form-item label="上传附件 (可选)">
            <el-upload
              class="file-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="3"
              :file-list="submitAttachmentFile"
              :on-success="handleSubmitAttachmentSuccess"
              :on-error="handleSubmitAttachmentError"
              :before-upload="beforeAttachmentUpload"
              accept=".pdf,.doc,.docx,.xlsx,.ppt,.pptx,.zip,.rar,.mp4,.mov,.avi,.mkv,.wmv"
              name="file"
            >
              <el-button type="primary" :icon="Upload">选择文件</el-button>
              <template #tip>
                <div class="upload-tip">
                  支持 PDF、DOC、DOCX、XLSX、PPT、PPTX、ZIP、RAR、MP4、MOV、AVI、MKV、WMV，文档≤50MB，视频≤500MB，最多3个文件
                </div>
              </template>
            </el-upload>
            <!-- 已上传附件列表 -->
            <div v-if="submitAttachmentUrls.length > 0" class="attachment-list">
              <div v-for="(url, index) in submitAttachmentUrls" :key="index" class="attachment-item">
                <template v-if="isVideo(url)">
                  <div class="video-container" style="max-width: 200px; max-height: 150px;">
                    <video :src="url" controls class="video-player" style="max-width: 100%; max-height: 120px;">
                      您的浏览器不支持视频播放
                    </video>
                  </div>
                </template>
                <template v-else>
                  <el-icon class="attachment-icon"><Document /></el-icon>
                </template>
                <span class="attachment-name">{{ getFileName(url) }}</span>
                <el-icon class="attachment-remove" @click="removeSubmitAttachment(index)"><Close /></el-icon>
              </div>
            </div>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="submitVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">提交作业</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 重新提交对话框 -->
    <el-dialog v-model="resubmitVisible" :title="`重新提交：${homework?.title}`" width="600px" class="homework-resubmit-dialog">
      <div v-if="homework" class="resubmit-dialog-content">
        <!-- 作业信息 -->
        <div class="task-description">
          <div class="section-header">
            <el-icon class="section-icon"><Document /></el-icon>
            <h4 class="section-title">作业信息</h4>
          </div>
          <div class="description-content">
            <span>{{ homework.courseName }}</span>
            <span>{{ formatDate(homework.deadline) }} 截止</span>
          </div>
        </div>

        <!-- 老师上传的参考附件 -->
        <div v-if="homework.attachmentUrl" class="task-description" style="margin-top: 16px;">
          <div class="section-header">
            <el-icon class="section-icon"><Download /></el-icon>
            <h4 class="section-title">老师参考附件</h4>
          </div>
          <div class="description-content">
            <el-link type="primary" :href="homework.attachmentUrl + (homework.attachmentOriginalName ? '?name=' + encodeURIComponent(homework.attachmentOriginalName) : '')" target="_blank" class="attachment-link">
              <el-icon><Document /></el-icon> {{ homework.attachmentOriginalName || '点击下载老师上传的参考附件' }}
            </el-link>
          </div>
        </div>

        <!-- 重新提交表单 -->
        <el-form :model="resubmitForm" label-position="top" class="resubmit-form">
          <el-form-item label="作业描述" required>
            <el-input
              v-model="resubmitForm.content"
              type="textarea"
              :rows="5"
              placeholder="请输入你的作业描述..."
              class="resubmit-textarea"
              resize="vertical"
            />
          </el-form-item>

          <!-- 图片上传 -->
          <el-form-item label="上传图片 (可选)">
            <el-upload
              class="image-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="5"
              :file-list="resubmitImageFiles"
              :on-success="handleResubmitImageSuccess"
              :on-error="handleResubmitImageError"
              :before-upload="beforeImageUpload"
              accept="image/*"
              name="file"
            >
              <el-button type="primary" :icon="PictureFilled">选择图片</el-button>
              <template #tip>
                <div class="upload-tip">
                  支持上传最多5张图片，单张不超过10MB，格式：JPG、PNG、GIF、WEBP
                </div>
              </template>
            </el-upload>
            <!-- 图片预览 -->
            <div v-if="resubmitImageUrls.length > 0" class="image-preview-list">
              <div v-for="(url, index) in resubmitImageUrls" :key="index" class="image-preview-item">
                <el-image :src="url" fit="cover" class="image-preview" />
                <el-icon class="image-remove" @click="removeResubmitImage(index)"><Close /></el-icon>
              </div>
            </div>
          </el-form-item>

            <!-- 附件上传 -->
          <el-form-item label="上传附件 (可选)">
            <el-upload
              class="file-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="3"
              :file-list="resubmitAttachmentFile"
              :on-success="handleResubmitAttachmentSuccess"
              :on-error="handleResubmitAttachmentError"
              :before-upload="beforeAttachmentUpload"
              accept=".pdf,.doc,.docx,.xlsx,.ppt,.pptx,.zip,.rar,.mp4,.mov,.avi,.mkv,.wmv"
              name="file"
            >
              <el-button type="primary" :icon="Upload">选择文件</el-button>
              <template #tip>
                <div class="upload-tip">
                  支持 PDF、DOC、DOCX、XLSX、PPT、PPTX、ZIP、RAR、MP4、MOV、AVI、MKV、WMV，文档≤50MB，视频≤500MB，最多3个文件
                </div>
              </template>
            </el-upload>
            <!-- 已上传附件列表 -->
            <div v-if="resubmitAttachmentUrls.length > 0" class="attachment-list">
              <div v-for="(url, index) in resubmitAttachmentUrls" :key="index" class="attachment-item">
                <template v-if="isVideo(url)">
                  <div class="video-container" style="max-width: 200px; max-height: 150px;">
                    <video :src="url" controls class="video-player" style="max-width: 100%; max-height: 120px;">
                      您的浏览器不支持视频播放
                    </video>
                  </div>
                </template>
                <template v-else>
                  <el-icon class="attachment-icon"><Document /></el-icon>
                </template>
                <span class="attachment-name">{{ getOriginalFileName(homework.value?.attachmentUrls, homework.value?.originalAttachmentNames, index) || getFileName(url) }}</span>
                <el-icon class="attachment-remove" @click="removeResubmitAttachment(index)"><Close /></el-icon>
              </div>
            </div>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="resubmitVisible = false">取消</el-button>
          <el-button type="primary" @click="handleResubmit" :loading="resubmitting">
            <el-icon><Check /></el-icon> 确认提交
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Timer, Link, Refresh, Edit, Check, PictureFilled, Picture, Close, Upload, Document, Download, Delete, Star, ArrowLeft, Upload as UploadIcon } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as StudentAPI from '@/api/student'
import { getHomeworkById } from '@/api/homework'
import wsService from '@/utils/websocket'

const router = useRouter()
const route = useRoute()
const homeworkId = route.params.id as string

const homework = ref<Homework | null>(null)
const loading = ref(true)
const submitVisible = ref(false)
const resubmitVisible = ref(false)
const submitting = ref(false)
const resubmitting = ref(false)

const submitForm = ref({
  content: '',
  imageUrls: '',
  attachmentUrls: ''
})

const submitImageFiles = ref<any[]>([])
const submitImageUrls = ref<string[]>([])
const submitAttachmentFile = ref<any[]>([])
const submitAttachmentUrls = ref<string[]>([])

const resubmitForm = ref({
  content: '',
  imageUrls: '',
  attachmentUrls: ''
})

const resubmitImageFiles = ref<any[]>([])
const resubmitImageUrls = ref<string[]>([])
const resubmitAttachmentFile = ref<any[]>([])
const resubmitAttachmentUrls = ref<string[]>([])

function getStatusType(status: string) {
  switch (status) {
    case 'pending': return 'warning'
    case 'submitted': return 'primary'
    case 'graded': return 'success'
    default: return 'info'
  }
}

function getStatusLabel(status: string) {
  switch (status) {
    case 'pending': return '待完成'
    case 'submitted': return '待批改'
    case 'graded': return '已批改'
    default: return '未知'
  }
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function isExpired(homework: Homework) {
  // 如果老师激活了，即使截止也可以提交
  if (homework.isActive === true) {
    return false
  }
  const now = new Date()
  const deadline = new Date(homework.deadline)
  return deadline < now
}

function getGradeLevel(score: number): string {
  if (score >= 90) return '优秀'
  if (score >= 80) return '良好'
  if (score >= 70) return '中等'
  if (score >= 60) return '及格'
  return '不及格'
}

function getGradeDescription(score: number): string {
  if (score >= 90) return '表现出色，继续保持！'
  if (score >= 80) return '表现良好，还有提升空间。'
  if (score >= 70) return '基本掌握，需要加强练习。'
  if (score >= 60) return '刚刚及格，需要更加努力。'
  return '需要认真复习，多做练习。'
}

// 根据分数获取对应的颜色
function getScoreColor(score: number): string {
  if (score >= 90) return '#10b981' // 优秀 - 绿色
  if (score >= 80) return '#3b82f6' // 良好 - 蓝色
  if (score >= 70) return '#f59e0b' // 中等 - 黄色
  if (score >= 60) return '#f97316' // 及格 - 橙色
  return '#ef4444' // 不及格 - 红色
}

function goBack() {
  router.push('/student/homework')
}

function openSubmitDialog(item: Homework) {
  submitForm.value = { content: '', imageUrls: '', attachmentUrls: '' }
  submitImageUrls.value = []
  submitImageFiles.value = []
  submitAttachmentUrls.value = []
  submitAttachmentFile.value = []
  submitVisible.value = true
}

function openResubmitDialog(item: Homework) {
  // 从已提交的数据中获取内容
  resubmitForm.value = {
    content: item.submissionContent || '',
    imageUrls: item.imageUrls || '',
    attachmentUrls: item.attachmentUrls || ''
  }

  // 解析之前提交的图片URL
  if (item.imageUrls) {
    resubmitImageUrls.value = item.imageUrls.split(',').filter((url: string) => url.trim())
  } else {
    resubmitImageUrls.value = []
  }

  // 解析之前提交的附件URL，同时保存原始文件名
  if (item.attachmentUrls) {
    const urls = item.attachmentUrls.split(',').filter((url: string) => url.trim())
    const originalNames = item.originalAttachmentNames ? item.originalAttachmentNames.split(',').filter((name: string) => name.trim()) : []
    // 将URL和原始文件名组合成JSON格式存储
    resubmitAttachmentUrls.value = urls.map((url: string, index: number) => {
      return JSON.stringify({
        url: url,
        originalName: originalNames[index] || getFileName(url)
      })
    })
  } else {
    resubmitAttachmentUrls.value = []
  }

  resubmitImageFiles.value = []
  resubmitAttachmentFile.value = []
  resubmitVisible.value = true
}

// 图片上传成功
function handleSubmitImageSuccess(response: any, file: any) {
  // FileController 返回 fileUrl，不是 url
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    submitImageUrls.value.push(url)
    submitImageFiles.value = []
  }
}

function handleSubmitImageError(error: Error) {
  ElMessage.error('图片上传失败，请重试')
}

function handleSubmitAttachmentSuccess(response: any, file: any) {
  // FileController 返回 fileUrl 和 originalFilename
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    // 保存原始文件名，用特殊格式：原始文件名|url
    const fileInfo = {
      url: url,
      originalName: response.data?.originalFilename || response.originalFilename || file.name
    }
    submitAttachmentUrls.value.push(JSON.stringify(fileInfo))
    submitAttachmentFile.value = []
    ElMessage.success('附件上传成功')
  }
}

function handleSubmitAttachmentError(error: Error) {
  ElMessage.error('附件上传失败，请重试')
}

function removeSubmitImage(index: number) {
  submitImageUrls.value.splice(index, 1)
}

function removeSubmitAttachment(index: number) {
  submitAttachmentUrls.value.splice(index, 1)
}

// 重新提交-图片上传成功
function handleResubmitImageSuccess(response: any, file: any) {
  // FileController 返回 fileUrl 和 originalFilename
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    resubmitImageUrls.value.push(url)
    resubmitImageFiles.value = []
  }
}

function handleResubmitImageError(error: Error) {
  ElMessage.error('图片上传失败，请重试')
}

function handleResubmitAttachmentSuccess(response: any, file: any) {
  // FileController 返回 fileUrl 和 originalFilename
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    // 保存原始文件名，用特殊格式：原始文件名|url
    const fileInfo = {
      url: url,
      originalName: response.data?.originalFilename || response.originalFilename || file.name
    }
    resubmitAttachmentUrls.value.push(JSON.stringify(fileInfo))
    resubmitAttachmentFile.value = []
    ElMessage.success('附件上传成功')
  }
}

function handleResubmitAttachmentError(error: Error) {
  ElMessage.error('附件上传失败，请重试')
}

function removeResubmitImage(index: number) {
  resubmitImageUrls.value.splice(index, 1)
}

function removeResubmitAttachment(index: number) {
  resubmitAttachmentUrls.value.splice(index, 1)
}

function beforeImageUpload(file: any) {
  const isImage = file.type.startsWith('image/')
  const isLt10M = file.size / 1024 / 1024 < 10

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt10M) {
    ElMessage.error('单张图片大小不能超过10MB!')
    return false
  }
  return true
}

function beforeAttachmentUpload(file: any) {
  const ext = file.name.toLowerCase().slice(file.name.lastIndexOf('.'))
  const videoExts = ['.mp4', '.mov', '.avi', '.mkv', '.wmv']
  const isVideo = videoExts.includes(ext)

  const maxSize = isVideo ? 500 : 50
  const isLtSize = file.size / 1024 / 1024 < maxSize
  if (!isLtSize) {
    ElMessage.error(`附件大小不能超过${maxSize}MB!`)
    return false
  }

  const allowedTypes = [
    'application/zip',
    'application/x-rar-compressed',
    'application/x-7z-compressed',
    'application/pdf',
    'application/msword',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'video/mp4',
    'video/quicktime',
    'video/x-msvideo',
    'video/x-matroska',
    'video/x-ms-wmv'
  ]
  const allowedExts = ['.zip', '.rar', '.7z', '.pdf', '.doc', '.docx', '.mp4', '.mov', '.avi', '.mkv', '.wmv']

  if (!allowedTypes.includes(file.type) && !allowedExts.includes(ext)) {
    ElMessage.error('不支持该文件格式!')
    return false
  }

  return true
}

function getFileName(url: string): string {
  if (!url) return ''
  // 尝试解析JSON格式
  try {
    const fileInfo = JSON.parse(url)
    if (fileInfo.originalName) {
      return fileInfo.originalName
    }
    if (fileInfo.url) {
      const parts = fileInfo.url.split('/')
      return parts[parts.length - 1]
    }
  } catch {
    // 不是JSON格式，按原来的方式处理
  }
  const parts = url.split('/')
  return parts[parts.length - 1]
}

// 获取URL（从JSON格式中提取）
function extractUrl(url: string): string {
  if (!url) return ''
  try {
    const fileInfo = JSON.parse(url)
    return fileInfo.url || url
  } catch {
    return url
  }
}

// 获取原始文件名（从JSON格式中提取）
function getOriginalName(url: string): string {
  if (!url) return ''
  try {
    const fileInfo = JSON.parse(url)
    return fileInfo.originalName || ''
  } catch {
    return ''
  }
}

// 根据索引获取原始文件名
function getOriginalFileName(attachmentUrls: string | undefined, originalNames: string | undefined, index: number): string {
  if (!originalNames) return ''
  const names = originalNames.split(',')
  return names[index]?.trim() || ''
}

// 判断是否为视频文件
function isVideo(url: string): boolean {
  if (!url) return false
  const ext = url.split('.').pop()?.toLowerCase() || ''
  return ['mp4', 'mov', 'avi', 'mkv', 'wmv'].includes(ext)
}

async function handleSubmit() {
  if (!homework.value) return
  if (!submitForm.value.content) {
    return ElMessage.warning('请填写作业内容')
  }

  try {
    submitting.value = true
    // 附件URL需要从JSON格式中提取纯URL
    const attachmentUrls = submitAttachmentUrls.value.map(url => extractUrl(url)).join(',')
    // 提取原始文件名
    const originalAttachmentNames = submitAttachmentUrls.value.map(url => getOriginalName(url)).join(',')
    const submitData = {
      content: submitForm.value.content,
      imageUrls: submitImageUrls.value.join(','),
      attachmentUrls: attachmentUrls,
      originalAttachmentNames: originalAttachmentNames
    }
    await StudentAPI.submitHomework(homework.value.id, submitData)
    ElMessage({
      message: '作业提交成功！',
      type: 'success',
      duration: 3000,
      showClose: true
    })
    submitVisible.value = false
    submitForm.value = { content: '', imageUrls: '', attachmentUrls: '' }
    submitImageUrls.value = []
    submitImageFiles.value = []
    submitAttachmentUrls.value = []
    submitAttachmentFile.value = []
    // 重新获取作业详情
    await fetchHomeworkDetail()
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage({
      message: '提交失败，请稍后重试',
      type: 'error',
      duration: 3000,
      showClose: true
    })
  } finally {
    submitting.value = false
  }
}

async function handleResubmit() {
  if (!homework.value) return
  if (!resubmitForm.value.content) {
    return ElMessage.warning('请填写作业内容')
  }

  try {
    resubmitting.value = true
    // 附件URL需要从JSON格式中提取纯URL
    const attachmentUrls = resubmitAttachmentUrls.value.map(url => extractUrl(url)).join(',')
    // 提取原始文件名
    const originalAttachmentNames = resubmitAttachmentUrls.value.map(url => getOriginalName(url)).join(',')
    const resubmitData = {
      content: resubmitForm.value.content,
      imageUrls: resubmitImageUrls.value.join(','),
      attachmentUrls: attachmentUrls,
      originalAttachmentNames: originalAttachmentNames
    }
    await StudentAPI.submitHomework(homework.value.id, resubmitData)
    ElMessage({
      message: '重新提交成功！',
      type: 'success',
      duration: 3000,
      showClose: true
    })
    resubmitVisible.value = false
    resubmitForm.value = { content: '', imageUrls: '', attachmentUrls: '' }
    resubmitImageUrls.value = []
    resubmitImageFiles.value = []
    resubmitAttachmentUrls.value = []
    resubmitAttachmentFile.value = []
    // 重新获取作业详情
    await fetchHomeworkDetail()
    } catch (error: any) {
      console.error('重新提交失败:', error)
      const errorMessage = error?.response?.data?.message || error?.message || '重新提交失败，请稍后重试'
      ElMessage({
        message: errorMessage,
        type: 'error',
        duration: 5000,
        showClose: true
      })
      // 如果是已批改的错误，刷新页面状态
      if (errorMessage.includes('已批改')) {
        await fetchHomeworkDetail()
      }
    }
}

async function fetchHomeworkDetail() {
  // 每次获取最新的 homeworkId
  const currentHomeworkId = route.params.id as string
  const idNum = Number(currentHomeworkId)
  
  if (!currentHomeworkId) {
    console.log('[作业详情] 没有 homeworkId，跳过获取')
    return
  }
  
  try {
    loading.value = true
    
    // 先清空旧数据，确保显示加载状态
    homework.value = null
    
    // 首先获取作业基本信息
    const homeworkRes = await getHomeworkById(idNum)
    const hw = homeworkRes as any

    // 处理可能的嵌套响应格式
    let hwData = hw
    if (hw && typeof hw === 'object' && hw.code === 200 && hw.data) {
      // 嵌套格式: {code: 200, data: {...}}
      hwData = hw.data
    }

    // 检查是否是错误响应
    if (hwData.code !== undefined && hwData.code !== 200) {
      console.log('[作业详情] 获取作业信息失败:', hwData.message)
    }

    // 如果作业存在，设置作业信息；否则只使用提交数据
    if (hwData && hwData.id) {
      homework.value = {
        id: hwData.id,
        title: hwData.title,
        description: hwData.description,
        deadline: hwData.deadline,
        courseName: hwData.courseName,
        // 新字段 - 多个附件和图片
        teacherImageUrls: hwData.imageUrls || hwData.teacherImageUrls,
        teacherAttachmentUrls: hwData.attachmentUrls || hwData.teacherAttachmentUrls,
        teacherAttachmentOriginalNames: hwData.attachmentOriginalNames || hwData.teacherAttachmentOriginalNames,
        // 兼容旧字段
        attachmentUrl: hwData.attachmentUrl,
        attachmentOriginalName: hwData.attachmentOriginalName,
        status: 'pending'
      } as Homework
      console.log('[作业详情] 作业信息:', homework.value)
    } else if (hw && (hw as any).id) {
      // 响应已经被解包，直接使用
      const hwAny = hw as any
      homework.value = {
        id: hwAny.id,
        title: hwAny.title,
        description: hwAny.description,
        deadline: hwAny.deadline,
        courseName: hwAny.courseName,
        // 新字段 - 多个附件和图片
        teacherImageUrls: hwAny.imageUrls || hwAny.teacherImageUrls,
        teacherAttachmentUrls: hwAny.attachmentUrls || hwAny.teacherAttachmentUrls,
        teacherAttachmentOriginalNames: hwAny.attachmentOriginalNames || hwAny.teacherAttachmentOriginalNames,
        // 兼容旧字段
        attachmentUrl: hwAny.attachmentUrl,
        attachmentOriginalName: hwAny.attachmentOriginalName,
        status: 'pending'
      } as Homework
      console.log('[作业详情] 作业信息(已解包):', homework.value)
    }

    // 获取该作业学生的提交详情
    try {
      const submittedRes = await StudentAPI.getMySubmittedHomework() as any
      if (submittedRes?.list) {
        // 使用 homeworkId 严格匹配（必须完全相等）
        // hwData 或 hw 直接包含作业信息
        const hwInfo = hwData?.id ? hwData : hw
        const currentHomeworkId = hwInfo?.id || idNum
        console.log('[作业详情] 当前作业ID:', currentHomeworkId, '列表中的homeworkId:', submittedRes.list.map((s: any) => ({ homeworkId: s.homeworkId, score: s.score, title: s.title })))
        
        const submitted = submittedRes.list.find((s: any) => {
          return s.homeworkId === currentHomeworkId
        })
        
        if (submitted) {
          // 如果还没有 homework.value，从提交数据中创建
          if (!homework.value) {
            homework.value = {
              id: submitted.homeworkId || currentHomeworkId,
              title: submitted.title || '未知作业',
              description: submitted.description || '',
              deadline: submitted.deadline || '',
              // 老师的参考材料
              teacherImageUrls: submitted.teacherImageUrls,
              teacherAttachmentUrls: submitted.teacherAttachmentUrls,
              teacherAttachmentOriginalNames: submitted.teacherAttachmentOriginalNames,
              // 兼容旧字段
              attachmentUrl: submitted.attachmentUrl,
              attachmentOriginalName: submitted.attachmentOriginalName,
              status: 'pending'
            } as Homework
          }
          // 合并提交数据到作业对象
          homework.value.submissionContent = submitted.submissionContent
          homework.value.imageUrls = submitted.imageUrls
          homework.value.attachmentUrls = submitted.attachmentUrls
          homework.value.originalAttachmentNames = submitted.originalAttachmentNames
          homework.value.submissionId = submitted.submissionId
          homework.value.score = submitted.score
          homework.value.comment = submitted.comment
          homework.value.status = submitted.status || homework.value.status
          // 从提交数据中获取老师参考附件信息（如果作业信息中没有）
          if (!homework.value.teacherImageUrls && submitted.teacherImageUrls) {
            homework.value.teacherImageUrls = submitted.teacherImageUrls
          }
          if (!homework.value.teacherAttachmentUrls && submitted.teacherAttachmentUrls) {
            homework.value.teacherAttachmentUrls = submitted.teacherAttachmentUrls
            homework.value.teacherAttachmentOriginalNames = submitted.teacherAttachmentOriginalNames
          }
          // 兼容旧字段
          if (!homework.value.attachmentUrl && submitted.attachmentUrl) {
            homework.value.attachmentUrl = submitted.attachmentUrl
          }
          if (!homework.value.attachmentOriginalName && submitted.attachmentOriginalName) {
            homework.value.attachmentOriginalName = submitted.attachmentOriginalName
          }
          console.log('[作业详情] 匹配到提交:', submitted)
        } else {
          // 没有找到对应提交
          if (!homework.value) {
            // 创建空的作业对象显示提示
            homework.value = {
              id: currentHomeworkId,
              title: '作业不存在或无权查看',
              description: '',
              deadline: '',
              status: 'pending'
            } as Homework
          } else {
            homework.value.score = undefined
            homework.value.comment = undefined
            homework.value.status = 'pending'
            homework.value.submissionContent = undefined
            homework.value.imageUrls = undefined
            homework.value.attachmentUrls = undefined
            homework.value.originalAttachmentNames = undefined
            homework.value.submissionId = undefined
          }
          console.log('[作业详情] 没有找到对应提交，currentHomeworkId:', currentHomeworkId)
        }
      } else {
        // 没有提交记录
        homework.value = {
          id: idNum,
          title: '暂无提交记录',
          description: '',
          deadline: '',
          status: 'pending'
        } as Homework
      }
    } catch (e) {
      console.log('[作业详情] 获取提交详情失败:', e)
    }
    
    console.log('[作业详情] 最终状态:', homework.value)
  } catch (error) {
    console.error('获取作业详情失败:', error)
    ElMessage({
      message: '获取作业详情失败，请稍后重试',
      type: 'error',
      duration: 3000,
      showClose: true
    })
  } finally {
    loading.value = false
  }
}

// 处理WebSocket消息
function handleWebSocketMessage(event: Event) {
  const customEvent = event as CustomEvent
  const message = customEvent.detail
  
  // 获取当前路由中的 homeworkId
  const currentHomeworkId = Number(route.params.id)
  
  console.log('[作业详情] 收到WebSocket消息:', message.type, '当前作业ID:', currentHomeworkId, '消息中的作业ID:', message.homeworkId)
  
  // 检查是否是当前作业的更新消息
  if (message.homeworkId === currentHomeworkId) {
    if (message.type === 'homework_update') {
      console.log('[作业详情] 收到当前作业更新消息:', message)
      fetchHomeworkDetail()
      ElMessage({
        message: message.title || '作业状态已更新',
        type: 'success',
        duration: 3000,
        showClose: true
      })
    }
    
    if (message.type === 'GRADE_PUBLISHED') {
      console.log('[作业详情] 收到当前作业分数更新消息:', message)
      fetchHomeworkDetail()
      ElMessage({
        message: message.title || '作业已批改完成',
        type: 'success',
        duration: 3000,
        showClose: true
      })
    }
  } else {
    console.log('[作业详情] 收到其他作业的消息，忽略:', message.homeworkId)
  }
}

// 定时检查分数更新（兼容不同浏览器/WebSocket未连接的情况）
let pollInterval: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  fetchHomeworkDetail()
  
  // 确保WebSocket已连接
  if (!wsService.isConnected()) {
    wsService.autoConnectIfNeeded()
  }
  
  // 添加WebSocket消息监听器
  window.addEventListener('ws-notification', handleWebSocketMessage)
  
  // 监听路由参数变化，重新获取数据
  watch(() => route.params.id, (newId, oldId) => {
    if (newId && newId !== oldId) {
      console.log('[作业详情] 路由从', oldId, '切换到', newId, '，重新获取数据')
      fetchHomeworkDetail()
    }
  })
  
  // 启动定时检查（只在待批改状态时检查，每10秒一次）
  pollInterval = setInterval(() => {
    const currentId = Number(route.params.id)
    // 只在 status 为 'submitted' 时检查，避免已批改后重复请求
    if (homework.value?.status === 'submitted' && 
        currentId === Number(homework.value?.id)) {
      console.log('[作业详情] 定时检查作业状态...')
      fetchHomeworkDetail()
    } else {
      // 状态已变为 graded，停止定时检查
      if (homework.value?.status === 'graded') {
        console.log('[作业详情] 作业已批改，停止定时检查')
        if (pollInterval) {
          clearInterval(pollInterval)
          pollInterval = null
        }
      }
    }
  }, 10000)
})

onUnmounted(() => {
  // 移除WebSocket消息监听器
  window.removeEventListener('ws-notification', handleWebSocketMessage)
  
  // 清除定时器
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
})

onUnmounted(() => {
  // 移除WebSocket消息监听器
  window.removeEventListener('ws-notification', handleWebSocketMessage)
  
  // 清除定时器
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
})
</script>

<style scoped>
.homework-detail-page {
  min-height: 100vh;
  background-color: #f5f7fa;
  padding: 16px 0;
}

.page-header {
  margin-bottom: 0;
  padding: 0 24px;
}

.header-content {
  max-width: 900px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
}

.back-btn {
  flex-shrink: 0;
  transition: all 0.3s ease;
}

.back-btn:hover {
  transform: translateX(-2px);
}

.page-title {
  margin: 0;
  font-size: 28px;
  font-weight: 600;
  color: #1a1f36;
}

.homework-detail-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 0 24px;
}

.homework-detail-container {
  background: #fff;
  border-radius: 12px;
  border: 1px solid #e4e7ed;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.detail-header {
  margin-bottom: 0;
  padding: 20px 20px 16px 20px;
  border-bottom: 1px solid #e2e8f0;
}

.detail-title-section {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
}

.detail-title {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
  color: #1a1f36;
  flex: 1;
}

.status-badge {
  font-weight: 500;
  transition: all 0.3s ease;
}

.status-badge:hover {
  transform: scale(1.05);
}

.detail-meta {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #4b5563;
}

.meta-icon {
  font-size: 16px;
  color: #6b7280;
}

.detail-subsection {
  margin-bottom: 0;
  padding: 20px;
  border-bottom: 1px solid #e2e8f0;
  transition: all 0.3s ease;
}

.detail-subsection:last-child {
  border-bottom: none;
}

.detail-subsection:hover {
  background-color: #f8fafc;
}

.evaluation-subsection {
  border-left: 4px solid #10b981;
  margin-left: 20px;
  padding-left: 16px;
}

.status-info-subsection {
  background-color: #f8fafc;
}

.resubmit-subsection {
  border-left: 4px solid #2563eb;
  margin-left: 20px;
  padding-left: 16px;
}

.graded-subsection {
  border-left: 4px solid #67C23A;
  margin-left: 20px;
  padding-left: 16px;
  background: #f6ffed;
  border-radius: 4px;
  padding: 16px;
}

.graded-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.graded-score {
  display: flex;
  align-items: center;
  gap: 8px;
}

.score-label {
  font-size: 14px;
  color: #606266;
}

.score-value {
  font-size: 24px;
  font-weight: 700;
  color: #67C23A;
}

.graded-comment {
  display: flex;
  gap: 8px;
}

.comment-label {
  font-size: 14px;
  color: #606266;
  flex-shrink: 0;
}

.comment-value {
  font-size: 14px;
  color: #303133;
  line-height: 1.6;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.section-icon {
  font-size: 20px;
  color: #2563eb;
}

.section-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #1a1f36;
}

.detail-content-box {
  background: #f8fafc;
  padding: 16px;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  color: #1a1f36;
  min-height: 100px;
  border: 1px solid #e2e8f0;
}

.detail-content-box.submission {
  background: #eff6ff;
  border-color: #dbeafe;
}

.attachment-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.attachment-link {
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.attachment-link:hover {
  color: #1d4ed8;
  transform: translateY(-1px);
}

/* 已提交图片样式 */
.submitted-images {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.submitted-image-item {
  width: 120px;
  height: 120px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s ease;
}

.submitted-image-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.submitted-image {
  width: 100%;
  height: 100%;
}

/* 已提交附件样式 */
.submitted-attachments {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.submitted-attachment-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-bottom: 8px;
}

.submitted-attachment-item .attachment-icon {
  font-size: 20px;
  color: #409eff;
}

.submitted-attachment-item .attachment-name {
  flex: 1;
  font-size: 14px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.submitted-attachment-item .attachment-link {
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.evaluation-section {
  border-left: 4px solid #10b981;
}

.evaluation-content {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.score-section {
  display: flex;
  align-items: center;
  gap: 32px;
}

.score-circle {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.score-circle:hover {
  transform: scale(1.05);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15);
}

.score-number {
  font-size: 28px;
  font-weight: 700;
  line-height: 1;
}

.score-label {
  font-size: 14px;
  font-weight: 500;
  margin-top: 4px;
}

.score-info {
  flex: 1;
}

.score-grade {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 8px;
  transition: color 0.3s ease;
}

.score-desc {
  font-size: 14px;
  color: #4b5563;
}

.comment-section h4 {
  margin: 0 0 12px 0;
  font-size: 15px;
  font-weight: 600;
  color: #1a1f36;
}

.comment-content-box {
  background: #eff6ff;
  padding: 16px;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  color: #1a1f36;
  font-style: italic;
  border: 1px solid #dbeafe;
}

.status-info-section {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.status-info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
}

.status-info-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-label {
  font-size: 13px;
  color: #6b7280;
  font-weight: 500;
}

.info-value {
  font-size: 15px;
  color: #1a1f36;
  font-weight: 500;
}

.resubmit-section {
  border-left: 4px solid #2563eb;
}

.resubmit-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.resubmit-hint {
  font-size: 15px;
  color: #4b5563;
  margin: 0;
  line-height: 1.6;
}

.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 0;
  padding: 20px;
  border-top: 1px solid #e2e8f0;
  background-color: #f8fafc;
}

.loading-state {
  max-width: 900px;
  margin: 0 auto;
  padding: 0 24px;
}

@media (max-width: 768px) {
  .homework-detail-content {
    padding: 0 16px;
  }

  .page-header {
    padding: 0 16px;
  }

  .header-content {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
    padding-bottom: 12px;
  }

  .page-title {
    font-size: 24px;
  }

  .detail-title {
    font-size: 20px;
  }

  .detail-title-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .detail-meta {
    flex-direction: column;
    gap: 12px;
  }

  .detail-section {
    padding: 20px;
    margin-bottom: 20px;
  }

  .section-title {
    font-size: 16px;
  }

  .section-icon {
    font-size: 18px;
  }

  .detail-content-box {
    padding: 20px;
    font-size: 14px;
  }

  .score-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }

  .status-info-grid {
    grid-template-columns: 1fr;
  }

  .action-buttons {
    flex-direction: column;
    align-items: center;
    gap: 16px;
    margin-top: 40px;
    padding-top: 24px;
  }
}

/* 表单元素样式 */
.submit-textarea,
.resubmit-textarea {
  resize: vertical;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  transition: all 0.3s ease;
}

.submit-textarea:focus,
.resubmit-textarea:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.submit-input,
.resubmit-input {
  width: 100%;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  transition: all 0.3s ease;
}

.submit-input:focus,
.resubmit-input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.input-hint {
  font-size: 13px;
  color: #6b7280;
  margin-top: 8px;
}

.upload-tip {
  font-size: 13px;
  color: #6b7280;
  margin-top: 8px;
}

/* 对话框样式 */
.homework-submit-dialog,
.homework-resubmit-dialog {
  border-radius: 12px;
  overflow: hidden;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid #e2e8f0;
}

/* 上传组件样式 */
.image-uploader {
  margin-top: 8px;
}

.image-uploader .el-upload {
  transition: all 0.3s ease;
}

.image-uploader .el-upload:hover {
  transform: translateY(-1px);
}

.image-preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.image-preview-item {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #ebeef5;
}

.image-preview {
  width: 100%;
  height: 100%;
}

.image-remove {
  position: absolute;
  top: 4px;
  right: 4px;
  color: #f56c6c;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  padding: 2px;
}

.image-remove:hover {
  background: #f56c6c;
  color: #fff;
}

.attachment-list {
  margin-top: 12px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  margin-bottom: 8px;
  font-size: 13px;
}

.attachment-icon {
  color: #409eff;
}

.attachment-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attachment-remove {
  margin-left: auto;
  color: #909399;
  cursor: pointer;
}

.attachment-remove:hover {
  color: #f56c6c;
}

.file-uploader {
  margin-top: 8px;
}

.upload-tip {
  font-size: 11px;
  color: #909399;
  line-height: 1.4;
  margin-top: 6px;
}

/* 老师参考图片样式 */
.teacher-images {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.teacher-image-item {
  width: 120px;
  height: 120px;
  border-radius: 8px;
  overflow: hidden;
}

.teacher-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  cursor: pointer;
  transition: transform 0.3s ease;
}

.teacher-image:hover {
  transform: scale(1.05);
}

/* 老师参考附件样式 */
.teacher-attachments {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.teacher-attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
}

.teacher-attachment-item .attachment-name {
  flex: 1;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
