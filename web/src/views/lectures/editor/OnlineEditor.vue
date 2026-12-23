<template>
  <div class="online-editor-container">
    <!-- Editor Header Toolbar -->
    <div class="editor-header">
      <div class="header-left">
        <el-button link :icon="ArrowLeft" @click="$router.back()">返回</el-button>
        <el-divider direction="vertical" />
        <div class="doc-title-wrap">
          <el-icon color="#409EFF" class="mr-8"><Document /></el-icon>
          <el-input v-model="docTitle" class="doc-title-input" variant="unstyled" />
        </div>
        <el-tag size="small" type="info" class="ml-12">最后保存: 14:30:25</el-tag>
      </div>
      
      <div class="header-right">
        <el-button-group class="mr-16">
          <el-tooltip content="导出为 PDF" placement="bottom">
            <el-button :icon="Download" @click="handleExport('pdf')">PDF</el-button>
          </el-tooltip>
          <el-tooltip content="导出为 Word" placement="bottom">
            <el-button :icon="Files" @click="handleExport('word')">Word</el-button>
          </el-tooltip>
        </el-button-group>
        
        <el-button type="primary" :icon="Check" @click="handleSave">保存讲义</el-button>
        <el-button type="success" :icon="Share">立即发布</el-button>
      </div>
    </div>

    <!-- Main Editor Layout -->
    <div class="editor-layout">
      <!-- Left: Outline/Assets -->
      <div class="editor-sidebar left">
        <el-tabs v-model="leftTab" stretch>
          <el-tab-pane name="outline">
            <template #label><el-icon><List /></el-icon></template>
            <div class="sidebar-content outline-list">
              <div v-for="h in mockOutline" :key="h.id" class="outline-item" :class="'h' + h.level">
                {{ h.text }}
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane name="assets">
            <template #label><el-icon><Picture /></el-icon></template>
            <div class="sidebar-content asset-grid">
              <div v-for="i in 4" :key="i" class="asset-item">
                <el-icon :size="24"><Picture /></el-icon>
              </div>
              <div class="asset-upload">
                <el-icon><Plus /></el-icon>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>

      <!-- Center: Canvas Area -->
      <div class="editor-canvas-wrap">
        <div class="canvas-toolbar">
          <el-button-group>
            <el-button size="small" :icon="EditPen" />
            <el-button size="small" :icon="Edit" />
            <el-button size="small" :icon="Link" />
          </el-button-group>
          <el-divider direction="vertical" />
          <el-select v-model="fontSize" size="small" style="width: 80px">
            <el-option label="14px" value="14px" />
            <el-option label="16px" value="16px" />
            <el-option label="18px" value="18px" />
          </el-select>
          <el-divider direction="vertical" />
          <el-button size="small" :icon="Printer" />
        </div>

        <div class="document-page">
          <!-- Rich Text Content Area -->
          <div 
            class="editable-content" 
            contenteditable="true" 
            @input="handleInput"
            ref="editorRef"
          >
            <h1>{{ docTitle }}</h1>
            <p>这是一份在线编辑的讲义草稿。您可以直接在这里输入内容，支持富文本格式。</p>
            <h2>一、 核心知识点</h2>
            <p>1. SpringBoot 自动配置原理...</p>
            <p>2. Vue3 组合式 API 优势...</p>
            <p>在此处插入代码块或图片以丰富讲义内容。</p>
            <div class="mock-code-block">
              <code>@SpringBootApplication<br/>public class Application { ... }</code>
            </div>
          </div>
        </div>
      </div>

      <!-- Right: AI Assistant / Inspector -->
      <div class="editor-sidebar right">
        <div class="sidebar-header">
          <el-icon color="#409EFF"><MagicStick /></el-icon>
          <span>AI 写作助手</span>
        </div>
        <div class="ai-box">
          <div class="ai-msg bot">
            您可以尝试选中一段文字，让我帮您“扩写”或“润色”。
          </div>
          <div class="ai-input-wrap mt-20">
            <el-input 
              v-model="aiPrompt" 
              type="textarea" 
              :rows="3" 
              placeholder="描述您的写作需求..." 
            />
            <el-button type="primary" size="small" class="mt-8" block>生成内容</el-button>
          </div>
        </div>
        
        <el-divider />
        
        <div class="inspector-section">
          <div class="label">文档信息</div>
          <div class="meta-row"><span>字符数:</span> <span>1,245</span></div>
          <div class="meta-row"><span>预计阅读:</span> <span>5 分钟</span></div>
          <div class="meta-row"><span>引用文献:</span> <span>2 篇</span></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { 
  ArrowLeft, Document, Check, Share, Download, Files,
  List, Picture, Plus, EditPen, Edit, Link, Printer, 
  MagicStick 
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const docTitle = ref('SpringBoot 核心讲义 (在线编辑版)')
const leftTab = ref('outline')
const fontSize = ref('16px')
const aiPrompt = ref('')
const editorRef = ref(null)

const mockOutline = [
  { id: 1, text: 'SpringBoot 简介', level: 1 },
  { id: 2, text: '自动配置原理', level: 2 },
  { id: 3, text: '核心注解解析', level: 2 },
  { id: 4, text: '实战：构建 RESTful API', level: 1 },
  { id: 5, text: '总结与思考', level: 1 },
]

const handleInput = (e: any) => {
  // Logic to sync content
}

const handleSave = () => {
  ElMessage.success('讲义内容已同步至云端')
}

const handleExport = (type?: string) => {
  const format = type?.toUpperCase() || 'PDF'
  ElMessage.info(`正在将文档转换为 ${format} 格式并下载...`)
}
</script>

<style scoped>
.online-editor-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f0f2f5;
  overflow: hidden;
  margin: -24px -40px; /* Offset the parent layout padding if necessary */
}

