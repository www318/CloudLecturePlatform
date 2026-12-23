<template>
  <div class="office-preview" v-if="isOfficeFile && lectureFileUrl">
    <div v-if="converting" class="converting-state">
      <div class="loading-spinner">
        <el-icon :size="48"><Loading /></el-icon>
      </div>
      <h3>正在转换文档...</h3>
      <p>{{ conversionStatus }}</p>
      <el-progress :percentage="conversionProgress" :status="conversionProgress === 100 ? 'success' : ''" />
    </div>

    <div v-else-if="pdfUrl" class="pdf-embed">
      <iframe :src="pdfUrl" class="pdf-iframe" frameborder="0" />
    </div>

    <div v-else class="convert-failed">
      <div class="preview-icon">
        <el-icon :size="80"><Document /></el-icon>
      </div>
      <h3>{{ lectureFileName }}</h3>
      <p class="preview-tip">Office 文档</p>
      <el-button type="primary" size="large" @click="startConversion">
        <el-icon><View /></el-icon> 在线预览
      </el-button>
      <p class="preview-hint">点击按钮开始转换，预计需要几秒钟</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Loading, View, Document } from '@element-plus/icons-vue'

const props = defineProps<{
  lectureFileUrl: string
  lectureFileName: string
}>()

const converting = ref(false)
const conversionStatus = ref('')
const conversionProgress = ref(0)
const pdfUrl = ref('')
const taskId = ref('')

const isOfficeFile = computed(() => {
  const ext = props.lectureFileName?.toLowerCase().split('.').pop() || ''
  return ['ppt', 'pptx', 'doc', 'docx', 'xls', 'xlsx'].includes(ext)
})

let pollTimer: number | null = null

onMounted(() => {
  if (isOfficeFile.value && props.lectureFileUrl) {
    startConversion()
  }
})

async function startConversion() {
  converting.value = true
  conversionStatus.value = '正在提交转换任务...'
  conversionProgress.value = 0

  try {
    const res = await fetch('/api/convert/office-to-pdf', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ fileUrl: props.lectureFileUrl })
    })

    if (!res.ok) throw new Error('提交转换任务失败')

    const response = await res.json()
    const data = response.data
    taskId.value = data.taskId

    pollStatus()
  } catch (e) {
    console.error('Conversion error:', e)
    converting.value = false
    alert('转换失败，请尝试下载后查看')
  }
}

async function pollStatus() {
  if (!taskId.value) return

  try {
    const res = await fetch(`/api/convert/status/${taskId.value}`)
    if (!res.ok) throw new Error('查询状态失败')

    const response = await res.json()
    const data = response.data

    if (data.status === 'processing') {
      conversionStatus.value = data.message || '转换中...'
      conversionProgress.value = 50
      pollTimer = setTimeout(pollStatus, 2000)
    } else if (data.status === 'completed') {
      conversionProgress.value = 100
      conversionStatus.value = '转换完成！'
      pdfUrl.value = data.pdfUrl + '#toolbar=0&navpanes=0&scrollbar=0'
      converting.value = false
    }
  } catch (e) {
    console.error('Poll status error:', e)
    converting.value = false
  }
}

onMounted(() => {
  if (pollTimer) {
    clearTimeout(pollTimer)
  }
})
</script>

<style scoped>
.office-preview {
  width: 100%;
  height: calc(100vh - 180px);
  min-height: 600px;
}

.converting-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: 16px;
  color: #606266;
}

.loading-spinner {
  color: #409EFF;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.converting-state h3 {
  font-size: 18px;
  margin: 0;
}

.converting-state p {
  color: #909399;
  margin: 0;
}

.converting-state .el-progress {
  width: 300px;
}

.pdf-embed {
  width: 100%;
  height: 100%;
}

.pdf-iframe {
  width: 100%;
  height: 100%;
  border: none;
  min-height: 600px;
}

.convert-failed {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  min-height: 600px;
  gap: 12px;
}

.preview-icon {
  color: #409EFF;
}

.convert-failed h3 {
  font-size: 18px;
  color: #303133;
  margin: 0;
}

.preview-tip {
  color: #909399;
  margin: 0 0 20px;
}

.preview-hint {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 16px;
}
</style>
