<template>
  <div class="class-lectures-page">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" text @click="goBack">返回</el-button>
        <div>
          <h1 class="page-title">班级讲义</h1>
          <p class="page-subtitle">查看所有班级的讲义资料</p>
        </div>
      </div>
    </div>

    <div class="filter-bar">
      <el-select v-model="selectedClassId" placeholder="选择班级" clearable style="width: 200px">
        <el-option
          v-for="cls in classes"
          :key="cls.id"
          :label="cls.name"
          :value="cls.id"
        />
      </el-select>
      <el-input
        v-model="searchQuery"
        placeholder="搜索讲义名称"
        :prefix-icon="Search"
        clearable
        style="width: 250px"
      />
    </div>

    <el-table :data="filteredLectures" v-loading="loading" class="lectures-table">
      <el-table-column prop="title" label="讲义名称" min-width="200">
        <template #default="{ row }">
          <div class="lecture-title">
            <el-icon><Document /></el-icon>
            <span>{{ row.title || row.name || '未命名讲义' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="className" label="所属班级" width="150" />
      <el-table-column prop="type" label="类型" width="100">
        <template #default="{ row }">
          <el-tag size="small" type="info">{{ row.type || '文档' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="addedAt" label="上传时间" width="180">
        <template #default="{ row }">
          {{ formatTime(row.addedAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="previewLecture(row)">
            <el-icon><View /></el-icon>
            预览
          </el-button>
          <el-button type="success" link @click="downloadLecture(row)">
            <el-icon><Download /></el-icon>
            下载
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="filteredLectures.length === 0 && !loading" class="empty-state">
      <el-icon :size="64" color="#909399"><FolderOpened /></el-icon>
      <p>暂无讲义</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, Search, Document, View, Download, FolderOpened } from '@element-plus/icons-vue'
import { getMyClasses, recordDownload } from '@/api/student'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const classes = ref<any[]>([])
const selectedClassId = ref<number | null>(null)
const searchQuery = ref('')

const allLectures = computed(() => {
  const lectures: any[] = []
  classes.value.forEach((cls: any) => {
    if (cls.lectures) {
      cls.lectures.forEach((lec: any) => {
        lectures.push({
          ...lec,
          classId: cls.id,
          className: cls.name,
          courseName: cls.courseName
        })
      })
    }
  })
  return lectures
})

const filteredLectures = computed(() => {
  let result = allLectures.value
  
  if (selectedClassId.value) {
    result = result.filter(l => l.classId === selectedClassId.value)
  }
  
  if (searchQuery.value) {
    const query = searchQuery.value.toLowerCase()
    result = result.filter(l => 
      (l.title || '').toLowerCase().includes(query) ||
      (l.name || '').toLowerCase().includes(query) ||
      (l.className || '').toLowerCase().includes(query)
    )
  }
  
  return result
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
  return time.replace('T', ' ').split('.')[0]
}

const goBack = () => {
  router.back()
}

const previewLecture = async (lecture: any) => {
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

const downloadLecture = async (lecture: any) => {
  if (lecture.url) {
    try {
      await recordDownload({
        fileType: 'lecture',
        fileId: lecture.id || 1,
        fileName: lecture.title || lecture.name || '讲义',
        fileUrl: lecture.url
      })
      ElMessage.success('已开始下载')
    } catch (e) {
      console.log('记录下载失败', e)
    }
    
    const link = document.createElement('a')
    link.href = lecture.url
    link.download = lecture.title || lecture.name || '讲义'
    link.click()
  } else {
    ElMessage.info('下载链接不可用')
  }
}

onMounted(() => {
  loadClasses()
})
</script>

<style scoped>
.class-lectures-page {
  padding: 24px;
}

.page-header {
  margin-bottom: 24px;
}

.header-left {
  display: flex;
  align-items: flex-start;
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

.filter-bar {
  display: flex;
  gap: 16px;
  margin-bottom: 20px;
}

.lectures-table {
  border-radius: 8px;
}

.lecture-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

.empty-state p {
  margin-top: 16px;
  font-size: 16px;
}
</style>
