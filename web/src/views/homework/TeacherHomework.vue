<template>
  <div class="teacher-homework">
    <div class="page-header">
      <h2 class="page-title">作业管理</h2>
      <div class="header-actions">
        <el-button plain @click="goToCourses">
          <el-icon><Document /></el-icon>
          课程管理
        </el-button>
        <el-button type="primary" :icon="Plus" @click="handleCreate">布置新作业</el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="homework-tabs">
      <el-tab-pane label="作业列表" name="list">
        <el-card shadow="never">
          <el-table :data="homeworkList" v-loading="loading">
            <el-table-column prop="title" label="作业标题" min-width="150" />
            <el-table-column prop="courseName" label="所属课程" width="150" />
            <el-table-column prop="deadline" label="截止时间" width="180" />
            <el-table-column prop="submissionCount" label="提交人数" width="100">
              <template #default="{ row }">
                {{ row.submitted }}/{{ row.total }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.deadline)">
                  {{ getStatusText(row.deadline) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="viewSubmissions(row)">查看提交</el-button>
                <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
                <el-button
                  v-if="isExpired(row.deadline)"
                  link
                  type="success"
                  @click="handleActivate(row)"
                >
                  重新激活
                </el-button>
                <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="待批改" name="pending">
        <div class="pending-header">
          <span class="pending-count">共 {{ pendingSubmissions.length }} 份作业待批改</span>
        </div>
        <el-card shadow="never" v-if="pendingSubmissions.length > 0">
          <el-table :data="pendingSubmissions" v-loading="loading">
            <el-table-column prop="studentName" label="学生姓名" width="120" />
            <el-table-column prop="homeworkTitle" label="作业标题" min-width="150" />
            <el-table-column prop="courseName" label="课程名称" width="150" />
            <el-table-column prop="submittedAt" label="提交时间" width="180">
              <template #default="{ row }">
                {{ formatDate(row.submittedAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="openGradeDialog(row)">批改</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
        <el-empty v-else description="暂无待批改的作业" />
      </el-tab-pane>
    </el-tabs>

    <!-- Create/Edit Dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑作业' : '布置新作业'" width="600px">
      <el-form :model="homeworkForm" label-width="100px" label-position="top">
        <el-form-item label="作业标题" required>
          <el-input v-model="homeworkForm.title" placeholder="如：第一章课后练习" />
        </el-form-item>
        <el-form-item label="选择课程" required>
          <el-select v-model="homeworkForm.courseId" placeholder="请选择课程" style="width: 100%">
            <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="截止时间" required>
          <el-date-picker
            v-model="homeworkForm.deadline"
            type="datetime"
            placeholder="选择截止时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="作业要求">
          <el-input v-model="homeworkForm.content" type="textarea" :rows="4" placeholder="详细说明作业要求..." />
        </el-form-item>
        <el-form-item label="参考图片">
          <el-upload
            action="#"
            :auto-upload="true"
            :http-request="handleTeacherImageUpload"
            :on-error="handleTeacherImageError"
            :on-remove="removeTeacherImage"
            :limit="5"
            accept="image/*"
            :file-list="teacherImageFiles"
            list-type="picture-card"
          >
            <el-icon><Plus /></el-icon>
            <template #tip>
              <div class="el-upload__tip" style="color: #909399; font-size: 12px; margin-top: 4px;">
                支持上传最多5张图片，单张不超过10MB
              </div>
            </template>
          </el-upload>
        </el-form-item>

        <el-form-item label="参考附件">
          <el-upload
            action="#"
            :auto-upload="true"
            :http-request="handleTeacherAttachmentUpload"
            :on-error="handleTeacherAttachmentError"
            :on-remove="removeTeacherAttachment"
            :limit="5"
            accept=".pdf,.doc,.docx,.xlsx,.ppt,.pptx,.zip,.rar,.mp4,.mov,.avi,.mkv,.wmv"
            :file-list="teacherAttachmentFiles"
          >
            <el-button type="primary" plain size="small">上传附件</el-button>
            <template #tip>
              <div class="el-upload__tip" style="color: #909399; font-size: 12px; margin-top: 4px;">
                支持 PDF、Word、Excel、PPT、压缩包、视频等，最多5个文件，单个不超过 100MB
              </div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitHomework" :loading="submitting">发布</el-button>
      </template>
    </el-dialog>

    <!-- Grade Dialog -->
    <el-dialog v-model="gradeDialogVisible" title="批改作业" width="700px" class="grade-dialog">
      <div v-if="selectedSubmission" class="grade-content">
        <!-- 学生提交信息 -->
        <div class="submission-info">
          <div class="info-header">
            <el-icon class="info-icon"><User /></el-icon>
            <span class="student-name">{{ selectedSubmission.studentName }}</span>
            <el-tag size="small" type="info" class="homework-tag">{{ selectedSubmission.homeworkTitle }}</el-tag>
          </div>
          <div class="info-meta">
            <span class="meta-item">
              <el-icon><Timer /></el-icon>
              提交时间：{{ formatDate(selectedSubmission.submittedAt) }}
            </span>
          </div>
        </div>

        <!-- 学生提交的内容 -->
        <div class="submission-content-section">
          <div class="section-title">
            <el-icon><Document /></el-icon>
            <span>学生提交内容</span>
          </div>
          <div class="content-box">
            <div v-if="selectedSubmission.content" class="text-content">
              {{ selectedSubmission.content }}
            </div>
            <div v-else class="no-content">学生未填写文字描述</div>

            <!-- 学生提交的图片 -->
            <div v-if="selectedSubmission.imageUrls" class="image-section">
              <div class="image-list">
                <el-image
                  v-for="(url, index) in getImageList(selectedSubmission.imageUrls)"
                  :key="index"
                  :src="url"
                  :preview-src-list="getImageList(selectedSubmission.imageUrls)"
                  fit="cover"
                  class="submitted-image"
                />
              </div>
            </div>

            <!-- 学生提交的附件 -->
            <div v-if="selectedSubmission.attachmentUrls" class="attachment-section">
              <div class="attachment-list">
                <div
                  v-for="(url, index) in getAttachmentList(selectedSubmission.attachmentUrls)"
                  :key="index"
                  class="attachment-item"
                >
                  <el-icon class="attachment-icon"><Document /></el-icon>
                  <span class="attachment-name">{{ getOriginalFileName(selectedSubmission.attachmentUrls, selectedSubmission.originalAttachmentNames, index) || getFileName(url) }}</span>
                  <el-link type="primary" :href="extractUrl(url)" target="_blank" class="attachment-link">
                    <el-icon><Download /></el-icon> 下载
                  </el-link>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 评分表单 -->
        <div class="grade-form-section">
          <div class="section-title">
            <el-icon><EditPen /></el-icon>
            <span>评分</span>
          </div>
          <el-form :model="gradeForm" label-width="100px">
            <el-form-item label="满分">
              <span class="max-score">{{ selectedSubmission.maxScore }} 分</span>
            </el-form-item>
            <el-form-item label="得分" required>
              <el-input-number
                v-model="gradeForm.score"
                :min="0"
                :max="selectedSubmission.maxScore || 100"
                :precision="0"
                controls-position="right"
                class="score-input"
              />
              <span class="score-unit">分</span>
            </el-form-item>
            <el-form-item label="评语">
              <el-input
                v-model="gradeForm.comment"
                type="textarea"
                :rows="4"
                placeholder="请输入评语..."
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </el-form>
        </div>
      </div>
      <template #footer>
        <el-button @click="gradeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitGrade" :loading="grading" :disabled="!gradeForm.score">
          提交评分
        </el-button>
      </template>
    </el-dialog>

    <!-- 查看提交对话框 -->
    <el-dialog v-model="viewSubmissionsVisible" :title="`查看提交：${selectedHomeworkForView?.title}`" width="900px" class="view-submissions-dialog">
      <div v-if="submissionsData" class="submissions-overview">
        <div class="overview-item">
          <span class="overview-label">课程：</span>
          <span class="overview-value">{{ submissionsData.courseName }}</span>
        </div>
        <div class="overview-item">
          <span class="overview-label">截止时间：</span>
          <span class="overview-value">{{ formatDate(submissionsData.deadline) }}</span>
        </div>
        <div class="overview-item">
          <span class="overview-label">提交统计：</span>
          <span class="overview-value">
            共 {{ submissionsData.totalSubmissions }} 份， 已批改 {{ submissionsData.gradedCount }} 份，待批改 {{ submissionsData.pendingCount }} 份
          </span>
        </div>
      </div>

      <el-table :data="submissionsData?.submissions || []" v-loading="viewSubmissionsLoading" style="width: 100%">
        <el-table-column prop="studentName" label="学生姓名" width="120" />
        <el-table-column prop="submittedAt" label="提交时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.submittedAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'graded' ? 'success' : 'warning'">
              {{ row.status === 'graded' ? '已批改' : '待批改' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="分数" width="100">
          <template #default="{ row }">
            {{ row.score !== undefined && row.score !== null ? row.score + ' 分' : '-' }}
          </template>
        </el-table-column>
        <el-table-column label="内容" min-width="200">
          <template #default="{ row }">
            <div class="submission-preview">
              <div v-if="row.content" class="content-text">{{ row.content.substring(0, 50) }}{{ row.content.length > 50 ? '...' : '' }}</div>
              <div v-else class="no-content">无文字内容</div>
              <div v-if="row.imageUrls" class="image-hint">
                <el-icon><Picture /></el-icon> {{ getImageList(row.imageUrls).length }} 张图片
              </div>
              <div v-if="row.attachmentUrls" class="attachment-hint">
                <el-icon><Document /></el-icon> {{ getAttachmentList(row.attachmentUrls).length }} 个附件
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="viewSubmissionDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 提交详情查看对话框 -->
    <el-dialog v-model="submissionDetailVisible" :title="`学生提交详情：${selectedSubmissionDetail?.studentName}`" width="800px" class="submission-detail-dialog">
      <div v-if="selectedSubmissionDetail" class="detail-content">
        <div class="detail-header">
          <div class="detail-info">
            <span class="info-item">
              <el-icon><Timer /></el-icon>
              提交时间：{{ formatDate(selectedSubmissionDetail.submittedAt) }}
            </span>
            <span class="info-item">
              <el-tag :type="selectedSubmissionDetail.status === 'graded' ? 'success' : 'warning'" size="small">
                {{ selectedSubmissionDetail.status === 'graded' ? '已批改' : '待批改' }}
              </el-tag>
            </span>
            <span v-if="selectedSubmissionDetail.score !== undefined && selectedSubmissionDetail.score !== null" class="info-item score-display">
              得分：<strong>{{ selectedSubmissionDetail.score }}</strong> / {{ submissionsData?.maxScore || 100 }} 分
            </span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">
            <el-icon><Document /></el-icon>
            <span>提交内容</span>
          </div>
          <div class="detail-box">
            <div v-if="selectedSubmissionDetail.content" class="content-full">{{ selectedSubmissionDetail.content }}</div>
            <div v-else class="no-content">学生未填写文字描述</div>

            <div v-if="selectedSubmissionDetail.imageUrls" class="image-gallery">
              <el-image
                v-for="(url, index) in getImageList(selectedSubmissionDetail.imageUrls)"
                :key="index"
                :src="url"
                :preview-src-list="getImageList(selectedSubmissionDetail.imageUrls)"
                fit="contain"
                class="detail-image"
              />
            </div>

            <div v-if="selectedSubmissionDetail.attachmentUrls" class="attachment-list">
              <div
                v-for="(url, index) in getAttachmentList(selectedSubmissionDetail.attachmentUrls)"
                :key="index"
                class="attachment-item"
              >
                <el-icon class="attachment-icon"><Document /></el-icon>
                <span class="attachment-name">{{ getOriginalFileName(selectedSubmissionDetail.attachmentUrls, selectedSubmissionDetail.originalAttachmentNames, index) || getFileName(url) }}</span>
                <el-link type="primary" :href="extractUrl(url)" target="_blank" class="download-link">
                  <el-icon><Download /></el-icon> 下载
                </el-link>
              </div>
            </div>
          </div>
        </div>

        <div v-if="selectedSubmissionDetail.comment" class="detail-section">
          <div class="section-title">
            <el-icon><EditPen /></el-icon>
            <span>教师评语</span>
          </div>
          <div class="comment-box">
            {{ selectedSubmissionDetail.comment }}
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="submissionDetailVisible = false">关闭</el-button>
        <el-button v-if="selectedSubmissionDetail?.status !== 'graded'" type="primary" @click="gradeFromDetail">
          去批改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Document, User, Timer, EditPen, Download, Picture } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as TeacherAPI from '@/api/teacher'
import * as HomeworkAPI from '@/api/homework'
import { uploadFile } from '@/api/file'

const router = useRouter()

const activeTab = ref('list')
const loading = ref(false)
const submitting = ref(false)
const grading = ref(false)
const dialogVisible = ref(false)
const gradeDialogVisible = ref(false)
const viewSubmissionsVisible = ref(false)
const submissionDetailVisible = ref(false)
const viewSubmissionsLoading = ref(false)
const isEdit = ref(false)

const selectedHomeworkForView = ref<HomeworkItem | null>(null)
const submissionsData = ref<any>(null)
const selectedSubmissionDetail = ref<any>(null)

interface HomeworkItem {
  id: number;
  title: string;
  courseName: string;
  deadline: string;
  submitted: number;
  total: number;
}

interface PendingSubmission {
  id: number;
  homeworkId: number;
  studentId: number;
  studentName: string;
  homeworkTitle: string;
  courseName: string;
  content?: string;
  imageUrls?: string;
  attachmentUrls?: string;
  originalAttachmentNames?: string;
  submittedAt: string;
  status: string;
  maxScore: number;
}

interface CourseItem {
  id: number;
  name: string;
}

const homeworkList = ref<HomeworkItem[]>([])
const pendingSubmissions = ref<PendingSubmission[]>([])
const courses = ref<CourseItem[]>([])
const selectedSubmission = ref<PendingSubmission | null>(null)

const homeworkForm = reactive({
  id: undefined as number | undefined,
  title: '',
  courseId: '' as string | number,
  deadline: '',
  content: '',
  attachmentUrl: ''
})

const gradeForm = reactive({
  score: 0,
  comment: ''
})

// 老师上传的附件URL和原始文件名（支持多个）
const teacherAttachmentUrls = ref<string[]>([])
const teacherAttachmentOriginalNames = ref<string[]>([])
const teacherAttachmentFiles = ref<any[]>([])

// 老师上传的图片URL（支持多个）
const teacherImageUrls = ref<string[]>([])
const teacherImageFiles = ref<any[]>([])

// 老师附件上传失败
const handleTeacherAttachmentError = (error: Error) => {
  console.error('[老师附件] 上传失败:', error)
  ElMessage.error('附件上传失败，请重试')
}

// 移除老师上传的附件
const removeTeacherAttachment = (file: any) => {
  const index = teacherAttachmentFiles.value.findIndex(f => f.uid === file.uid)
  if (index > -1) {
    teacherAttachmentUrls.value.splice(index, 1)
    teacherAttachmentOriginalNames.value.splice(index, 1)
    teacherAttachmentFiles.value.splice(index, 1)
  }
}

// 老师附件上传处理
const handleTeacherAttachmentUpload = async (options: any) => {
  const { file, onSuccess, onError } = options
  console.log('[老师附件] 开始上传:', file.name)

  try {
    const res = await uploadFile(file, 'homework')
    console.log('[老师附件] 上传响应:', JSON.stringify(res))

    const fileUrl = (res as any)?.fileUrl
    const originalFilename = (res as any)?.originalFilename || file.name

    console.log('[老师附件] fileUrl:', fileUrl, 'originalFilename:', originalFilename)

    if (fileUrl) {
      teacherAttachmentUrls.value.push(fileUrl)
      teacherAttachmentOriginalNames.value.push(originalFilename)
      teacherAttachmentFiles.value.push({ name: originalFilename, url: fileUrl, uid: file.uid })
      onSuccess(res)
      ElMessage.success('附件上传成功')
    } else {
      console.error('[老师附件] 响应中没有 fileUrl:', res)
      throw new Error('上传失败：未返回文件URL')
    }
  } catch (error) {
    console.error('[老师附件] 上传失败:', error)
    onError(error as any)
    ElMessage.error('附件上传失败，请重试')
  }
}

// 老师图片上传失败
const handleTeacherImageError = (error: Error) => {
  console.error('[老师图片] 上传失败:', error)
  ElMessage.error('图片上传失败，请重试')
}

// 移除老师上传的图片
const removeTeacherImage = (file: any) => {
  const index = teacherImageFiles.value.findIndex(f => f.uid === file.uid)
  if (index > -1) {
    teacherImageUrls.value.splice(index, 1)
    teacherImageFiles.value.splice(index, 1)
  }
}

// 老师图片上传处理
const handleTeacherImageUpload = async (options: any) => {
  const { file, onSuccess, onError } = options
  console.log('[老师图片] 开始上传:', file.name)

  try {
    const res = await uploadFile(file, 'homework')
    console.log('[老师图片] 上传响应:', JSON.stringify(res))

    const fileUrl = (res as any)?.fileUrl

    if (fileUrl) {
      teacherImageUrls.value.push(fileUrl)
      teacherImageFiles.value.push({ name: file.name, url: fileUrl, uid: file.uid })
      onSuccess(res)
      ElMessage.success('图片上传成功')
    } else {
      throw new Error('上传失败：未返回文件URL')
    }
  } catch (error) {
    console.error('[老师图片] 上传失败:', error)
    onError(error as any)
    ElMessage.error('图片上传失败，请重试')
  }
}

const getStatusType = (deadline: string): string => {
  return new Date(deadline) > new Date() ? 'success' : 'info'
}

const getStatusText = (deadline: string): string => {
  return new Date(deadline) > new Date() ? '进行中' : '已截止'
}

const isExpired = (deadline: string): boolean => {
  return new Date(deadline) < new Date()
}

const formatDateTimeForBackend = (date: Date | string): string => {
  if (!date) return ''
  if (typeof date === 'string') return date
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:00`
}

const formatDate = (dateStr: string): string => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const getImageList = (urls: string): string[] => {
  if (!urls) return []
  return urls.split(',').filter(u => u.trim())
}

const getAttachmentList = (urls: string): string[] => {
  if (!urls) return []
  return urls.split(',').filter(u => u.trim())
}

const getFileName = (url: string): string => {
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
const extractUrl = (url: string): string => {
  if (!url) return ''
  try {
    const fileInfo = JSON.parse(url)
    return fileInfo.url || url
  } catch {
    return url
  }
}

// 根据索引获取原始文件名
const getOriginalFileName = (attachmentUrls: string | undefined, originalNames: string | undefined, index: number): string => {
  if (!originalNames) return ''
  const names = originalNames.split(',')
  return names[index]?.trim() || ''
}

const fetchData = async () => {
  loading.value = true
  try {
    const coursesRes = await TeacherAPI.getMyCourses()
    courses.value = (coursesRes as unknown as CourseItem[]) || []

    const homeworkPromises = courses.value.map(c => TeacherAPI.getCourseHomework(c.id))
    const homeworkResults = await Promise.all(homeworkPromises)

    homeworkList.value = homeworkResults.flatMap((res, index) => {
      const list = (res as { list?: unknown[] })?.list || (res as unknown[]) || []
      const course = courses.value[index]
      if (!course) return []
      return (Array.isArray(list) ? list : []).map((h: any) => ({
        id: h.id,
        title: h.title,
        courseName: h.courseName || course.name,
        deadline: h.deadline,
        submitted: h.submissionCount || 0,
        total: 30
      }))
    })

    const pendingRes = await TeacherAPI.getPendingGradingSubmissions()
    console.log('[作业管理] 待批改列表 API 返回:', pendingRes)
    pendingSubmissions.value = (pendingRes as unknown as PendingSubmission[]) || []
    console.log('[作业管理] 待批改列表数量:', pendingSubmissions.value.length)
  } catch (error) {
    console.error('获取数据失败:', error)
    ElMessage.error('获取数据失败')
  } finally {
    loading.value = false
  }
}

const handleCreate = () => {
  isEdit.value = false
  Object.assign(homeworkForm, { id: undefined, title: '', courseId: '', deadline: '', content: '' })
  teacherAttachmentUrls.value = []
  teacherAttachmentOriginalNames.value = []
  teacherAttachmentFiles.value = []
  teacherImageUrls.value = []
  teacherImageFiles.value = []
  dialogVisible.value = true
}

const handleEdit = (row: HomeworkItem) => {
  isEdit.value = true
  Object.assign(homeworkForm, row)
  dialogVisible.value = true
}

const submitHomework = async () => {
  if (!homeworkForm.title || !homeworkForm.courseId || !homeworkForm.deadline) {
    ElMessage.warning('请填写完整信息')
    return
  }

  const deadline = formatDateTimeForBackend(homeworkForm.deadline)
  const submitData = {
    title: homeworkForm.title,
    description: homeworkForm.content,
    deadline: deadline,
    maxScore: 100,
    attachmentUrls: teacherAttachmentUrls.value.join(','),
    attachmentOriginalNames: teacherAttachmentOriginalNames.value.join(','),
    imageUrls: teacherImageUrls.value.join(',')
  }
  console.log('Submitting homework:', JSON.stringify(submitData, null, 2))

  submitting.value = true
  try {
    if (isEdit.value) {
      await TeacherAPI.updateHomework(homeworkForm.id!, {
        title: homeworkForm.title,
        description: homeworkForm.content,
        deadline: deadline,
        attachmentUrls: teacherAttachmentUrls.value.join(','),
        attachmentOriginalNames: teacherAttachmentOriginalNames.value.join(','),
        imageUrls: teacherImageUrls.value.join(',')
      })
      ElMessage.success('修改成功')
    } else {
      const result = await TeacherAPI.assignHomework(Number(homeworkForm.courseId), {
        title: homeworkForm.title,
        description: homeworkForm.content,
        deadline: deadline,
        maxScore: 100,
        attachmentUrls: teacherAttachmentUrls.value.join(','),
        attachmentOriginalNames: teacherAttachmentOriginalNames.value.join(','),
        imageUrls: teacherImageUrls.value.join(',')
      })
      console.log('Homework created:', result)
      ElMessage.success('发布成功！学生将收到作业通知')
    }
    dialogVisible.value = false
    teacherAttachmentUrls.value = []
    teacherAttachmentOriginalNames.value = []
    teacherAttachmentFiles.value = []
    teacherImageUrls.value = []
    teacherImageFiles.value = []
    fetchData()
  } catch (error) {
    console.error('Submit error:', error)
    ElMessage.error('操作失败: ' + (error as any)?.response?.data?.error || '未知错误')
  } finally {
    submitting.value = false
  }
}

const handleDelete = (row: HomeworkItem) => {
  ElMessageBox.confirm('确定要删除该作业吗？', '警告', { type: 'warning' }).then(async () => {
    try {
      await TeacherAPI.deleteHomework(row.id)
      ElMessage.success('已删除')
      fetchData()
    } catch {
      ElMessage.error('删除失败')
    }
  })
}

const handleActivate = async (row: HomeworkItem) => {
  try {
    await HomeworkAPI.updateHomework(row.id, { isActive: true })
    ElMessage.success('作业已重新激活，学生可以继续提交')
    fetchData()
  } catch {
    ElMessage.error('激活失败')
  }
}

const viewSubmissions = async (row: HomeworkItem) => {
  selectedHomeworkForView.value = row
  viewSubmissionsVisible.value = true
  viewSubmissionsLoading.value = true
  
  try {
    const res = await TeacherAPI.getHomeworkAllSubmissions(row.id)
    submissionsData.value = res as any
    console.log('[查看提交] 获取成功:', submissionsData.value)
  } catch (error) {
    console.error('获取提交列表失败:', error)
    ElMessage.error('获取提交列表失败')
  } finally {
    viewSubmissionsLoading.value = false
  }
}

const viewSubmissionDetail = async (row: any) => {
  // 在查看详情前先刷新数据，确保显示最新提交内容
  if (submissionsData.value?.submissions) {
    try {
      const res = await TeacherAPI.getHomeworkAllSubmissions(selectedHomeworkForView.value?.id || row.homeworkId)
      submissionsData.value = res as any
      // 从刷新后的数据中找到对应的提交
      const updatedRow = submissionsData.value.submissions.find((s: any) => s.id === row.id)
      if (updatedRow) {
        selectedSubmissionDetail.value = updatedRow
        console.log('[查看详情] 已刷新数据:', updatedRow)
      } else {
        selectedSubmissionDetail.value = row
      }
    } catch (error) {
      console.error('[查看详情] 刷新数据失败:', error)
      selectedSubmissionDetail.value = row
    }
  } else {
    selectedSubmissionDetail.value = row
  }
  submissionDetailVisible.value = true
}

const gradeFromDetail = () => {
  if (selectedSubmissionDetail.value) {
    console.log('[gradeFromDetail] selectedSubmissionDetail:', selectedSubmissionDetail.value)
    console.log('[gradeFromDetail] pendingSubmissions:', pendingSubmissions.value.map(p => ({ id: p.id, studentName: p.studentName })))
    
    submissionDetailVisible.value = false
    // 找到对应的待批改记录并打开批改对话框
    const pendingItem = pendingSubmissions.value.find(p => p.id === selectedSubmissionDetail.value.id)
    console.log('[gradeFromDetail] pendingItem found:', pendingItem)
    
    if (pendingItem) {
      openGradeDialog(pendingItem)
    } else {
      ElMessage.warning('该提交不在待批改列表中')
    }
  }
}

const openGradeDialog = (row: PendingSubmission) => {
  console.log('[openGradeDialog] row.id:', row.id, 'studentName:', row.studentName)
  selectedSubmission.value = row
  console.log('[批改] 打开批改对话框，学生提交内容:', {
    id: row.id,
    content: row.content,
    imageUrls: row.imageUrls,
    attachmentUrls: row.attachmentUrls
  })
  gradeForm.score = 0
  gradeForm.comment = ''
  gradeDialogVisible.value = true
}

const submitGrade = async () => {
  if (!selectedSubmission.value) {
    console.error('[批改] selectedSubmission is null')
    return
  }
  
  const submissionIdToGrade = selectedSubmission.value.id
  const homeworkIdBeingViewed = selectedHomeworkForView.value?.id
  const studentName = selectedSubmission.value.studentName
  
  console.log('[批改] 开始批改 submissionId:', submissionIdToGrade)
  console.log('[批改] 当前查看的作业ID:', homeworkIdBeingViewed)
  console.log('[批改] 学生:', studentName)
  console.log('[批改] 分数:', gradeForm.score)
  console.log('[批改] 评语:', gradeForm.comment)
  
  if (gradeForm.score < 0 || gradeForm.score > (selectedSubmission.value.maxScore || 100)) {
    ElMessage.warning('请输入有效的分数')
    return
  }

  grading.value = true
  try {
    await TeacherAPI.gradeSubmission(submissionIdToGrade, {
      score: gradeForm.score,
      comment: gradeForm.comment
    })

    ElMessage.success('批改成功！已通知学生')
    gradeDialogVisible.value = false
    
    console.log('[批改] 准备刷新数据...')
    
    // 先清空数据，确保刷新
    submissionsData.value = null
    selectedSubmissionDetail.value = null
    
    // 刷新待批改列表
    await fetchData()
    console.log('[批改] fetchData 完成, pendingSubmissions:', pendingSubmissions.value.length)
    
    // 如果当前在查看某个作业的提交列表，需要刷新该列表
    if (viewSubmissionsVisible.value && homeworkIdBeingViewed) {
      console.log('[批改] 刷新查看提交列表, homeworkId:', homeworkIdBeingViewed)
      await viewSubmissions({ id: homeworkIdBeingViewed } as HomeworkItem)
      
      // 重新设置 selectedSubmissionDetail，从新数据中找到对应的提交
      if (submissionsData.value?.submissions) {
        const updatedSubmission = submissionsData.value.submissions.find(
          (s: any) => s.id === submissionIdToGrade
        )
        if (updatedSubmission) {
          selectedSubmissionDetail.value = updatedSubmission
          console.log('[批改] 更新 selectedSubmissionDetail:', selectedSubmissionDetail.value)
        }
      }
    }
    
    console.log('[批改] 最终检查 - pendingSubmissions:', pendingSubmissions.value.length)
    
  } catch (error) {
    console.error('Grade error:', error)
    ElMessage.error('批改失败: ' + (error as any)?.message || '未知错误')
  } finally {
    grading.value = false
  }
}

const goToCourses = () => {
  router.push('/teacher/lectures')
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.homework-tabs {
  background: #fff;
  padding: 20px;
  border-radius: 12px;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.pending-header {
  margin-bottom: 16px;
}

.pending-count {
  font-size: 14px;
  color: #606266;
}

.grade-dialog :deep(.el-dialog) {
  border-radius: 12px;
}

.grade-content {
  padding: 0;
}

.submission-info {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 20px;
}

.info-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.info-icon {
  font-size: 20px;
  color: #409eff;
}

.student-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.homework-tag {
  margin-left: auto;
}

.info-meta {
  display: flex;
  gap: 20px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

.meta-item .el-icon {
  color: #909399;
}

.submission-content-section,
.grade-form-section {
  margin-bottom: 24px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #e4e7ed;
}

.section-title .el-icon {
  color: #409eff;
}

.content-box {
  background: #fafafa;
  border-radius: 8px;
  padding: 16px;
  border: 1px solid #e4e7ed;
}

.text-content {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}

.no-content {
  font-size: 14px;
  color: #909399;
  font-style: italic;
}

.image-section {
  margin-top: 16px;
}

.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.submitted-image {
  width: 120px;
  height: 120px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s ease;
}

.submitted-image:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.attachment-section {
  margin-top: 16px;
}

.attachment-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: #fff;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
}

.attachment-icon {
  font-size: 18px;
  color: #409eff;
}

.attachment-name {
  flex: 1;
  font-size: 13px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attachment-link {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

.max-score {
  font-size: 14px;
  color: #909399;
}

.score-input {
  width: 150px;
}

.score-unit {
  margin-left: 8px;
  font-size: 14px;
  color: #606266;
}

/* 查看提交对话框样式 */
.view-submissions-dialog :deep(.el-dialog) {
  border-radius: 12px;
}

.submissions-overview {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  background: #f5f7fa;
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 20px;
}

.overview-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.overview-label {
  font-size: 13px;
  color: #909399;
}

.overview-value {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.submission-preview {
  font-size: 13px;
}

.content-text {
  color: #606266;
  line-height: 1.5;
  margin-bottom: 8px;
}

.no-content {
  color: #c0c4cc;
  font-style: italic;
}

.image-hint,
.attachment-hint {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

/* 提交详情对话框样式 */
.submission-detail-dialog :deep(.el-dialog) {
  border-radius: 12px;
}

.detail-content {
  padding: 0;
}

.detail-header {
  margin-bottom: 20px;
}

.detail-info {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 20px;
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 8px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

.info-item .el-icon {
  color: #909399;
}

.score-display {
  font-size: 15px;
  color: #67C23A;
}

.score-display strong {
  font-size: 20px;
}

.detail-section {
  margin-bottom: 20px;
}

.detail-section .section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #e4e7ed;
}

.detail-section .section-title .el-icon {
  color: #409eff;
}

.detail-box {
  background: #fafafa;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 16px;
}

.content-full {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}

.image-gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
}

.detail-image {
  width: 150px;
  height: 150px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s ease;
}

.detail-image:hover {
  transform: scale(1.02);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.comment-box {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 16px;
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
}

.download-link {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

</style>
