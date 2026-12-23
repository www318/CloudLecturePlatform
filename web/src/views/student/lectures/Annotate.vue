<template>
  <div class="annotate-page" v-loading="loading">
    <!-- Top Toolbar -->
    <div class="annotate-toolbar">
      <div class="toolbar-left">
        <el-button :icon="ArrowLeft" link @click="router.back()"></el-button>
        <span class="lecture-title">{{ lecture?.title || '正在加载...' }}</span>
        <el-divider direction="vertical" />
        <div class="page-ctrl">
          <el-input-number v-model="currentPage" :min="1" :max="totalPages" controls-position="right" size="small" style="width: 80px" />
          <span class="total-pages">/ {{ totalPages }}</span>
        </div>
        <el-divider direction="vertical" />
        <el-select v-model="zoom" size="small" style="width: 100px">
          <el-option label="50%" value="0.5" />
          <el-option label="100%" value="1" />
          <el-option label="150%" value="1.5" />
          <el-option label="200%" value="2" />
        </el-select>
      </div>

      <div class="toolbar-middle">
        <el-button-group>
          <el-tooltip content="文字备注">
            <el-button :icon="ChatDotSquare" :type="tool === 'text' ? 'primary' : ''" @click="tool = 'text'"></el-button>
          </el-tooltip>
          <el-tooltip content="画笔高亮">
            <el-button :icon="Edit" :type="tool === 'highlight' ? 'primary' : ''" @click="tool = 'highlight'"></el-button>
          </el-tooltip>
          <el-tooltip content="插入箭头">
            <el-button :icon="Position" :type="tool === 'arrow' ? 'primary' : ''" @click="tool = 'arrow'"></el-button>
          </el-tooltip>
          <el-tooltip content="便签">
            <el-button :icon="Memo" :type="tool === 'memo' ? 'primary' : ''" @click="tool = 'memo'"></el-button>
          </el-tooltip>
          <el-tooltip content="橡皮擦">
            <el-button :icon="Close" @click="tool = 'none'"></el-button>
          </el-tooltip>
        </el-button-group>
      </div>

      <div class="toolbar-right">
        <el-button :icon="Download" size="small">下载原文件</el-button>
        <el-button :icon="Star" size="small">收藏</el-button>
        <el-button :icon="Share" size="small">分享</el-button>
      </div>
    </div>

    <!-- Main Content -->
    <div class="annotate-content">
      <!-- Left: Thumbnails -->
      <div class="thumbnails-sidebar" v-if="showThumbnails">
        <div class="sidebar-title">页面预览</div>
        <el-scrollbar>
          <div
            v-for="p in totalPages"
            :key="p"
            class="thumb-item"
            :class="{ active: currentPage === p }"
            @click="currentPage = p"
          >
            <div class="thumb-paper">
              <div class="mock-lines"></div>
              <div class="mock-lines short"></div>
              <div class="mock-img"></div>
            </div>
            <div class="thumb-num">{{ p }}</div>
          </div>
        </el-scrollbar>
      </div>

      <!-- Center: PDF Viewer -->
      <div class="viewer-container" :style="{ width: sidebarOpen ? (showThumbnails ? '65%' : '80%') : (showThumbnails ? '85%' : '100%') }">
        <div class="viewer-tools">
          <el-button :icon="showThumbnails ? 'Expand' : 'Fold'" circle size="small" @click="showThumbnails = !showThumbnails" />
          <el-divider direction="vertical" />
          <el-button :icon="Search" circle size="small" />
          <el-button :icon="Printer" circle size="small" />
        </div>
        <el-scrollbar ref="scrollRef">
          <div class="pdf-wrapper" :style="{ transform: `scale(${zoom})` }">
            <div class="pdf-page">
              <div class="page-header-info">第 {{ currentPage }} 页 / 共 {{ totalPages }} 页</div>
              <div class="page-content">
                <template v-if="currentPage === 1">
                  <h2>{{ lecture?.title || '正在加载...' }}</h2>
                  <p>{{ lecture?.description || '暂无讲义描述信息。本讲义由云讲义平台提供，支持在线批注与实时同步。' }}</p>
                  <div class="mock-diagram mt-24">
                    <div class="diag-node">知识点 A</div>
                    <el-icon><Right /></el-icon>
                    <div class="diag-node highlight">核心原理</div>
                    <el-icon><Right /></el-icon>
                    <div class="diag-node">实践应用</div>
                  </div>
                </template>
                <template v-else>
                  <h3>第 {{ currentPage }} 部分: 详细内容解析</h3>
                  <div class="mock-text-skeleton">
                    <div v-for="i in 8" :key="i" class="skeleton-line" :style="{ width: Math.random() * 40 + 60 + '%' }"></div>
                  </div>
                  <div class="mock-image-placeholder mt-24">当前页面图表/公式占位符</div>
                </template>

                <!-- Annotation Markup -->
                <div v-for="anno in annotations.filter(a => a.page === currentPage)" :key="anno.id"
                  class="annotation-mark comment"
                  :style="{ top: 150 + (parseInt(anno.id) * 40) + 'px', left: '260px' }"
                  @click="activeAnnotation = anno.id"
                >
                  <el-badge is-dot class="anno-dot">
                    <el-icon color="#E6A23C"><ChatLineRound /></el-icon>
                  </el-badge>
                </div>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </div>

      <!-- Right: Sidebar -->
      <div class="annotate-sidebar" v-if="sidebarOpen" :class="{ collapsed: !sidebarOpen }">
        <div class="sidebar-header">
          <span class="title">我的批注 ({{ annotations.length }})</span>
          <el-button :icon="Close" link @click="sidebarOpen = false"></el-button>
        </div>

        <div class="sidebar-filter">
          <el-input v-model="annoSearch" placeholder="搜索页码/内容..." :prefix-icon="Search" size="small" />
        </div>

        <el-scrollbar class="anno-list-scroll">
          <div
            v-for="anno in filteredAnnotations"
            :key="anno.id"
            class="anno-item"
            :class="{ active: activeAnnotation === anno.id }"
            @click="activeAnnotation = anno.id"
          >
            <div class="anno-meta">
              <el-tag size="small" type="info">P{{ anno.page }}</el-tag>
              <span class="anno-type">{{ anno.type }}</span>
            </div>
            <div class="anno-text">{{ anno.content }}</div>
            <div class="anno-ops">
              <el-button link type="primary" size="small" :icon="Edit">编辑</el-button>
              <el-button link type="danger" size="small" :icon="Delete" @click.stop="handleDeleteAnno(anno.id)">删除</el-button>
            </div>
          </div>
        </el-scrollbar>

        <div class="sidebar-footer">
          <el-button type="danger" plain size="small" style="width: 100%">批量删除</el-button>
          <el-button type="primary" size="small" style="width: 100%; margin-top: 8px">导出批注 (Excel)</el-button>
        </div>
      </div>
    </div>

    <!-- Status Bar -->
    <div class="status-bar">
      <div class="status-left">当前页：{{ currentPage }} / {{ totalPages }}</div>
      <div class="status-middle">当前批注：{{ annotations.length }} 条</div>
      <div class="status-right">存储占用：{{ lecture?.fileSize || '2.3MB' }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  ArrowLeft, ChatDotSquare, Edit, Position, Memo, Close,
  Download, Star, Share, Search, Delete, ChatLineRound,
  Printer, Expand, Fold, Right
} from '@element-plus/icons-vue'
import * as LectureAPI from '@/api/lecture'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const lectureId = computed(() => route.params.id as string)

