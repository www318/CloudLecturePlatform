<template>
  <div class="lectures-mgmt">
    <div class="page-header">
      <h2 class="page-title">讲义管理</h2>
      <div class="header-right">
        <el-input
          v-model="searchQuery"
          placeholder="搜索讲义名称、文件名..."
          :prefix-icon="Search"
          style="width: 280px"
          clearable
          @keyup.enter="refreshList"
        />
        <el-button :icon="Refresh" circle @click="refreshList" />
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table
        :data="paginatedLectures"
        style="width: 100%"
        v-loading="isLoading"
        highlight-current-row
      >
        <el-table-column label="讲义封面" width="90">
          <template #default="{ row }">
            <el-image :src="row.cover" fit="cover" style="width: 60px; height: 40px; border-radius: 4px;" />
          </template>
        </el-table-column>
        <el-table-column label="基本信息" min-width="250">
          <template #default="{ row }">
            <div class="info-cell">
              <div class="title-row">
                <span class="lecture-title">{{ row.title }}</span>
              </div>
              <div class="filename-row" v-if="row.originalFilename">
                <el-icon><Document /></el-icon>
                <span>{{ row.originalFilename }}</span>
              </div>
              <div class="meta-row">
                <el-tag size="small" :type="getTypeTag(row.format)">{{ row.format?.toUpperCase() }}</el-tag>
                <span class="course-name">{{ row.courseName || '未分类' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="讲师" width="120">
          <template #default="{ row }">
            <div class="teacher-cell" v-if="row.teacherName">
              <el-avatar :size="28" :src="row.teacherAvatar" />
              <span>{{ row.teacherName }}</span>
            </div>
            <span v-else class="no-teacher">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览量" width="100" sortable />
        <el-table-column prop="studentCount" label="学习人数" width="100" sortable />
        <el-table-column prop="status" label="审核状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="handlePreview(row)">预览</el-button>
            <el-button link type="primary" :icon="Download" @click="handleDownload(row)">下载</el-button>
            <el-dropdown trigger="click">
              <el-button link type="primary" :icon="MoreFilled" />
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item :icon="Edit" @click="handleEdit(row)">编辑属性</el-dropdown-item>
                  <el-dropdown-item :icon="Top" @click="handleTop(row)">设为精选</el-dropdown-item>
                  <el-dropdown-item divided type="danger" :icon="Delete" @click="handleDelete(row)">删除讲义</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[12, 24, 48, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="refreshList"
          @current-change="refreshList"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Refresh, View, Download, Edit, Top, Delete, MoreFilled, Document } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as LectureAPI from '@/api/lecture'

interface LectureItem {
  id: number
  title: string
  cover: string
  format: string
  type: string
  courseName: string
  teacherName: string
  teacherAvatar: string
  originalFilename: string
  fileUrl: string
  viewCount: number
  studentCount: number
  status: string
  createdAt: string
}

const router = useRouter()
const isLoading = ref(false)
const searchQuery = ref('')
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const lectures = ref<LectureItem[]>([])

const filteredLectures = computed(() => {
  if (!searchQuery.value) return lectures.value
  const q = searchQuery.value.toLowerCase()
  return lectures.value.filter(l =>
    (l.title || '').toLowerCase().includes(q) ||
    (l.originalFilename || '').toLowerCase().includes(q) ||
    (l.courseName || '').toLowerCase().includes(q) ||
    (l.teacherName || '').toLowerCase().includes(q)
  )
})

const paginatedLectures = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredLectures.value.slice(start, start + pageSize.value)
})

const getTypeTag = (format: string) => {
  const map: Record<string, string> = {
    pdf: 'danger',
    ppt: 'warning',
    doc: 'success',
    docx: 'success',
    xls: 'info',
    xlsx: 'info',
    mp4: '',
    video: ''
  }
  return map[format?.toLowerCase()] || ''
}

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    approved: 'success',
    pending: 'warning',
    rejected: 'danger',
    published: 'success'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    approved: '已通过',
    pending: '待审核',
    rejected: '已拒绝',
    published: '已发布'
  }
  return map[status] || status
}

