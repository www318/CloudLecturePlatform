<template>
  <div class="homework-management">
    <div class="page-header">
      <div class="header-content">
        <h1>我的作业</h1>
        <p>查看并管理你的课程作业，按时提交以获得更好成绩。</p>
      </div>
      <div class="header-stats">
        <div class="stat-item">
          <span class="val">{{ pendingCount }}</span>
          <span class="lab">待完成</span>
        </div>
        <el-divider direction="vertical" />
        <div class="stat-item">
          <span class="val">{{ submittedCount }}</span>
          <span class="lab">已提交</span>
        </div>
      </div>
    </div>

    <div class="homework-filter mt-24">
      <el-card shadow="never">
        <div class="filter-wrapper">
          <el-tabs v-model="activeTab" @tab-change="fetchHomework" class="status-tabs">
            <el-tab-pane label="全部作业" name="all" />
            <el-tab-pane label="待提交" name="pending" />
            <el-tab-pane label="已提交" name="submitted" />
            <el-tab-pane label="已批改" name="graded" />
          </el-tabs>

          <div class="filter-actions">
            <el-select v-model="courseFilter" placeholder="按课程筛选" clearable @change="handleFilter" style="width: 180px">
              <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.name" />
            </el-select>
            <el-input
              v-model="searchQuery"
              placeholder="搜索作业名称..."
              :prefix-icon="Search"
              clearable
              @input="handleFilter"
              style="width: 220px"
            />
          </div>
        </div>
      </el-card>
    </div>

    <div v-loading="loading" class="homework-list mt-24">
      <el-empty v-if="homeworkList.length === 0" description="暂无作业" />
      <el-row v-else :gutter="24">
        <el-col :span="12" v-for="item in homeworkList" :key="item.id" class="mb-24">
          <el-card shadow="hover" class="homework-card">
            <div class="card-body">
              <div class="homework-info">
                <div class="title-row">
                  <h3 class="homework-title">{{ item.title }}</h3>
                  <el-tag :type="getStatusType(item.status)" size="small">
                    {{ getStatusLabel(item.status) }}
                  </el-tag>
                </div>
                <p class="course-name"><el-icon><Reading /></el-icon> {{ item.courseName }}</p>
                <div class="meta-info">
                  <span class="deadline">
                    <el-icon><Timer /></el-icon> 截止时间: {{ formatDate(item.deadline) }}
                  </span>
                </div>
              </div>
              <div class="actions">
                <el-button
                  v-if="item.status === 'pending'"
                  type="primary"
                  @click="openSubmitDialog(item)"
                >
                  去提交
                </el-button>
                <el-button
                  v-else
                  @click="viewDetails(item)"
                >
                  查看详情
                </el-button>
              </div>
            </div>
            <div v-if="item.score !== undefined" class="score-badge">
              <span class="label">成绩</span>
              <span class="value">{{ item.score }}</span>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 提交作业对话框 -->
    <el-dialog v-model="submitVisible" :title="`提交作业：${selectedHomework?.title}`" width="500px">
      <div v-if="selectedHomework" class="submit-requirement mb-20">
        <div class="label">作业要求：</div>
        <div class="content">{{ selectedHomework.description || '无具体描述' }}</div>
      </div>
      <el-form :model="submitForm" label-position="top">
        <el-form-item label="作业内容">
          <el-input
            v-model="submitForm.content"
            type="textarea"
            :rows="4"
            placeholder="请输入作业内容或备注..."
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
            :on-success="handleImageUploadSuccess"
            :on-error="handleImageUploadError"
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
            :on-success="handleAttachmentUploadSuccess"
            :on-error="handleAttachmentUploadError"
            :before-upload="beforeAttachmentUpload"
            accept=".zip,.rar,.7z,.doc,.docx,.pdf"
            name="file"
          >
            <el-button type="primary" :icon="Upload">选择文件</el-button>
            <template #tip>
              <div class="upload-tip">
                支持 ZIP、RAR、7Z、DOC、DOCX、PDF，单个文件不超过50MB，最多3个文件
              </div>
            </template>
          </el-upload>
          <!-- 已上传附件列表 -->
          <div v-if="submitAttachmentUrls.length > 0" class="attachment-list">
            <div v-for="(url, index) in submitAttachmentUrls" :key="index" class="attachment-item">
              <el-icon class="attachment-icon"><Document /></el-icon>
              <span class="attachment-name">{{ getFileName(url) }}</span>
              <el-icon class="attachment-remove" @click="removeSubmitAttachment(index)"><Close /></el-icon>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确认提交</el-button>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailVisible" title="作业详情" width="600px">
      <div v-if="selectedHomework" class="homework-detail">
        <div class="detail-section">
          <h4>作业要求</h4>
          <p>{{ selectedHomework.description || '暂无描述' }}</p>
        </div>
        <el-divider />
        <div class="detail-section">
          <h4>提交内容</h4>
          <p class="submission-content">{{ selectedHomework.submissionContent || '未填写内容' }}</p>
          <div v-if="selectedHomework.fileUrl" class="mt-8">
            <el-link type="primary" :href="selectedHomework.fileUrl" target="_blank">
              <el-icon><Link /></el-icon> 查看附件
            </el-link>
          </div>
        </div>
        <template v-if="selectedHomework.status === 'graded'">
          <el-divider />
          <div class="detail-section graded-info">
            <h4>批改反馈</h4>
            <div class="score-row">
              <span class="label">成绩:</span>
              <span class="value">{{ selectedHomework.score }}</span>
            </div>
            <p class="comment">评语: {{ selectedHomework.comment || '教师未留下评语' }}</p>
          </div>
        </template>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { Reading, Timer, Link, Search, PictureFilled, Upload, Close, Document } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as StudentAPI from '@/api/student'