const currentPage = ref(1)
const totalPages = ref(20)
const zoom = ref('1')
const tool = ref('none')
const sidebarOpen = ref(true)
const showThumbnails = ref(true)
const annoSearch = ref('')
const activeAnnotation = ref('')
const scrollRef = ref()
const loading = ref(false)

interface Annotation {
  id: string;
  page: number;
  type: string;
  content: string;
}

interface Lecture {
  id: number;
  title: string;
  description: string;
  totalPages?: number;
  fileSize?: string;
}

const lecture = ref<Lecture | null>(null)
const annotations = ref<Annotation[]>([])

const filteredAnnotations = computed(() => {
  if (!annoSearch.value) return annotations.value
  const q = annoSearch.value.toLowerCase()
  return annotations.value.filter(a =>
    a.content.toLowerCase().includes(q) ||
    a.page.toString().includes(q)
  )
})

onMounted(() => {
  fetchLectureData()
})

async function fetchLectureData() {
  if (!lectureId.value) return
  try {
    loading.value = true
    const [detailRes, annoRes] = await Promise.all([
      LectureAPI.getLectureById(parseInt(lectureId.value)),
      LectureAPI.getLectureAnnotations(lectureId.value)
    ])
    lecture.value = detailRes.data
    annotations.value = annoRes.data || []
    totalPages.value = lecture.value?.totalPages || 20
  } catch (error) {
    console.error('获取讲义详情失败:', error)
    ElMessage.error('获取讲义详情失败')
  } finally {
    loading.value = false
  }
}

async function handleDeleteAnno(id: string) {
  try {
    await LectureAPI.deleteAnnotation(id)
    annotations.value = annotations.value.filter(a => a.id !== id)
    ElMessage.success('批注已删除')
  } catch {
    ElMessage.error('删除失败')
  }
}
</script>

<style scoped>
.annotate-page {
  height: calc(100vh - 40px);
  display: flex;
  flex-direction: column;
  background-color: #f0f2f5;
  margin: -24px -40px;
}

.annotate-toolbar {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e6e8eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
  z-index: 10;
}