/* Header */
.editor-header {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e6e8eb;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  flex-shrink: 0;
}

.header-left { display: flex; align-items: center; }
.doc-title-wrap { display: flex; align-items: center; margin-left: 12px; }
.doc-title-input :deep(.el-input__wrapper) {
  box-shadow: none !important;
  font-weight: bold;
  font-size: 16px;
  width: 300px;
}

/* Layout */
.editor-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.editor-sidebar {
  width: 260px;
  background: #fff;
  border-right: 1px solid #e6e8eb;
  display: flex;
  flex-direction: column;
}
.editor-sidebar.right { width: 280px; border-right: none; border-left: 1px solid #e6e8eb; padding: 20px; }

.sidebar-content { padding: 16px; }
.outline-item { padding: 8px 12px; cursor: pointer; border-radius: 4px; font-size: 14px; color: #595959; }
.outline-item:hover { background: #f5f7fa; color: #409eff; }
.outline-item.h1 { font-weight: bold; }
.outline-item.h2 { padding-left: 24px; font-size: 13px; }

.asset-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.asset-item, .asset-upload {
  height: 100px; background: #f8f9fb; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  border: 1px dashed #dcdfe6; cursor: pointer; color: #bfbfbf;
}
.asset-upload:hover { border-color: #409eff; color: #409eff; }

/* Canvas */
.editor-canvas-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  overflow-y: auto;
  padding: 20px;
}

.canvas-toolbar {
  background: #fff;
  padding: 8px 20px;
  border-radius: 30px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  position: sticky;
  top: 0;
  z-index: 10;
}

.document-page {
  width: 800px;
  min-height: 1131px; /* A4 Ratio */
  background: #fff;
  box-shadow: 0 0 20px rgba(0,0,0,0.05);
  padding: 80px 100px;
}

.editable-content {
  outline: none;
  font-size: 16px;
  line-height: 1.8;
  color: #262626;
}
.editable-content h1 { font-size: 32px; margin-bottom: 24px; text-align: center; }
.editable-content h2 { font-size: 24px; margin: 32px 0 16px; border-left: 4px solid #409eff; padding-left: 16px; }

.mock-code-block {
  background: #282c34;
  color: #abb2bf;
  padding: 16px;
  border-radius: 8px;
  font-family: monospace;
  margin: 20px 0;
}

/* AI Sidebar */
.sidebar-header { display: flex; align-items: center; gap: 8px; font-weight: bold; margin-bottom: 20px; }
.ai-msg { background: #f0f7ff; padding: 12px; border-radius: 12px; font-size: 13px; color: #409eff; border: 1px solid #d9ecff; }

.inspector-section .label { font-size: 12px; color: #909399; font-weight: bold; margin-bottom: 12px; }
.meta-row { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 8px; color: #595959; }

.ml-12 { margin-left: 12px; }
.mr-8 { margin-right: 8px; }
.mr-16 { margin-right: 16px; }
.mt-20 { margin-top: 20px; }
.mt-8 { margin-top: 8px; }
</style>