const refreshList = async () => {
  isLoading.value = true
  try {
    const res = await LectureAPI.getLectures({
      q: searchQuery.value || undefined,
      page: currentPage.value,
      limit: pageSize.value
    }) as any
    
    const data = res as unknown as { list?: any[]; total?: number; data?: any[] }
    if (data && data.list) {
      lectures.value = data.list.map((item: any): LectureItem => ({
        ...item,
        id: item.id,
        title: item.title || '未命名讲义',
        cover: item.coverImage || 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNjQiIGhlaWdodD0iODQiIHZpZXdCb3g9IjAgMCA2NCA4NCIgZmlsbD0iI2VlZSIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iNjQiIGhlaWdodD0iODQiIGZpbGw9IiNmZmYiLz48dGV4dCB4PSIzMiIgeT0iNDYiIGZvbnQtZmFtaWx5PSJzYW5zLXNlcmlmIiBmb250LXNpemU9IjE0IiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjOTk5Ij7pmpDmmpE8L3RleHQ+PC9zdmc+',
        format: item.type?.toUpperCase() || 'DOC',
        type: item.type || 'pdf',
        courseName: item.courseName || '',
        teacherName: item.teacherName || '',
        teacherAvatar: item.teacherAvatar || '',
        originalFilename: item.originalFilename || '',
        fileUrl: item.fileUrl || '',
        viewCount: item.viewCount || item.views || 0,
        studentCount: item.studentCount || 0,
        status: item.status || 'published',
        createdAt: item.createdAt || new Date().toLocaleString()
      }))
      total.value = data.total || lectures.value.length
    }
  } catch (error) {
    console.error('获取讲义列表失败:', error)
    lectures.value = []
  } finally {
    isLoading.value = false
  }
}

const handlePreview = (row: LectureItem) => {
  window.open(`/admin/lectures/preview/${row.id}`, '_blank')
}

const handleDownload = (row: LectureItem) => {
  if (!row.fileUrl) {
    ElMessage.warning('该讲义没有文件')
    return
  }

  const filename = row.originalFilename || row.title + '.' + (row.format?.toLowerCase() || 'file')
  const separator = row.fileUrl.includes('?') ? '&' : '?'
  const downloadUrl = row.fileUrl + separator + 'name=' + encodeURIComponent(filename)

  const link = document.createElement('a')
  link.href = downloadUrl
  link.download = filename
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)

  ElMessage.success('下载已开始')
}

const handleEdit = (row: LectureItem) => {
  ElMessage.info(`编辑讲义: ${row.title}`)
}

const handleTop = (row: LectureItem) => {
  ElMessage.success(`讲义 "${row.title}" 已设为精选`)
}

const handleDelete = (row: LectureItem) => {
  ElMessageBox.confirm(`确定要删除讲义 [${row.title}] 吗？`, '警告', { type: 'warning' })
    .then(async () => {
      try {
        await LectureAPI.deleteLecture(row.id)
        ElMessage.success('讲义已删除')
        refreshList()
      } catch {
        ElMessage.error('删除失败')
      }
    })
    .catch(() => {})
}

watch(searchQuery, () => {
  currentPage.value = 1
  refreshList()
})

onMounted(() => {
  refreshList()
})
</script>

<style scoped>
.lectures-mgmt {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.table-card {
  border-radius: 12px;
}

.info-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.title-row {
  font-weight: 500;
  color: #303133;
}

.filename-row {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.course-name {
  font-size: 12px;
  color: #909399;
}

.teacher-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.no-teacher {
  color: #c0c4cc;
}

.pagination-bar {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
}

.lecture-title {
  cursor: pointer;
  color: #409EFF;
}

.lecture-title:hover {
  text-decoration: underline;
}
</style>
