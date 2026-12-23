<template>
  <div class="create-post-container">
    <el-button @click="goBack" class="back-btn">
      <el-icon><ArrowLeft /></el-icon> 返回
    </el-button>

    <el-card>
      <template #header>
        <h2>{{ isEdit ? '编辑帖子' : '发布新帖' }}</h2>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入帖子标题" maxlength="200" show-word-limit />
        </el-form-item>

        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" placeholder="请选择分类">
            <el-option value="general" label="综合" />
            <el-option value="question" label="提问" />
            <el-option value="share" label="分享" />
            <el-option value="note" label="笔记" />
          </el-select>
        </el-form-item>

        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如: Java,学习,入门" />
        </el-form-item>

        <el-form-item label="内容" prop="content">
          <div class="editor-container">
            <div class="editor-tabs">
              <el-radio-group v-model="editorMode" size="small">
                <el-radio-button value="write">编辑</el-radio-button>
                <el-radio-button value="split">分屏</el-radio-button>
                <el-radio-button value="preview">预览</el-radio-button>
              </el-radio-group>
              
              <div class="file-upload">
                <el-upload
                  :show-file-list="false"
                  :before-upload="handleImageUpload"
                  accept="image/*"
                  :disabled="uploading"
                >
                  <el-button size="small" :loading="uploading">
                    <el-icon><Picture /></el-icon>
                    上传图片
                  </el-button>
                </el-upload>
                <el-upload
                  :show-file-list="false"
                  :before-upload="handleFileUpload"
                  accept=".docx,.pdf,.txt,.md"
                  :disabled="uploading"
                >
                  <el-button size="small" :loading="uploading">
                    <el-icon><Upload /></el-icon>
                    上传文件
                  </el-button>
                </el-upload>
                <span class="upload-tip">图片最大10MB，文件最大50MB，支持 .docx .pdf .txt .md</span>
              </div>
            </div>

              <div v-if="editorMode === 'write'" class="editor-wrapper">
              <el-input
                v-model="form.content"
                type="textarea"
                :rows="12"
                placeholder="请输入帖子内容，支持Markdown格式"
              />

              <!-- 分屏模式：左边编辑，右边预览 -->
              <div v-if="editorMode === 'split'" class="split-editor">
                <div class="split-left">
                  <el-input
                    v-model="form.content"
                    type="textarea"
                    :rows="18"
                    placeholder="请输入帖子内容，支持Markdown格式"
                  />
                </div>
                <div class="split-right">
                  <div class="preview-content" v-html="markedPreview"></div>
                </div>
              </div>

              <div v-if="editorMode === 'preview'" class="preview-wrapper">
                <div class="images-header">已上传的图片 ({{ uploadedImages.length }})</div>
                <div class="image-list">
                  <div v-for="(img, index) in uploadedImages" :key="'img-'+index" class="image-item">
                    <img :src="img.url" :alt="img.name" />
                    <div class="image-info">
                      <span class="image-name">{{ img.name }}</span>
                      <span class="image-size">{{ img.sizeText }}</span>
                    </div>
                    <el-button type="danger" size="small" circle @click="removeImage(index)">
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>
                </div>
              </div>

              <div v-if="uploadedFiles.length > 0" class="uploaded-files">
                <div class="files-header">已上传的文件 ({{ uploadedFiles.length }})</div>
                <div class="file-list">
                  <div v-for="(file, index) in uploadedFiles" :key="'file-'+index" class="file-item">
                    <el-icon><Document /></el-icon>
                    <div class="file-info">
                      <span class="file-name">{{ file.name }}</span>
                      <span class="file-size">{{ file.sizeText }}</span>
                    </div>
                    <el-button type="danger" size="small" circle @click="removeFile(index)">
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
            
            <div v-else class="preview-wrapper" v-html="renderedContentWithImages"></div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitPost" :loading="submitting">
            {{ isEdit ? '保存修改' : '发布帖子' }}
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Upload, Picture, Delete, Document } from '@element-plus/icons-vue'
import { marked } from 'marked'
import mammoth from 'mammoth'
import { createPost, updatePost, getPostById, convertFileToMarkdown, type ForumPost } from '@/api/forum'