.toolbar-left { display: flex; align-items: center; gap: 12px; }
.lecture-title { font-weight: bold; font-size: 15px; color: #262626; }
.total-pages { font-size: 13px; color: #909399; margin-left: 6px; }

.toolbar-middle { flex: 1; display: flex; justify-content: center; }

.toolbar-right { display: flex; gap: 10px; }

.annotate-content { flex: 1; display: flex; overflow: hidden; }

/* Thumbnails Sidebar */
.thumbnails-sidebar {
  width: 180px;
  background: #3c3f41;
  border-right: 1px solid #2b2b2b;
  display: flex;
  flex-direction: column;
}
.sidebar-title { padding: 12px; color: #afafaf; font-size: 12px; font-weight: bold; text-transform: uppercase; }
.thumb-item {
  padding: 12px; display: flex; flex-direction: column; align-items: center; cursor: pointer;
  transition: background 0.2s;
}
.thumb-item:hover { background: #4e5254; }
.thumb-item.active { background: #4e5254; border-left: 3px solid #409eff; }
.thumb-paper {
  width: 100px; height: 140px; background: #fff; border-radius: 2px;
  box-shadow: 0 4px 8px rgba(0,0,0,0.3); padding: 10px; display: flex; flex-direction: column; gap: 6px;
}
.mock-lines { height: 4px; background: #eee; border-radius: 2px; width: 100%; }
.mock-lines.short { width: 60%; }
.mock-img { flex: 1; background: #f9f9f9; border: 1px dashed #ddd; margin-top: 4px; }
.thumb-num { margin-top: 8px; font-size: 11px; color: #afafaf; }

/* Viewer Container */
.viewer-container { flex: 1; transition: width 0.3s; background: #525659; position: relative; }
.viewer-tools {
  position: absolute; top: 20px; left: 50%; transform: translateX(-50%);
  background: rgba(43, 45, 48, 0.9); backdrop-filter: blur(8px); padding: 6px 16px;
  border-radius: 30px; display: flex; align-items: center; gap: 8px; z-index: 100;
  border: 1px solid rgba(255,255,255,0.1);
}

.pdf-wrapper {
  display: flex; justify-content: center; padding: 80px 0;
  transform-origin: top center;
}

.pdf-page {
  width: 800px;
  min-height: 1100px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(0,0,0,0.35);
  padding: 60px 80px;
  position: relative;
}

.page-header-info {
  position: absolute; top: 20px; right: 40px; font-size: 12px; color: #bfbfbf;
}

.page-content h2 { border-bottom: 2px solid #409EFF; padding-bottom: 12px; margin-bottom: 32px; font-size: 28px; }
.page-content h3 { font-size: 22px; margin-bottom: 24px; color: #262626; }
.page-content p { line-height: 1.8; color: #333; font-size: 16px; }

.mock-diagram {
  background: #f8f9fb; border: 1px solid #eef0f2; border-radius: 12px; padding: 24px;
  display: flex; align-items: center; justify-content: center; gap: 20px;
}
.diag-node { padding: 10px 20px; background: #fff; border: 1px solid #dcdfe6; border-radius: 6px; font-size: 14px; }
.diag-node.highlight { border-color: #409eff; color: #409eff; font-weight: bold; background: #ecf5ff; }

.mock-text-skeleton { display: flex; flex-direction: column; gap: 12px; }
.skeleton-line { height: 12px; background: #f2f2f2; border-radius: 6px; }
.mock-image-placeholder {
  height: 200px; background: #f9f9f9; border: 2px dashed #eee; border-radius: 8px;
  display: flex; align-items: center; justify-content: center; color: #ccc;
}

.annotation-mark { position: absolute; cursor: pointer; transition: transform 0.2s; }
.annotation-mark:hover { transform: scale(1.2); }
.annotation-mark.highlight { background: rgba(255, 255, 0, 0.3); border-radius: 4px; }
.annotation-mark.comment { font-size: 24px; }
.anno-dot :deep(.el-badge__content) { top: 5px; right: 5px; }

.annotate-sidebar {
  width: 320px;
  background: #fff;
  border-left: 1px solid #e6e8eb;
  display: flex;
  flex-direction: column;
  transition: all 0.3s;
}

.sidebar-header {
  padding: 16px;
  border-bottom: 1px solid #f0f2f5;
  display: flex; justify-content: space-between; align-items: center;
}
.sidebar-header .title { font-weight: bold; }

.sidebar-filter { padding: 12px 16px; }

.anno-list-scroll { flex: 1; }

.anno-item {
  padding: 16px;
  border-bottom: 1px solid #f9f9f9;
  cursor: pointer;
  transition: background 0.2s;
}
.anno-item:hover { background: #f8f9fb; }
.anno-item.active { background: #f0f7ff; border-left: 4px solid #409EFF; }

.anno-meta { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.anno-type { font-size: 12px; color: #909399; }
.anno-text { font-size: 14px; color: #595959; line-height: 1.5; margin-bottom: 12px; }

.anno-ops { display: flex; justify-content: flex-end; gap: 8px; }

.sidebar-footer { padding: 16px; border-top: 1px solid #f0f2f5; }

.status-bar {
  height: 32px;
  background: #fff;
  border-top: 1px solid #e6e8eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  font-size: 12px;
  color: #909399;
}
</style>
