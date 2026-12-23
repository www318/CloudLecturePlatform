<template>
  <div class="pdf-viewer">
    <!-- 顶部工具栏 -->
    <div class="viewer-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle size="small" @click="goBack" />
        <span class="file-name">{{ displayFileName }}</span>
      </div>
      
      <div class="header-center">
        <!-- 页码导航 -->
        <div class="tool-group">
          <el-button :icon="ArrowUp" circle size="small" @click="prevPage" :disabled="currentPage <= 1" />
          <el-input-number 
            v-if="totalPages > 0"
            v-model="currentPage" 
            :min="1" 
            :max="totalPages" 
            size="small" 
            controls-position="right"
            class="page-input"
            @change="jumpToPage"
          />
          <span class="page-text" v-if="totalPages > 0">/ {{ totalPages }}</span>
          <el-button :icon="ArrowDown" circle size="small" @click="nextPage" :disabled="currentPage >= totalPages" />
        </div>
        
        <el-divider direction="vertical" />
        
        <!-- 缩放控制 -->
        <div class="tool-group">
          <el-button :icon="Minus" circle size="small" @click="zoomOut" />
          <span class="zoom-text">{{ Math.round(scale * 100) }}%</span>
          <el-button :icon="Plus" circle size="small" @click="zoomIn" />
        </div>
        
        <el-divider direction="vertical" />
        
        <!-- 实用工具 -->
        <div class="tool-group">
          <el-button :icon="FullScreen" circle size="small" @click="fitToWidth" title="适合宽度" />
          <el-button :icon="Expand" circle size="small" @click="toggleFullscreen" title="全屏" />
        </div>
      </div>
      
      <div class="header-right">
        <el-button size="small" @click="showAddNote = true">笔记</el-button>
      </div>
    </div>
    
    <!-- 全屏时的浮动工具栏 -->
    <div v-if="isFullscreenMode" class="fullscreen-toolbar">
      <el-button :icon="ArrowLeft" circle size="small" @click="toggleFullscreen" title="退出全屏" />
      <span class="file-name">{{ displayFileName }}</span>
      <el-button-group>
        <el-button :icon="ArrowUp" circle size="small" @click="prevPage" :disabled="currentPage <= 1" />
        <span class="page-text">{{ currentPage }}/{{ totalPages }}</span>
        <el-button :icon="ArrowDown" circle size="small" @click="nextPage" :disabled="currentPage >= totalPages" />
      </el-button-group>
        <el-button-group>
          <el-button :icon="Minus" circle size="small" @click="zoomOut" />
          <span class="zoom-text">{{ Math.round(scale * 100) }}%</span>
          <el-button :icon="Plus" circle size="small" @click="zoomIn" />
          <el-button :icon="FullScreen" circle size="small" @click="fitToScreen" title="适应屏幕" />
        </el-button-group>
      <el-button size="small" @click="showAddNote = true">笔记</el-button>
    </div>
    
    <!-- PDF内容区 -->
    <div 
      class="viewer-content" 
      ref="scrollAreaRef"
      @wheel.prevent="handleWheel"
      @mousedown="startDrag"
      @mousemove="doDrag"
      @mouseup="stopDrag"
      @mouseleave="stopDrag"
      :class="{ 'is-draggable': isFullscreenMode }"
    >
      <canvas 
        ref="pdfCanvasRef" 
        class="pdf-canvas"
        :style="canvasStyle"
      />
      <div v-if="loading" class="loading-overlay">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
    </div>

    <!-- 添加笔记对话框 -->
    <el-dialog v-model="showAddNote" title="添加笔记" width="400px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="页码">
          <el-input :value="'第 ' + currentPage + ' 页'" disabled />
        </el-form-item>
        <el-form-item label="笔记内容">
          <el-input
            v-model="noteContent"
            type="textarea"
            :rows="4"
            placeholder="记录你的学习心得..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddNote = false">取消</el-button>
        <el-button type="primary" @click="saveNote">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { 
  ArrowLeft, ArrowUp, ArrowDown, Plus, Minus, Loading,
  FullScreen, Expand
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as pdfjsLib from 'pdfjs-dist'
import pdfjsWorker from 'pdfjs-dist/build/pdf.worker?url'

pdfjsLib.GlobalWorkerOptions.workerSrc = pdfjsWorker

const props = defineProps<{
  fileUrl: string
  fileName?: string
}>()

const emit = defineEmits<{ (e: 'note-added'): void }>()

const loading = ref(true)
const scale = ref(1.2)
const translateX = ref(0)
const translateY = ref(0)
const currentPage = ref(1)
const totalPages = ref(0)
const pdfCanvasRef = ref<HTMLCanvasElement>()
const scrollAreaRef = ref<HTMLElement>()
const showAddNote = ref(false)
const noteContent = ref('')
const isFullscreenMode = ref(false)
const isDragging = ref(false)
const dragStartX = ref(0)
const dragStartY = ref(0)
let pdfDoc: unknown = null
let currentRenderTask: unknown = null

const displayFileName = computed(() => {
  if (props.fileName) return props.fileName
  if (props.fileUrl) {
    const name = decodeURIComponent(props.fileUrl.split('/').pop()?.split('?')[0] || '')
    return name || '未命名文件'
  }
  return '未命名文件'
})

const canvasStyle = computed(() => ({
  transform: `translate(${translateX.value}px, ${translateY.value}px)`,
  transformOrigin: 'center center',
  cursor: isFullscreenMode.value ? 'grab' : 'default'
}))

async function loadPdf() {
  if (!props.fileUrl) return
  try {
    loading.value = true
    const separator = props.fileUrl.includes('?') ? '&' : '?'
    const token = localStorage.getItem('auth_token') || ''
    const pdfUrl = `${props.fileUrl}${separator}token=${encodeURIComponent(token)}`

    const loadingTask = pdfjsLib.getDocument(pdfUrl)
    pdfDoc = await loadingTask.promise
    totalPages.value = pdfDoc.numPages
    await renderPage(currentPage.value)
    loading.value = false
  } catch (error) {
    console.error('[PDF] Load error:', error)
    loading.value = false
    ElMessage.error('PDF加载失败')
  }
}

async function renderPage(num: number) {
  if (!pdfDoc || !pdfCanvasRef.value) return
  
  try {
    if (currentRenderTask) {
      const task = currentRenderTask as { cancel?: () => void }
      task.cancel?.()
      currentRenderTask = null
    }
    
    const page = await pdfDoc.getPage(num)
    const viewport = page.getViewport({ scale: scale.value })
    
    const canvas = pdfCanvasRef.value
    const context = canvas.getContext('2d')
    if (!context) return
    
    canvas.width = viewport.width
    canvas.height = viewport.height
    
    const renderTask = page.render({ canvasContext: context, viewport })
    currentRenderTask = renderTask as unknown
    await (renderTask as { promise: Promise<void> }).promise
  } catch (error: unknown) {
    const err = error as Error
    if (err?.message?.includes('Cancelled') || err?.message?.includes('cancel')) {
      console.log('[PDF] Render cancelled')
    } else {
      console.error('[PDF] Render error:', error)
    }
  }
}

async function jumpToPage(page: number) {
  if (page >= 1 && page <= totalPages.value) {
    currentPage.value = page
    await renderPage(page)
    scrollToTop()
  }
}

async function prevPage() {
  if (currentPage.value > 1) {
    currentPage.value--
    await renderPage(currentPage.value)
    scrollToTop()
  }
}

async function nextPage() {
  if (currentPage.value < totalPages.value) {
    currentPage.value++
    await renderPage(currentPage.value)
    scrollToTop()
  }
}

async function zoomIn() {
  scale.value += 0.25
  await renderPage(currentPage.value)
}

async function zoomOut() {
  if (scale.value > 0.25) {
    scale.value -= 0.25
    await renderPage(currentPage.value)
  }
}

function handleWheel(e: WheelEvent) {
  if (!pdfDoc) return
  const delta = e.deltaY > 0 ? -0.25 : 0.25
  const newScale = Math.max(0.25, scale.value + delta)
  if (newScale !== scale.value) {
    scale.value = newScale
    renderPage(currentPage.value)
  }
}

function startDrag(e: MouseEvent) {
  if (!document.fullscreenElement) return
  isDragging.value = true
  dragStartX.value = e.clientX - translateX.value
  dragStartY.value = e.clientY - translateY.value
  const canvas = pdfCanvasRef.value
  if (canvas) {
    canvas.style.cursor = 'grabbing'
  }
}

function doDrag(e: MouseEvent) {
  if (!isDragging.value) return
  translateX.value = e.clientX - dragStartX.value
  translateY.value = e.clientY - dragStartY.value
}

function stopDrag() {
  isDragging.value = false
  const canvas = pdfCanvasRef.value
  if (canvas) {
    canvas.style.cursor = 'grab'
  }
}

async function fitToWidth() {
  if (pdfCanvasRef.value && scrollAreaRef.value) {
    const containerWidth = scrollAreaRef.value.clientWidth - 48
    const page = await pdfDoc.getPage(currentPage.value)
    const viewport = page.getViewport({ scale: 1 })
    scale.value = containerWidth / viewport.width
    await renderPage(currentPage.value)
  }
}

async function fitToScreen() {
  if (pdfCanvasRef.value && document.fullscreenElement) {
    const page = await pdfDoc.getPage(currentPage.value)
    const viewport = page.getViewport({ scale: 1 })
    const containerWidth = document.fullscreenElement.clientWidth
    const containerHeight = document.fullscreenElement.clientHeight - 48
    const scaleX = containerWidth / viewport.width
    const scaleY = containerHeight / viewport.height
    scale.value = Math.max(scaleX, scaleY)
    await renderPage(currentPage.value)
  }
}

function toggleFullscreen() {
  const el = document.querySelector('.pdf-viewer') as HTMLElement
  if (!el) return
  if (!document.fullscreenElement) {
    el.requestFullscreen?.()
  } else {
    document.exitFullscreen?.()
  }
}

function scrollToTop() {
  scrollAreaRef.value?.scrollTo({ top: 0, behavior: 'smooth' })
}

async function saveNote() {
  if (!noteContent.value.trim()) {
    ElMessage.warning('请输入笔记内容')
    return
  }
  try {
    const lectureId = parseInt(window.location.pathname.split('/').pop() || '0')
    await LectureAPI.saveAnnotation(lectureId.toString(), {
      page: currentPage.value,
      type: '笔记',
      content: noteContent.value,
      x: 0,
      y: 0
    })
    ElMessage.success('笔记已保存')
    showAddNote.value = false
    noteContent.value = ''
    emit('note-added')
  } catch {
    ElMessage.error('保存失败')
  }
}

function goBack() {
  window.history.back()
}

function handleFullscreenChange() {
  isFullscreenMode.value = !!document.fullscreenElement
  if (!pdfDoc) return
  if (document.fullscreenElement) {
    translateX.value = 0
    translateY.value = 0
    fitToScreen()
  } else {
    translateX.value = 0
    translateY.value = 0
    scale.value = 1.2
    fitToWidth()
    renderPage(currentPage.value)
  }
}

onMounted(() => {
  loadPdf()
  document.addEventListener('fullscreenchange', handleFullscreenChange)
})

onUnmounted(() => {
  if (currentRenderTask) {
    const task = currentRenderTask as { cancel?: () => void }
    task.cancel?.()
  }
  if (pdfDoc) pdfDoc.destroy()
  document.removeEventListener('fullscreenchange', handleFullscreenChange)
})
</script>

<style scoped>
.pdf-viewer {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #1a1a1a;
}

.viewer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #252525;
  border-bottom: 1px solid #333;
  flex-shrink: 0;
  gap: 16px;
  transition: opacity 0.3s, height 0.3s;
}