import * as UserAPI from '@/api/user'

interface Course {
  id: number;
  name: string;
}

interface Homework {
  id: number;
  title: string;
  courseName: string;
  deadline: string;
  status: 'pending' | 'submitted' | 'graded';
  description?: string;
  submissionContent?: string;
  fileUrl?: string;
  score?: number;
  comment?: string;
  courseId?: number;
}

const activeTab = ref('all')
const searchQuery = ref('')
const courseFilter = ref('')
const homeworkList = ref<Homework[]>([])
const allHomework = ref<Homework[]>([])
const courses = ref<Course[]>([])
const loading = ref(false)
const submitVisible = ref(false)
const detailVisible = ref(false)
const submitting = ref(false)
const selectedHomework = ref<Homework | null>(null)

const submitForm = ref({
  content: '',
  imageUrls: '',
  attachmentUrls: ''
})

const submitImageFiles = ref<any[]>([])
const submitImageUrls = ref<string[]>([])
const submitAttachmentFile = ref<any[]>([])
const submitAttachmentUrls = ref<string[]>([])

const pendingCount = computed(() => allHomework.value.filter(h => h.status === 'pending').length)
const submittedCount = computed(() => allHomework.value.filter(h => h.status !== 'pending').length)

async function fetchHomework() {
  try {
    loading.value = true
    const res = await StudentAPI.getMyHomework()
    const data = (res as unknown as Homework[]) || []
    
    allHomework.value = data.map(h => ({
      ...h,
      courseName: `课程 ${h.courseId || 0}`,
      status: (h.status as 'pending' | 'submitted' | 'graded') || 'pending'
    }))
    
    handleFilter()
  } catch (error) {
    console.error('获取作业失败:', error)
    ElMessage.error('获取作业列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchCourses() {
  try {
    const res = await StudentAPI.getMyCourses()
    courses.value = ((res as Course[]) || []).map(c => ({
      id: c.id,
      name: c.name || c.courseName || '未知课程'
    }))
  } catch (error) {
    console.error('获取课程失败:', error)
  }
}

function handleFilter() {
  let filtered = [...allHomework.value]

  if (activeTab.value !== 'all') {
    filtered = filtered.filter(h => h.status === activeTab.value)
  }

  if (courseFilter.value) {
    filtered = filtered.filter(h => h.courseName === courseFilter.value)
  }

  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    filtered = filtered.filter(h =>
      h.title.toLowerCase().includes(q) ||
      h.courseName.toLowerCase().includes(q)
    )
  }

  homeworkList.value = filtered
}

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
    case 'pending': return '待提交'
    case 'submitted': return '已提交'
    case 'graded': return '已批改'
    default: return '未知'
  }
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  try {
    return new Date(dateStr).toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    })
  } catch {
    return dateStr
  }
}

function openSubmitDialog(item: Homework) {
  selectedHomework.value = { ...item }
  submitForm.value = { content: '', fileUrl: '' }
  submitVisible.value = true
}

function viewDetails(item: Homework) {
  selectedHomework.value = { ...item }
  detailVisible.value = true
}

async function handleSubmit() {
  if (!selectedHomework.value) return
  if (!submitForm.value.content) {
    return ElMessage.warning('请填写作业内容')
  }

  try {
    submitting.value = true
    const submitData = {
      content: submitForm.value.content,
      imageUrls: submitImageUrls.value.join(','),
      attachmentUrls: submitAttachmentUrls.value.join(',')
    }
    await StudentAPI.submitHomework(selectedHomework.value.id, submitData)
    ElMessage.success('提交成功')
    submitVisible.value = false
    submitForm.value = { content: '', imageUrls: '', attachmentUrls: '' }
    submitImageUrls.value = []
    submitImageFiles.value = []
    submitAttachmentUrls.value = []
    submitAttachmentFile.value = []
    fetchHomework()
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage.error('提交失败')
  } finally {
    submitting.value = false
  }
}

