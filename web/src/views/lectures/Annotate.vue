<template>
  <div class="annotate-immersive">
    <!-- Top Floating Toolbar -->
    <div class="floating-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <div class="lecture-meta ml-12">
          <span class="l-title">SpringBoot核心教程 V2.1</span>
          <span class="l-status"><el-icon><Check /></el-icon> 已保存至云端</span>
        </div>
      </div>
      
      <div class="header-center">
        <div class="page-nav">
          <el-button :icon="ArrowLeft" link />
          <el-input-number v-model="currentPage" :min="1" :max="20" controls-position="right" size="small" class="p-input" />
          <span class="p-total">/ 20</span>
          <el-button :icon="ArrowRight" link />
        </div>
        <el-divider direction="vertical" />
        <div class="zoom-controls">
          <el-button :icon="Minus" link @click="zoom -= 10" />
          <span class="z-val">{{ zoom }}%</span>
          <el-button :icon="Plus" link @click="zoom += 10" />
        </div>
      </div>

      <div class="header-right">
        <div class="tool-group">
          <el-tooltip v-for="t in tools" :key="t.id" :content="t.label" placement="bottom">
            <el-button 
              circle 
              :type="activeTool === t.id ? 'primary' : ''" 
              @click="activeTool = t.id"
            >
              <el-icon><component :is="t.icon" /></el-icon>
            </el-button>
          </el-tooltip>
        </div>
        <el-divider direction="vertical" />
        <el-button type="primary" round>发布批注</el-button>
      </div>
    </div>

    <!-- Main Workspace -->
    <div class="immersive-body">
      <!-- Left: Thumbnail Strip -->
      <div class="thumb-sidebar" :class="{ collapsed: hideSidebar }">
        <div class="sidebar-toggle" @click="hideSidebar = !hideSidebar">
          <el-icon><DArrowLeft v-if="!hideSidebar"/><DArrowRight v-else /></el-icon>
        </div>
        <el-scrollbar v-if="!hideSidebar">
          <div class="thumb-list">
            <div 
              v-for="i in 20" 
              :key="i" 
              class="thumb-item" 
              :class="{ active: currentPage === i }"
              @click="currentPage = i"
            >
              <div class="t-num">{{ i }}</div>
              <div class="t-box"></div>
            </div>
          </div>
        </el-scrollbar>
      </div>

      <!-- Center: Content Viewer -->
      <div class="content-viewport">
        <el-scrollbar>
          <div class="canvas-container">
            <div class="pdf-page-real" :style="{ transform: `scale(${zoom / 100})` }">
              <!-- Content Mock -->
              <div class="mock-content">
                <h1>1.2 自动配置原理</h1>
                <p>Spring Boot的自动配置原理是面试中的高频考点。它主要基于 <code>@EnableAutoConfiguration</code> 注解实现...</p>
                <div class="mock-annotation-blue" style="top: 120px; left: 100px;">
                  <div class="ann-popover">此处需要结合源码分析 SpringFactoriesLoader</div>
                </div>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </div>

      <!-- Right: Annotation Management (Floating or Pinned) -->
      <div class="annotation-panel" :class="{ hidden: hideAnnotations }">
        <div class="panel-header">
          <span>本页批注 (3)</span>
          <el-button :icon="Close" link @click="hideAnnotations = true" />
        </div>
        <div class="panel-list">
          <div v-for="item in 3" :key="item" class="ann-card">
            <div class="ann-header">
              <el-tag size="small">文字备注</el-tag>
              <span class="ann-time">14:20</span>
            </div>
            <div class="ann-body">
              建议在这里增加一个时序图，展示配置类的加载顺序。
            </div>
            <div class="ann-footer">
              <el-button link type="primary" size="small">编辑</el-button>
              <el-button link type="danger" size="small">删除</el-button>
            </div>
          </div>
        </div>
        <div class="panel-footer">
          <el-button class="w-full" type="primary" plain :icon="Download">导出 PDF (含批注)</el-button>
        </div>
      </div>
      
      <!-- Annotation Panel Toggle -->
      <div v-if="hideAnnotations" class="ann-toggle-btn" @click="hideAnnotations = false">
        <el-icon><ChatLineRound /></el-icon>
        <span>显示批注</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, markRaw } from 'vue'
import { 
  ArrowLeft, ArrowRight, Plus, Minus, Check, EditPen, 
  Collection, Crop, BrushFilled, DArrowLeft, DArrowRight,
  Close, ChatLineRound, Download, Pointer, ChatDotSquare
} from '@element-plus/icons-vue'

const currentPage = ref(1)
const zoom = ref(100)
const activeTool = ref('pointer')
const hideSidebar = ref(false)
const hideAnnotations = ref(false)