:fullscreen .viewer-header {
  display: none;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.file-name {
  color: #ccc;
  font-size: 13px;
  max-width: 150px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.header-center {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  justify-content: center;
}

.tool-group {
  display: flex;
  align-items: center;
  gap: 4px;
}

.page-text,
.zoom-text {
  color: #999;
  font-size: 12px;
  min-width: 35px;
  text-align: center;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.viewer-content {
  flex: 1;
  overflow: auto;
  display: flex;
  justify-content: center;
  background: #333;
  padding: 16px;
}

:fullscreen .viewer-content {
  padding: 48px 0 0 0;
  background: #000;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  overflow: auto;
}

.is-draggable {
  cursor: grab;
}

.is-draggable:active {
  cursor: grabbing;
}

.pdf-canvas {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.4);
  max-width: 100%;
  height: auto;
  display: block;
  transition: transform 0.1s ease-out;
}

:fullscreen .pdf-canvas {
  box-shadow: none;
  max-width: none;
}

.fullscreen-toolbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 48px;
  background: rgba(0, 0, 0, 0.8);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  z-index: 9999;
}

.fullscreen-toolbar .file-name {
  color: #ccc;
  font-size: 13px;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fullscreen-toolbar .page-text,
.fullscreen-toolbar .zoom-text {
  color: #999;
  font-size: 12px;
  min-width: 40px;
  text-align: center;
}

.fullscreen-toolbar .el-button {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.2);
  color: #ccc;
}

.fullscreen-toolbar .el-button:hover {
  background: rgba(255, 255, 255, 0.2);
}

.loading-overlay {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: #999;
}

:deep(.el-button--small) {
  --el-button-size: 28px;
}

:deep(.el-divider--vertical) {
  height: 18px;
  margin: 0;
  border-left: 1px solid #404040;
}

:deep(.el-input-number--small) {
  width: 60px;
}

:deep(.el-input--small .el-input__inner) {
  text-align: center;
}
</style>
