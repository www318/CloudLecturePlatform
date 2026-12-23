<template>
  <div class="lectures-container">
    <!-- Search & Filter Bar -->
    <el-card shadow="never" class="filter-card">
      <div class="filter-header">
        <div class="left">
          <el-input
            v-model="searchQuery"
            placeholder="搜索讲义名称、文件名或标签..."
            :prefix-icon="Search"
            style="width: 320px"
            clearable
            @keyup.enter="refreshList"
          />
          <el-button :icon="Filter" @click="showAdvancedFilter = !showAdvancedFilter" class="ml-10">
            高级筛选
            <el-icon class="el-icon--right"><ArrowDown v-if="!showAdvancedFilter"/><ArrowUp v-else /></el-icon>
          </el-button>
        </div>
        <div class="right">
          <el-button plain @click="goToHomework">
            <el-icon><EditPen /></el-icon>
            作业管理
          </el-button>
          <el-button type="primary" :icon="Upload" @click="uploadDialogVisible = true">上传讲义</el-button>
          <el-button :icon="Refresh" circle @click="refreshList" />
        </div>
      </div>

      <el-collapse-transition>
        <div v-show="showAdvancedFilter" class="advanced-filter">
          <el-form :inline="true" size="default">
            <el-form-item label="课程分类">
              <el-select v-model="filter.category" placeholder="请选择" style="width: 160px">
                <el-option label="计算机/本科" value="1" />
                <el-option label="软件工程" value="2" />
              </el-select>
            </el-form-item>
            <el-form-item label="分享状态">
              <el-checkbox-group v-model="filter.status">
                <el-checkbox value="published">已发布</el-checkbox>
                <el-checkbox value="unshared">未分享</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            <el-form-item label="更新时间">
              <el-date-picker v-model="filter.date" type="daterange" range-separator="-" style="width: 240px" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" link>重置筛选</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-collapse-transition>
    </el-card>

    <!-- Main Content -->
    <div class="content-wrapper mt-20">
      <div class="view-header">
        <div class="view-info">
          <span class="total-text">全部讲义 ({{ lectures.length }})</span>
          <el-divider direction="vertical" />
          <el-radio-group v-model="viewMode" size="small">
            <el-radio-button value="table"><el-icon><Menu /></el-icon></el-radio-button>
            <el-radio-button value="card"><el-icon><Grid /></el-icon></el-radio-button>
          </el-radio-group>
        </div>
        <div class="view-sort">
          <span>排序方式：</span>
          <el-select v-model="sortBy" size="small" style="width: 120px">
            <el-option label="最近更新" value="update" />
            <el-option label="访问最多" value="views" />
            <el-option label="文件大小" value="size" />
          </el-select>
        </div>
      </div>

      <!-- Table View -->
      <el-card v-if="viewMode === 'table'" shadow="never" class="table-card mt-10">
        <el-table
          :data="lectures"
          style="width: 100%"
          @selection-change="handleSelectionChange"
          highlight-current-row
        >
          <el-table-column type="selection" width="50" />
          <el-table-column label="讲义封面" width="90">
            <template #default="{ row }">
              <div class="table-cover">
                <el-image :src="row.cover" fit="cover" />
                <div class="format-tag">{{ row.format }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="基本信息" min-width="250">
            <template #default="{ row }">
              <div class="info-cell">
                <div class="title-row">
                  <span class="lecture-title" @click="handlePreview(row)">{{ row.title }}</span>
                  <el-tag v-if="row.isNew" size="small" type="danger" effect="dark" class="ml-4">NEW</el-tag>
                </div>
                <div class="tag-row">
                  <el-tag v-for="t in row.tags" :key="t" size="small" class="mr-4">{{ t }}</el-tag>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="version" label="当前版本" width="100">
            <template #default="{ row }">
              <el-tooltip content="点击查看历史版本" placement="top">
                <el-button link type="primary" @click="showVersionHistory(row)">{{ row.version }}</el-button>
              </el-tooltip>
            </template>
          </el-table-column>
          <el-table-column label="活跃数据" width="180">
            <template #default="{ row }">
              <div class="data-cell">
                <div class="data-item"><el-icon><View /></el-icon> {{ row.views }}</div>
                <div class="data-item"><el-icon><ChatDotSquare /></el-icon> {{ row.comments }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="审核状态" width="100">
            <template #default="{ row }">
              <el-tag :type="getApprovalStatusType(row.status)" size="small">
                {{ getApprovalStatusText(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <div class="action-btns">
                <el-button link type="primary" :icon="View" @click="handlePreview(row)">预览</el-button>
                <el-button link type="primary" :icon="MagicStick" @click="handleOnlineEdit(row)">在线修改</el-button>
                <el-button link type="primary" :icon="Edit" @click="handleEdit(row)">属性</el-button>
                <el-dropdown trigger="click">
                  <el-button link type="primary" :icon="MoreFilled" />
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item :icon="Share" @click="handleShare(row)">分享讲义</el-dropdown-item>
                      <el-dropdown-item :icon="Download" @click="handleDownload(row)">下载源文件</el-dropdown-item>
                      <el-dropdown-item :icon="VideoCamera" @click="openAddVideoDialog(row)">补发视频</el-dropdown-item>
                      <el-dropdown-item divided type="danger" :icon="Delete" @click="handleDelete(row)">彻底删除</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- Card View -->
      <div v-else class="card-grid mt-10">
        <el-row :gutter="20">
          <el-col v-for="item in lectures" :key="item.id" :span="6">
            <el-card shadow="hover" class="lecture-card" :body-style="{ padding: '0px' }">
              <div class="card-media">
                <template v-if="isVideoLecture(item)">
                  <div 
                    class="video-preview-container"
                    @mouseenter="playVideo(item, $event)"
                    @mouseleave="pauseVideo(item, $event)"
                  >
                    <el-image v-if="item.cover" :src="item.cover" fit="cover" class="main-img" />
                    <div class="has-video-badge">
                      <el-icon><VideoCamera /></el-icon>
                      <span>含视频</span>
                    </div>
                    <video
                      v-if="getFirstVideoUrl(item)"
                      :src="getFirstVideoUrl(item)"
                      class="video-thumbnail"
                      muted
                      preload="metadata"
                      @loadedmetadata="(e) => console.log('[Teacher Video] Metadata loaded:', (e.target as HTMLVideoElement)?.src)"
                      @error="(e) => console.error('[Teacher Video] Error loading:', (e.target as HTMLVideoElement)?.src)"
                    />
                    <div class="video-overlay">
                      <el-icon :size="48" class="play-icon"><VideoPlay /></el-icon>
                    </div>
                  </div>
                </template>
                <template v-else>
                  <el-image :src="item.cover" fit="cover" class="main-img" />
                </template>
                <div class="card-overlay">
                  <el-button type="primary" circle :icon="View" @click="handlePreview(item)" />
                  <el-button type="success" circle :icon="Edit" @click="handleEdit(item)" />
                </div>
                <div class="format-badge">
                  <el-icon v-if="isVideoLecture(item)"><VideoCamera /></el-icon>
                  <span>{{ item.format }}</span>
                </div>
              </div>
              <div class="card-body">
                <h4 class="card-title">{{ item.title }}</h4>
                <div class="card-meta">
                  <span>{{ item.version }}</span>
                  <span>{{ item.views }} 访问</span>
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </div>
    </div>

    <!-- Pagination -->
    <div class="pagination-container mt-30" v-if="total > pageSize">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        layout="prev, pager, next"
        :total="total"
        @current-change="refreshList"
        background
        class="youth-pagination"
      />
    </div>

    <!-- Batch Action Float Bar -->
    <transition name="el-zoom-in-bottom">
      <div v-if="selection.length > 0" class="batch-bar">
        <div class="selection-info">已选择 <b>{{ selection.length }}</b> 份讲义</div>
        <div class="batch-actions">
          <el-button type="primary" :icon="Share">批量分享</el-button>
          <el-button type="warning" :icon="FolderOpened">转移分类</el-button>
          <el-button type="danger" :icon="Delete">批量删除</el-button>
          <el-divider direction="vertical" />
          <el-button link @click="clearSelection">取消选择</el-button>
        </div>
      </div>
    </transition>

    <!-- Upload Dialog -->
    <el-dialog
      v-model="uploadDialogVisible"
      title="上传新讲义"
      width="600px"
      @closed="resetUploadForm"
    >
      <el-form :model="uploadForm" label-width="100px" label-position="top">
        <el-form-item label="讲义文档" required>
          <el-upload
            class="lecture-uploader"
            drag
            action="#"
            :auto-upload="false"
            :on-change="handleFileChange"
            :limit="1"
            accept=".pdf,.ppt,.pptx,.doc,.docx,.xls,.xlsx"
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              将文件拖到此处，或 <em>点击上传</em>
              <div class="el-upload__tip">支持 PDF, Word, PPT, Excel (≤50MB)</div>
            </div>
          </el-upload>
        </el-form-item>

        <el-form-item label="配套视频 (可选，可多选)">
          <el-upload
            class="lecture-uploader"
            drag
            action="#"
            :auto-upload="false"
            :on-change="handleVideoChange"
            :limit="10"
            multiple
            accept=".mp4,.mov,.avi,.mkv,.wmv"
          >
            <el-icon class="el-icon--upload"><VideoCamera /></el-icon>
            <div class="el-upload__text">
              将视频拖到此处，或 <em>点击上传</em>
              <div class="el-upload__tip">支持 MP4, MOV, AVI, MKV, WMV，单个视频≤500MB，最多10个</div>
            </div>
          </el-upload>
          <div v-if="uploadForm.videoFiles.length > 0" class="video-list">
            <div v-for="(file, index) in uploadForm.videoFiles" :key="index" class="video-item">
              <el-icon><VideoPlay /></el-icon>
              <span class="video-name">{{ file.name }}</span>
              <el-icon class="video-remove" @click="removeVideoFile(index)"><Close /></el-icon>
            </div>
          </div>
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="讲义标题" required>
              <el-input v-model="uploadForm.title" placeholder="如：Java核心技术卷一" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="选择课程" required>
              <el-select
                v-model="uploadForm.courseId"
                placeholder="选择课程"
                style="width: 100%"
                @change="handleCourseChange"
              >
                <el-option
                  v-for="course in courses"
                  :key="course.id"
                  :label="course.name"
                  :value="course.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="指定班级">
              <el-select
                v-model="uploadForm.classId"
                placeholder="可选：指定班级可见"
                style="width: 100%"
                clearable
              >
                <el-option
                  v-for="cls in classes"
                  :key="cls.id"
                  :label="cls.name"
                  :value="cls.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签设置">
              <el-select
                v-model="uploadForm.tags"
                multiple
                filterable
                allow-create
                default-first-option
                placeholder="为讲义添加标签"
                style="width: 100%"
              >
                <el-option label="基础课" value="基础" />
                <el-option label="考研" value="考研" />
                <el-option label="实战" value="实战" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="分享权限">
          <el-radio-group v-model="uploadForm.privacy">
            <el-radio value="private">仅自己可见</el-radio>
            <el-radio value="shared">公开分享</el-radio>
            <el-radio value="class">指定班级可见</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="isUploading" @click="submitUpload">
          上传讲义
        </el-button>
      </template>
    </el-dialog>

    <!-- Add Video Dialog -->
    <el-dialog
      v-model="addVideoDialogVisible"
      title="补发视频"
      width="500px"
    >
      <el-form label-width="100px" label-position="top">
        <el-form-item label="讲义信息">
          <div class="lecture-info">
            <span class="lecture-title">{{ selectedLecture?.title }}</span>
            <el-tag v-if="selectedLecture?.fileUrl" type="success" size="small">已有文档</el-tag>
          </div>
        </el-form-item>
        <el-form-item label="上传视频 (可选，可多选)">
          <el-upload
            class="lecture-uploader"
            drag
            action="#"
            :auto-upload="false"
            :on-change="handleResubmitVideoChange"
            :limit="10"
            multiple
            accept=".mp4,.mov,.avi,.mkv,.wmv"
          >
            <el-icon class="el-icon--upload"><VideoCamera /></el-icon>
            <div class="el-upload__text">
              将视频拖到此处，或 <em>点击上传</em>
              <div class="el-upload__tip">支持 MP4, MOV, AVI, MKV, WMV，单个视频≤500MB，最多10个</div>
            </div>
          </el-upload>
          <div v-if="resubmitVideoFiles.length > 0" class="video-list">
            <div v-for="(file, index) in resubmitVideoFiles" :key="index" class="video-item">
              <el-icon><VideoPlay /></el-icon>
              <span class="video-name">{{ file.name }}</span>
              <el-icon class="video-remove" @click="removeResubmitVideoFile(index)"><Close /></el-icon>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVideoDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="isAddingVideo" @click="submitAddVideo">
          确认添加
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Search, Filter, Refresh, Upload, Menu, Grid, View, Edit,
  Share, Download, Delete, MoreFilled, ArrowDown, ArrowUp,
  ChatDotSquare, FolderOpened, MagicStick, UploadFilled, EditPen,
  VideoCamera, VideoPlay, Close
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as LectureAPI from '@/api/lecture'
import * as ClassAPI from '@/api/class'
import axios from 'axios'

interface LectureItem {
  id: number;
  title: string;
  cover?: string;
  coverImage?: string;
  type?: string;
  format?: string;
  version: string;
  views: number;
  viewCount?: number;
  comments: number;
  status: string;
  isNew: boolean;
  tags: string[];
  fileUrl?: string;
  originalFilename?: string;
  videos?: { videoUrl?: string; videoType?: string; originalFilename?: string }[];
}

const router = useRouter()
const viewMode = ref('table')
const searchQuery = ref('')
const showAdvancedFilter = ref(false)
const uploadDialogVisible = ref(false)
const addVideoDialogVisible = ref(false)
const isUploading = ref(false)
const isAddingVideo = ref(false)
const sortBy = ref('update')
const selection = ref<LectureItem[]>([])
const lectures = ref<LectureItem[]>([])
const isLoading = ref(false)
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const courses = ref<{ id: number; name: string }[]>([])
const classes = ref<{ id: number; name: string }[]>([])
const selectedLecture = ref<LectureItem | null>(null)

const uploadForm = reactive({
  title: '',
  courseId: null as number | null,
  courseName: '',
  classId: null as number | null,
  tags: [],
  privacy: 'private',
  file: null as File | null,
  videoFiles: [] as File[]
})

const resubmitVideoFiles = ref<File[]>([])

onMounted(async () => {
  await refreshList()
  await loadCourses()
  await loadClasses()
})

const loadCourses = async () => {
  try {
    const res = await LectureAPI.getCourseLectures(0) as any
    if (res && res.list) {
      const courseMap = new Map<number, string>()
      res.list.forEach((item: any) => {
        if (item.courseId && item.courseName && !courseMap.has(item.courseId)) {
          courseMap.set(item.courseId, item.courseName)
        }
      })
      courses.value = Array.from(courseMap.entries()).map(([id, name]) => ({ id, name }))
    }
  } catch (e) {
    console.error('加载课程列表失败', e)
  }
}

const loadClasses = async () => {
  try {
    const res = await ClassAPI.getClasses() as any
    if (res && res.data && res.data.list) {
      classes.value = res.data.list.map((c: any) => ({
        id: c.id,
        name: c.name
      }))
    }
  } catch (e) {
    console.error('加载班级列表失败', e)
  }
}

const refreshList = async () => {
  try {
    isLoading.value = true
    const res = await LectureAPI.getLectures({
      q: searchQuery.value || undefined,
      sort: sortBy.value,
      page: currentPage.value,
      limit: pageSize.value,
      ...filter
    })
    const data = res as unknown as { list?: any[]; total?: number; data?: any[] }
    if (data && data.list) {
      lectures.value = data.list.map((item: any): LectureItem => ({
        ...item,
        id: item.id,
        title: item.title || '未命名讲义',
        cover: item.coverImage || 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNjQiIGhlaWdodD0iODQiIHZpZXdCb3g9IjAgMCA2NCA4NCIgZmlsbD0iI2VlZSIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iNjQiIGhlaWdodD0iODQiIGZpbGw9IiNmZmYiLz48dGV4dCB4PSIzMiIgeT0iNDYiIGZvbnQtZmFtaWx5PSJzYW5zLXNlcmlmIiBmb250LXNpemU9IjE0IiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjOTk5Ij7pmpDmmpE8L3RleHQ+PC9zdmc+',
        format: item.type?.toUpperCase() || 'DOC',
        version: item.version || 'v1.0',
        views: item.viewCount || item.views || 0,
        comments: item.comments || 0,
        status: item.status || '已发布',
        isNew: item.isNew || false,
        tags: item.tags || [],
        fileUrl: item.fileUrl || '',
        originalFilename: item.originalFilename || '',
        videos: item.videos || []
      })).slice(0, pageSize.value)
      total.value = data.total || data.list.length
    } else if (Array.isArray(data)) {
      lectures.value = (data as unknown as LectureItem[]).slice(0, pageSize.value)
      total.value = data.length
    } else {
      lectures.value = []
      total.value = 0
    }
  } finally {
    isLoading.value = false
  }
}

const handleFileChange = (file: { raw: File }) => {
  uploadForm.file = file.raw
}

const handleCourseChange = (courseId: number) => {
  const course = courses.value.find(c => c.id === courseId)
  if (course) {
    uploadForm.courseName = course.name
  }
}

const handleVideoChange = (file: { raw: File }, fileList: { raw: File }[]) => {
  uploadForm.videoFiles = fileList.map(f => f.raw)
}

const handleResubmitVideoChange = (file: { raw: File }, fileList: { raw: File }[]) => {
  resubmitVideoFiles.value = fileList.map(f => f.raw)
}

const removeVideoFile = (index: number) => {
  uploadForm.videoFiles.splice(index, 1)
}

const removeResubmitVideoFile = (index: number) => {
  resubmitVideoFiles.value.splice(index, 1)
}

const submitUpload = async () => {
  if (!uploadForm.file) {
    ElMessage.warning('请选择要上传的文档')
    return
  }

  const file = uploadForm.file
  const fileExt = file.name.split('.').pop()?.toLowerCase() || ''
  const docExts = ['pdf', 'ppt', 'pptx', 'doc', 'docx', 'xls', 'xlsx']
  if (!docExts.includes(fileExt)) {
    ElMessage.warning('请上传 PDF、PPT、Word 或 Excel 文档')
    return
  }

  if (file.size > 50 * 1024 * 1024) {
    ElMessage.warning('文档大小不能超过 50MB')
    return
  }

  const videoExts = ['mp4', 'mov', 'avi', 'mkv', 'wmv']
  for (const videoFile of uploadForm.videoFiles) {
    const videoExt = videoFile.name.split('.').pop()?.toLowerCase() || ''
    if (!videoExts.includes(videoExt)) {
      ElMessage.warning('不支持的视频格式，请上传 MP4、MOV、AVI、MKV 或 WMV 视频')
      return
    }
    if (videoFile.size > 500 * 1024 * 1024) {
      ElMessage.warning(`视频 ${videoFile.name} 大小不能超过 500MB`)
      return
    }
  }

  try {
    isUploading.value = true

    const token = localStorage.getItem('auth_token') || ''
    let fileUrl = ''
    let originalFilename = ''

    const formData = new FormData()
    formData.append('file', file)
    console.log('[upload] Starting document upload...')

    const uploadRes = await axios.post('/api/files/upload?type=lecture', formData, {
      headers: {
        Authorization: `Bearer ${token}`
      }
    })

    console.log('[upload] Upload response:', uploadRes.data)
    fileUrl = uploadRes.data.data?.fileUrl
    originalFilename = uploadRes.data.data?.originalFilename

    if (!fileUrl) {
      throw new Error('上传失败：未能获取文件URL')
    }

    const videos: any[] = []
    for (const videoFile of uploadForm.videoFiles) {
      const videoFormData = new FormData()
      videoFormData.append('file', videoFile)
      console.log('[upload] Starting video upload:', videoFile.name)

      const videoUploadRes = await axios.post('/api/files/upload?type=lecture', videoFormData, {
        headers: {
          Authorization: `Bearer ${token}`
        }
      })

      const videoUrl = videoUploadRes.data.data?.fileUrl
      const videoType = videoFile.name.split('.').pop()?.toLowerCase() || ''
      const originalVideoFilename = videoUploadRes.data.data?.originalFilename
      
      if (videoUrl) {
        videos.push({ videoUrl, videoType, originalFilename: originalVideoFilename || videoFile.name })
      }
    }

    const lectureData: any = {
      courseId: uploadForm.courseId,
      courseName: uploadForm.courseName,
      classId: uploadForm.classId,
      title: uploadForm.title || file.name.replace(/\.[^/.]+$/, ''),
      content: '',
      fileUrl: fileUrl,
      type: fileExt,
      originalFilename: originalFilename || file.name,
      videos: videos
    }

    console.log('[upload] Creating lecture with:', lectureData)

    await LectureAPI.createLecture(lectureData)
    
    // 如果选择了班级，添加到班级资料中
    if (uploadForm.classId) {
      try {
        await ClassAPI.addClassLectures(uploadForm.classId, [{
          id: Date.now().toString(),
          title: lectureData.title,
          fileUrl: fileUrl,
          type: fileExt
        }])
      } catch (e) {
        console.error('添加到班级资料失败', e)
      }
    }
    
    ElMessage.success('讲义上传成功')
    uploadDialogVisible.value = false
    resetUploadForm()
    refreshList()
  } catch (error: any) {
    console.error('[upload] Error:', error)
    ElMessage.error(error.response?.data?.error || error.message || '上传失败，请重试')
  } finally {
    isUploading.value = false
  }
}

const openAddVideoDialog = (row: LectureItem) => {
  selectedLecture.value = row
  resubmitVideoFiles.value = []
  addVideoDialogVisible.value = true
}

const submitAddVideo = async () => {
  if (resubmitVideoFiles.value.length === 0) {
    ElMessage.warning('请选择要上传的视频')
    return
  }

  const videoExts = ['mp4', 'mov', 'avi', 'mkv', 'wmv']
  for (const videoFile of resubmitVideoFiles.value) {
    const videoExt = videoFile.name.split('.').pop()?.toLowerCase() || ''
    if (!videoExts.includes(videoExt)) {
      ElMessage.warning('不支持的视频格式，请上传 MP4、MOV、AVI、MKV 或 WMV 视频')
      return
    }
    if (videoFile.size > 500 * 1024 * 1024) {
      ElMessage.warning(`视频 ${videoFile.name} 大小不能超过 500MB`)
      return
    }
  }

  try {
    isAddingVideo.value = true

    const token = localStorage.getItem('auth_token') || ''

    for (const videoFile of resubmitVideoFiles.value) {
      const formData = new FormData()
      formData.append('file', videoFile)

      console.log('[addVideo] Starting video upload:', videoFile.name)
      const uploadRes = await axios.post('/api/files/upload?type=lecture', formData, {
        headers: {
          Authorization: `Bearer ${token}`
        }
      })

      const videoUrl = uploadRes.data.data?.fileUrl
      const originalVideoFilename = uploadRes.data.data?.originalFilename
      const videoType = videoFile.name.split('.').pop()?.toLowerCase() || ''

      if (!videoUrl) {
        throw new Error('上传失败：未能获取文件URL')
      }

      await axios.post(`/api/lectures/${selectedLecture.value!.id}/videos`, {
        videoUrl: videoUrl,
        videoType: videoType,
        originalVideoFilename: originalVideoFilename
      }, {
        headers: {
          Authorization: `Bearer ${token}`
        }
      })
    }

    ElMessage.success('视频添加成功')
    addVideoDialogVisible.value = false
    refreshList()
  } catch (error: any) {
    console.error('[addVideo] Error:', error)
    ElMessage.error(error.response?.data?.error || error.message || '添加视频失败，请重试')
  } finally {
    isAddingVideo.value = false
  }
}

const videoInstances: Map<number, HTMLVideoElement> = new Map()

const isVideoLecture = (item: LectureItem): boolean => {
  const videoExts = ['mp4', 'mov', 'avi', 'mkv', 'wmv']
  if (videoExts.includes(item.type?.toLowerCase() || '')) return true
  if (item.videos && Array.isArray(item.videos) && item.videos.length > 0) return true
  return false
}

const getFirstVideoUrl = (item: LectureItem): string => {
  if (item.videos && Array.isArray(item.videos) && item.videos.length > 0) {
    return item.videos[0].videoUrl || ''
  }
  return ''
}

const playVideo = (item: LectureItem, event: MouseEvent) => {
  const container = event.currentTarget as HTMLElement
  const video = container.querySelector('video') as HTMLVideoElement
  const videoUrl = getFirstVideoUrl(item)
  if (video && videoUrl) {
    videoInstances.set(item.id, video)
    video.play().catch(() => {})
  }
}

const pauseVideo = (item: LectureItem, event: MouseEvent) => {
  const video = videoInstances.get(item.id)
  if (video) {
    video.pause()
    video.currentTime = 0
    videoInstances.delete(item.id)
  }
}

const handleDelete = (row: LectureItem) => {
  ElMessageBox.confirm('确定要永久删除这份讲义吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    await LectureAPI.deleteLecture(row.id)
    ElMessage.success('删除成功')
    refreshList()
  })
}

const handleDownload = (row: LectureItem) => {
  console.log('[handleDownload] row:', row)
  console.log('[handleDownload] fileUrl:', row.fileUrl)
  console.log('[handleDownload] originalFilename:', row.originalFilename)

  if (!row.fileUrl) {
    ElMessage.warning('该讲义没有文件')
    return
  }

  const url = row.fileUrl
  const filename = row.originalFilename || row.title + '.' + (row.format?.toLowerCase() || 'file')

  console.log('[handleDownload] Downloading:', url, 'filename:', filename)

  // 添加文件名参数，后端会使用它作为下载文件名
  const separator = url.includes('?') ? '&' : '?'
  const downloadUrl = url + separator + 'name=' + encodeURIComponent(filename)

  console.log('[handleDownload] downloadUrl:', downloadUrl)

  const link = document.createElement('a')
  link.href = downloadUrl
  link.download = filename
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)

  ElMessage.success('下载已开始')
}

const resetUploadForm = () => {
  uploadForm.title = ''
  uploadForm.courseId = null
  uploadForm.courseName = ''
  uploadForm.classId = null
  uploadForm.tags = []
  uploadForm.privacy = 'private'
  uploadForm.file = null
  uploadForm.videoFiles = []
  resubmitVideoFiles.value = []
}

const filter = reactive({
  category: '',
  status: [],
  date: null
})

const getStatusType = (status: string) => {
  return status === 'published' ? 'success' : 'info'
}

const getApprovalStatusType = (status: string) => {
  const map: Record<string, string> = {
    approved: 'success',
    pending: 'warning',
    rejected: 'danger',
    published: 'success'
  }
  return map[status] || 'info'
}

const getApprovalStatusText = (status: string) => {
  const map: Record<string, string> = {
    approved: '已通过',
    pending: '待审核',
    rejected: '已拒绝',
    published: '已发布'
  }
  return map[status] || status
}

const handleSelectionChange = (val: LectureItem[]) => {
  selection.value = val
}

const clearSelection = () => {
  selection.value = []
}

const handlePreview = (row: LectureItem) => router.push(`/teacher/annotate/${row.id}`)
const handleShare = (row: LectureItem) => router.push(`/teacher/share/${row.id}`)
const handleOnlineEdit = (row: LectureItem) => router.push(`/teacher/editor/${row.id}`)
const handleEdit = (row: LectureItem) => { console.log(row) }
const showVersionHistory = (row: LectureItem) => { console.log(row) }

const goToHomework = () => {
  router.push('/teacher/homework')
}
</script>

<style scoped>
.lectures-container { padding-bottom: 80px; }

.filter-card { border: none; border-radius: 12px; }
.filter-header { display: flex; justify-content: space-between; align-items: center; }
.filter-header .left { display: flex; align-items: center; }

.advanced-filter { margin-top: 20px; padding-top: 20px; border-top: 1px solid #f2f6fc; }

.view-header { display: flex; justify-content: space-between; align-items: center; padding: 0 4px; }
.view-info { display: flex; align-items: center; gap: 12px; }
.total-text { font-size: 14px; font-weight: 600; color: #303133; }
.view-sort { font-size: 13px; color: #909399; }

.table-card { border: none; border-radius: 12px; }

.table-cover {
  width: 64px; height: 84px; border-radius: 4px; overflow: hidden; position: relative;
  background: #f5f7fa; border: 1px solid #ebeef5;
}
.format-tag {
  position: absolute; bottom: 0; left: 0; right: 0; background: rgba(0,0,0,0.6);
  color: #fff; font-size: 10px; text-align: center; padding: 2px 0;
}

.lecture-title { font-weight: 600; color: #409EFF; cursor: pointer; }
.lecture-title:hover { text-decoration: underline; }

.tag-row { margin-top: 8px; }

.data-cell { display: flex; flex-direction: column; gap: 4px; }
.data-item { font-size: 12px; color: #909399; display: flex; align-items: center; gap: 4px; }

.status-text { font-size: 13px; }

.batch-bar {
  position: fixed; bottom: 24px; left: 50%; transform: translateX(-50%);
  background: #1a1a1a; color: #fff; padding: 12px 24px; border-radius: 40px;
  display: flex; align-items: center; gap: 32px; z-index: 1000;
  box-shadow: 0 8px 24px rgba(0,0,0,0.2);
}
.selection-info b { color: #409EFF; }
.batch-actions { display: flex; align-items: center; gap: 8px; }

.lecture-uploader :deep(.el-upload-dragger) {
  padding: 40px;
}

/* Card styles inherited and slightly tweaked for width */
.card-grid .lecture-card { border: none; transition: all 0.3s; }
.card-media { position: relative; height: 220px; overflow: hidden; }
.card-overlay {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center;
  gap: 12px; opacity: 0; transition: opacity 0.3s;
}
.card-media:hover .card-overlay { opacity: 1; }
.format-badge {
  position: absolute; top: 10px; right: 10px;
  background: #fff; padding: 2px 6px; border-radius: 4px;
  font-size: 10px; font-weight: bold;
  display: flex; align-items: center; gap: 2px;
  z-index: 10;
}
.video-preview-container {
  position: relative; width: 100%; height: 100%;
}
.video-thumbnail {
  width: 100%; height: 100%; object-fit: cover;
  pointer-events: auto;
  cursor: pointer;
}
.video-overlay {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center;
  opacity: 0; transition: opacity 0.3s;
  pointer-events: auto;
}
.video-preview-container:hover .video-overlay { opacity: 1; }
.video-preview-container:hover .video-thumbnail {
  transform: scale(1.05);
  transition: transform 0.3s;
}
.play-icon { color: #fff; text-shadow: 0 2px 8px rgba(0,0,0,0.3); cursor: pointer; }
.video-preview-container .has-video-badge {
  position: absolute; top: 10px; left: 10px;
  background: #67C23A; color: #fff; padding: 4px 10px; border-radius: 4px;
  font-size: 12px; font-weight: bold;
  display: flex; align-items: center; gap: 4px;
  z-index: 10;
}

.video-list { margin-top: 10px; }
.video-item {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 12px; background: #f5f7fa; border-radius: 4px;
  margin-bottom: 6px;
}
.video-name {
  flex: 1; font-size: 13px; color: #606266;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.video-remove { cursor: pointer; color: #909399; }
.video-remove:hover { color: #F56C6C; }

.card-body { padding: 16px; }
.card-title { margin: 0 0 8px 0; font-size: 15px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.card-meta { display: flex; justify-content: space-between; font-size: 12px; color: #909399; }

.ml-10 { margin-left: 10px; }
.ml-4 { margin-left: 4px; }
.mr-4 { margin-right: 4px; }
.mt-10 { margin-top: 10px; }
.mt-20 { margin-top: 20px; }
.mt-30 { margin-top: 30px; }

.pagination-container {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px 0;
}

.youth-pagination :deep(.el-pager li) {
  border-radius: 10px;
  font-weight: 700;
  height: 40px;
  min-width: 40px;
  line-height: 40px;
  margin: 0 4px;
  background-color: #f4f4f5 !important;
  transition: all 0.3s;
}

.youth-pagination :deep(.el-pager li.is-active) {
  background: #409EFF !important;
  color: #fff !important;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.youth-pagination :deep(.btn-prev),
.youth-pagination :deep(.btn-next) {
  border-radius: 10px;
  height: 40px;
  width: 40px;
  background-color: #f4f4f5 !important;
}
</style>