const tools = [
  { id: 'pointer', label: '选择器', icon: markRaw(Pointer) },
  { id: 'text', label: '文字备注', icon: markRaw(EditPen) },
  { id: 'highlight', label: '高亮', icon: markRaw(ChatDotSquare) },
  { id: 'rect', label: '框选', icon: markRaw(Crop) },
  { id: 'eraser', label: '橡皮擦', icon: markRaw(BrushFilled) }
]
</script>

<style scoped>
.annotate-immersive {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: #f0f2f5;
  display: flex;
  flex-direction: column;
  z-index: 2000; /* Over layout */
}

.floating-header {
  height: 64px;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0,0,0,0.05);
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  z-index: 10;
}

.header-left { display: flex; align-items: center; }
.l-title { font-weight: 600; font-size: 16px; color: #1a1a1a; display: block; }
.l-status { font-size: 12px; color: #67C23A; display: flex; align-items: center; gap: 4px; margin-top: 2px; }

.header-center { display: flex; align-items: center; background: #f5f7fa; padding: 4px 16px; border-radius: 32px; }
.p-input { width: 80px; margin: 0 8px; }
.p-total { font-size: 13px; color: #909399; }
.z-val { font-size: 13px; font-weight: 600; min-width: 48px; text-align: center; }

.header-right { display: flex; align-items: center; gap: 12px; }
.tool-group { display: flex; gap: 8px; }

.immersive-body { flex: 1; display: flex; overflow: hidden; position: relative; }

.thumb-sidebar {
  width: 180px; background: #fff; border-right: 1px solid #e4e7ed;
  position: relative; transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.thumb-sidebar.collapsed { width: 0; border: none; }

.sidebar-toggle {
  position: absolute; right: -12px; top: 50%; transform: translateY(-50%);
  width: 24px; height: 48px; background: #fff; border: 1px solid #e4e7ed;
  border-radius: 12px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; z-index: 5; box-shadow: 2px 0 8px rgba(0,0,0,0.05);
}

.thumb-list { padding: 20px; display: flex; flex-direction: column; gap: 16px; }
.thumb-item { cursor: pointer; }
.t-num { font-size: 11px; color: #909399; margin-bottom: 4px; text-align: center; }
.t-box { 
  aspect-ratio: 1/1.414; background: #f5f7fa; border: 2px solid transparent; 
  border-radius: 4px; transition: all 0.2s;
}
.thumb-item.active .t-box { border-color: #409EFF; box-shadow: 0 0 8px rgba(64, 158, 255, 0.3); }

.content-viewport { flex: 1; background: #525659; overflow: hidden; }
.canvas-container { padding: 60px; display: flex; justify-content: center; }

.pdf-page-real {
  width: 842px; /* A4 width */
  height: 1191px; /* A4 height */
  background: #fff;
  box-shadow: 0 8px 32px rgba(0,0,0,0.3);
  transform-origin: top center;
  padding: 80px;
  position: relative;
}

.mock-content h1 { border-bottom: 2px solid #409EFF; padding-bottom: 12px; margin-bottom: 24px; }
.mock-content p { line-height: 2; font-size: 16px; color: #333; }

.mock-annotation-blue {
  position: absolute;
  width: 12px; height: 12px; background: #409EFF; border-radius: 50%;
  box-shadow: 0 0 0 4px rgba(64, 158, 255, 0.2);
}
.ann-popover {
  position: absolute; left: 24px; top: -10px; background: #1a1a1a; color: #fff;
  padding: 8px 12px; border-radius: 4px; font-size: 13px; white-space: nowrap;
  box-shadow: 0 4px 12px rgba(0,0,0,0.2);
}

.annotation-panel {
  width: 320px; background: #fff; border-left: 1px solid #e4e7ed;
  display: flex; flex-direction: column; transition: transform 0.3s;
}
.annotation-panel.hidden { position: absolute; right: -320px; }

.panel-header {
  padding: 20px 24px; border-bottom: 1px solid #f2f6fc;
  display: flex; justify-content: space-between; align-items: center; font-weight: 600;
}

.panel-list { flex: 1; padding: 20px; overflow-y: auto; }
.ann-card {
  background: #f8f9fb; padding: 16px; border-radius: 8px; margin-bottom: 16px;
  border: 1px solid transparent; transition: border 0.2s;
}
.ann-card:hover { border-color: #409EFF; }
.ann-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.ann-time { font-size: 12px; color: #909399; }
.ann-body { font-size: 14px; color: #434343; line-height: 1.6; }
.ann-footer { margin-top: 12px; display: flex; justify-content: flex-end; gap: 12px; }

.panel-footer { padding: 20px 24px; border-top: 1px solid #f2f6fc; }

.ann-toggle-btn {
  position: absolute; right: 24px; bottom: 24px; background: #409EFF; color: #fff;
  padding: 12px 20px; border-radius: 32px; display: flex; align-items: center; gap: 8px;
  cursor: pointer; box-shadow: 0 4px 16px rgba(64, 158, 255, 0.4);
}

.ml-12 { margin-left: 12px; }
.w-full { width: 100%; }
</style>