const router = useRouter()
const route = useRoute()

const formRef = ref()
const submitting = ref(false)
const uploading = ref(false)
const editorMode = ref('write')
const uploadedImages = ref<{ name: string, url: string, size: number, sizeText: string }[]>([])
const uploadedFiles = ref<{ name: string, size: number, sizeText: string }[]>([])

const MAX_IMAGE_SIZE = 10 * 1024 * 1024 // 10MB
const MAX_FILE_SIZE = 50 * 1024 * 1024 // 50MB

function formatFileSize(bytes: number): string {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  title: '',
  category: 'general',
  tags: '',
  content: ''
})

const renderedContent = computed(() => {
  if (!form.content) return '<p style="color: #999;">预览区域</p>'
  try {
    return marked(form.content)
  } catch (e) {
    return form.content
  }
})

const renderedContentWithImages = computed(() => {
  let content = renderedContent.value
  if (uploadedImages.value.length > 0) {
    const imagesHtml = uploadedImages.value
      .map(img => `<p><img src="${img.url}" alt="${img.name}" style="max-width: 100%; height: auto;" /></p>`)
      .join('')
    content = content + imagesHtml
  }
  return content
})

const markedPreview = computed(() => {
  if (!form.content) return '<p style="color: #999;">预览区域</p>'
  let content = form.content
  if (uploadedImages.value.length > 0) {
    const imagesHtml = uploadedImages.value
      .map(img => `![${img.name}](${img.url})`)
      .join('\n')
    content = content + '\n\n' + imagesHtml
  }
  try {
    return marked(content)
  } catch (e) {
    return content
  }
})

const rules = {
  title: [{ required: true, message: '请输入帖子标题', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入帖子内容', trigger: 'blur' }]
}

onMounted(async () => {
  if (isEdit.value) {
    await loadPost()
  }
})

async function loadPost() {
  try {
    const id = Number(route.params.id)
    const res = await getPostById(id)
    if (res) {
      form.title = res.title || ''
      form.category = res.category || 'general'
      form.tags = res.tags || ''
      form.content = res.content || ''
    }
  } catch (error) {
    ElMessage.error('加载帖子失败')
    router.push('/forum')
  }
}

async function handleFileUpload(file: File) {
  if (file.size > MAX_FILE_SIZE) {
    ElMessage.warning(`文件大小不能超过 ${formatFileSize(MAX_FILE_SIZE)}`)
    return false
  }

  uploading.value = true
  
  try {
    const filename = file.name.toLowerCase()
    
    if (filename.endsWith('.md')) {
      const text = await file.text()
      form.content += (form.content ? '\n\n' : '') + text
      ElMessage.success('Markdown文件已导入')
      uploadedFiles.value.push({ name: file.name, size: file.size, sizeText: formatFileSize(file.size) })
    } else if (filename.endsWith('.txt')) {
      const text = await file.text()
      form.content += (form.content ? '\n\n' : '') + text
      ElMessage.success('文本文件已导入')
      uploadedFiles.value.push({ name: file.name, size: file.size, sizeText: formatFileSize(file.size) })
    } else if (filename.endsWith('.docx')) {
      const arrayBuffer = await file.arrayBuffer()
      const result = await mammoth.convertToMarkdown({ arrayBuffer })
      form.content += (form.content ? '\n\n' : '') + result.value
      ElMessage.success('Word文档已转换为Markdown')
      uploadedFiles.value.push({ name: file.name, size: file.size, sizeText: formatFileSize(file.size) })
    } else if (filename.endsWith('.pdf')) {
      try {
        const result = await convertFileToMarkdown(file)
        if (result) {
          form.content += (form.content ? '\n\n' : '') + result
          ElMessage.success('PDF文件已转换为Markdown')
        }
        uploadedFiles.value.push({ name: file.name, size: file.size, sizeText: formatFileSize(file.size) })
      } catch (error) {
        ElMessage.warning('PDF转换失败，请复制文本内容粘贴到下方')
      }
    } else {
      ElMessage.warning('不支持的文件类型')
    }
  } catch (error) {
    console.error('File upload error:', error)
    ElMessage.error('文件处理失败')
  } finally {
    uploading.value = false
  }
  
  return false
}

async function handleImageUpload(file: File) {
  if (file.size > MAX_IMAGE_SIZE) {
    ElMessage.warning(`图片大小不能超过 ${formatFileSize(MAX_IMAGE_SIZE)}`)
    return false
  }

  uploading.value = true

  try {
    const reader = new FileReader()
    reader.onload = (e) => {
      uploadedImages.value.push({
        name: file.name,
        url: e.target?.result as string,
        size: file.size,
        sizeText: formatFileSize(file.size)
      })
      ElMessage.success('图片已添加')
    }
    reader.readAsDataURL(file)
  } catch (error) {
    console.error('Image upload error:', error)
    ElMessage.error('图片处理失败')
  } finally {
    uploading.value = false
  }

  return false
}

function removeImage(index: number) {
  uploadedImages.value.splice(index, 1)
}

function removeFile(index: number) {
  uploadedFiles.value.splice(index, 1)
}

async function submitPost() {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return
    
    submitting.value = true
    try {
      const data: Partial<ForumPost> = {
        title: form.title,
        category: form.category,
        tags: form.tags,
        content: form.content
      }
      
      if (isEdit.value) {
        await updatePost(Number(route.params.id), data)
        ElMessage.success('修改成功')
      } else {
        await createPost(data)
        ElMessage.success('发布成功')
      }
      
      router.push('/forum')
    } catch (error) {
      ElMessage.error(isEdit.value ? '修改失败' : '发布失败')
    } finally {
      submitting.value = false
    }
  })
}