// 图片上传成功
function handleImageUploadSuccess(response: any, file: any) {
  // FileController 返回 fileUrl，不是 url
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    submitImageUrls.value.push(url)
    submitImageFiles.value = []
  }
}

function handleImageUploadError(error: Error) {
  ElMessage.error('图片上传失败，请重试')
}

function handleAttachmentUploadSuccess(response: any, file: any) {
  // FileController 返回 fileUrl，不是 url
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    submitAttachmentUrls.value.push(url)
    submitAttachmentFile.value = []
    ElMessage.success('附件上传成功')
  }
}

function handleAttachmentUploadError(error: Error) {
  ElMessage.error('附件上传失败，请重试')
}

function removeSubmitImage(index: number) {
  submitImageUrls.value.splice(index, 1)
}

function removeSubmitAttachment(index: number) {
  submitAttachmentUrls.value.splice(index, 1)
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
  const isLt50M = file.size / 1024 / 1024 < 50
  if (!isLt50M) {
    ElMessage.error('附件大小不能超过50MB!')
    return false
  }

  const allowedTypes = [
    'application/zip',
    'application/x-rar-compressed',
    'application/x-7z-compressed',
    'application/pdf',
    'application/msword',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
  ]
  const ext = file.name.toLowerCase().slice(file.name.lastIndexOf('.'))
  const allowedExts = ['.zip', '.rar', '.7z', '.pdf', '.doc', '.docx']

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

onMounted(() => {
  fetchHomework()
  fetchCourses()
})
</script>

<style scoped>
.homework-management { padding-bottom: 40px; }

.page-header {
  background: linear-gradient(135deg, #1d39c4 0%, #409eff 100%);
  border-radius: 20px;
  padding: 40px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-content h1 { font-size: 32px; margin: 0 0 12px 0; }
.header-content p { font-size: 16px; opacity: 0.9; margin: 0; }

.header-stats { display: flex; align-items: center; gap: 40px; }
.stat-item { display: flex; flex-direction: column; align-items: center; }
.stat-item .val { font-size: 28px; font-weight: bold; }
.stat-item .lab { font-size: 13px; opacity: 0.8; margin-top: 4px; }

.filter-wrapper { display: flex; justify-content: space-between; align-items: center; }
.filter-actions { display: flex; gap: 16px; }
.status-tabs :deep(.el-tabs__header) { margin-bottom: 0; }
.status-tabs :deep(.el-tabs__nav-wrap::after) { display: none; }

.homework-card { border-radius: 16px; border: none; position: relative; overflow: hidden; }
.card-body { display: flex; justify-content: space-between; align-items: center; }

.homework-info { flex: 1; }
.title-row { display: flex; align-items: center; gap: 12px; margin-bottom: 8px; }
.homework-title { margin: 0; font-size: 18px; color: #262626; }
.course-name { font-size: 14px; color: #595959; margin: 0 0 12px 0; display: flex; align-items: center; gap: 6px; }
.meta-info { font-size: 12px; color: #8c8c8c; }
.deadline { display: flex; align-items: center; gap: 4px; }

.score-badge {
  position: absolute;
  top: 0;
  right: 0;
  background: #f6ffed;
  border-left: 1px solid #b7eb8f;
  border-bottom: 1px solid #b7eb8f;
  padding: 8px 16px;
  border-bottom-left-radius: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.score-badge .label { font-size: 11px; color: #52c41a; }
.score-badge .value { font-size: 20px; font-weight: bold; color: #52c41a; }

.submission-content { background: #f5f7fa; padding: 12px; border-radius: 8px; font-size: 14px; line-height: 1.6; }
.graded-info { background: #f6ffed; padding: 16px; border-radius: 8px; }
.score-row { margin-bottom: 8px; font-size: 16px; font-weight: bold; color: #52c41a; }
.score-row .value { margin-left: 8px; font-size: 24px; }

.submit-requirement { background: #fff7e6; padding: 12px 16px; border-radius: 8px; border: 1px solid #ffe7ba; }
.submit-requirement .label { font-weight: bold; color: #fa8c16; margin-bottom: 4px; font-size: 13px; }
.submit-requirement .content { font-size: 14px; color: #595959; line-height: 1.5; }

.mb-24 { margin-bottom: 24px; }
.mb-20 { margin-bottom: 20px; }
.mt-24 { margin-top: 24px; }
.mt-8 { margin-top: 8px; }

/* 上传组件样式 */
.image-uploader {
  margin-top: 8px;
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
</style>