function goBack() {
  router.back()
}
</script>

<style scoped>
.create-post-container {
  padding: 20px;
  max-width: 1000px;
  margin: 0 auto;
}

.back-btn {
  margin-bottom: 20px;
}

h2 {
  margin: 0;
}

.el-select {
  width: 100%;
}

.editor-container {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}

.editor-tabs {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px;
  background: #f5f7fa;
  border-bottom: 1px solid #dcdfe6;
}

.file-upload {
  display: flex;
  align-items: center;
  gap: 10px;
}

.upload-tip {
  font-size: 12px;
  color: #909399;
}

.editor-wrapper {
  min-height: 350px;
}

.editor-wrapper :deep(.el-textarea__inner) {
  border: none;
  border-radius: 0;
  resize: none;
}

.uploaded-images {
  margin-top: 15px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}

.images-header {
  font-size: 14px;
  font-weight: bold;
  margin-bottom: 10px;
  color: #303133;
}

.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.image-item {
  position: relative;
  width: 120px;
  padding: 8px;
  background: #fff;
  border-radius: 4px;
  border: 1px solid #eee;
}

.image-item img {
  width: 100%;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
}

.image-info {
  margin-top: 5px;
  font-size: 11px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.image-name {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
}

.image-size {
  color: #67c23a;
}

.image-item :deep(.el-button) {
  position: absolute;
  top: 2px;
  right: 2px;
  padding: 4px;
}

.uploaded-files {
  margin-top: 15px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}

.files-header {
  font-size: 14px;
  font-weight: bold;
  margin-bottom: 10px;
  color: #303133;
}

.file-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.file-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #fff;
  border-radius: 4px;
  border: 1px solid #eee;
  min-width: 200px;
}

.file-item .el-icon {
  font-size: 24px;
  color: #409eff;
}

.file-info {
  flex: 1;
  overflow: hidden;
}

.file-name {
  display: block;
  font-size: 13px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-size {
  font-size: 11px;
  color: #67c23a;
}

.file-item :deep(.el-button) {
  padding: 4px;
}

.preview-wrapper {
  min-height: 350px;
  padding: 20px;
  background: #fff;
  overflow-y: auto;
}

.preview-wrapper :deep(img) {
  max-width: 100%;
  height: auto;
}

.preview-wrapper :deep(h1) {
  font-size: 24px;
  margin: 16px 0;
  border-bottom: 1px solid #eee;
  padding-bottom: 8px;
}

.preview-wrapper :deep(h2) {
  font-size: 20px;
  margin: 14px 0;
}

.preview-wrapper :deep(h3) {
  font-size: 18px;
  margin: 12px 0;
}

.preview-wrapper :deep(p) {
  line-height: 1.8;
  margin: 10px 0;
}

.preview-wrapper :deep(code) {
  background: #f0f0f0;
  padding: 2px 6px;
  border-radius: 3px;
  font-family: monospace;
}

.preview-wrapper :deep(pre) {
  background: #f6f8fa;
  padding: 16px;
  border-radius: 6px;
  overflow-x: auto;
}

.preview-wrapper :deep(pre code) {
  background: none;
  padding: 0;
}

.preview-wrapper :deep(ul), .preview-wrapper :deep(ol) {
  padding-left: 24px;
  margin: 10px 0;
}

.preview-wrapper :deep(blockquote) {
  border-left: 4px solid #409eff;
  margin: 10px 0;
  padding: 10px 16px;
  background: #f9f9f9;
  color: #666;
}

.preview-wrapper :deep(table) {
  width: 100%;
  margin: 1em 0;
  border-collapse: collapse;
}

.preview-wrapper :deep(th),
.preview-wrapper :deep(td) {
  padding: 0.6em 1em;
  border: 1px solid #dcdfe6;
  text-align: left;
}

.preview-wrapper :deep(th) {
  background-color: #f5f7fa;
  font-weight: 600;
}

.preview-wrapper :deep(hr) {
  margin: 1.5em 0;
  border: none;
  border-top: 1px solid #ebeef5;
}

.preview-wrapper :deep(a) {
  color: #409eff;
  text-decoration: none;
}

.preview-wrapper :deep(strong) {
  font-weight: 600;
}

.split-editor {
  display: flex;
  gap: 20px;
  height: 500px;
}

.split-left {
  flex: 1;
  overflow: hidden;
}

.split-left .el-textarea__inner {
  height: 100%;
  resize: none;
}

.split-right {
  flex: 1;
  overflow-y: auto;
  padding: 15px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}

.preview-content {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
}

.preview-content :deep(h1) {
  font-size: 24px;
  margin: 16px 0;
  border-bottom: 1px solid #eee;
  padding-bottom: 8px;
}

.preview-content :deep(h2) {
  font-size: 20px;
  margin: 14px 0;
}

.preview-content :deep(h3) {
  font-size: 18px;
  margin: 12px 0;
}

.preview-content :deep(p) {
  line-height: 1.8;
  margin: 10px 0;
}

.preview-content :deep(code) {
  background: #f0f0f0;
  padding: 2px 6px;
  border-radius: 3px;
  font-family: monospace;
}

.preview-content :deep(pre) {
  background: #f6f8fa;
  padding: 16px;
  border-radius: 6px;
  overflow-x: auto;
}

.preview-content :deep(pre code) {
  background: none;
  padding: 0;
}

.preview-content :deep(ul),
.preview-content :deep(ol) {
  padding-left: 24px;
  margin: 10px 0;
}

.preview-content :deep(blockquote) {
  border-left: 4px solid #409eff;
  margin: 10px 0;
  padding: 10px 16px;
  background: #f9f9f9;
  color: #666;
}

.preview-content :deep(table) {
  width: 100%;
  margin: 1em 0;
  border-collapse: collapse;
}

.preview-content :deep(th),
.preview-content :deep(td) {
  padding: 0.6em 1em;
  border: 1px solid #dcdfe6;
  text-align: left;
}

.preview-content :deep(th) {
  background-color: #f5f7fa;
  font-weight: 600;
}

.preview-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 10px 0;
}

.preview-content :deep(hr) {
  margin: 1.5em 0;
  border: none;
  border-top: 1px solid #ebeef5;
}

.preview-content :deep(a) {
  color: #409eff;
  text-decoration: none;
}

.preview-content :deep(strong) {
  font-weight: 600;
}
</style>
