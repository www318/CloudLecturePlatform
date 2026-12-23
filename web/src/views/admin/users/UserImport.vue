<template>
  <div class="user-import">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">批量导入用户</h2>
      </div>
    </div>

    <el-card shadow="never" class="import-card">
      <el-steps :active="activeStep" finish-status="success" align-center class="mb-40">
        <el-step title="上传文件" />
        <el-step title="数据预览" />
        <el-step title="执行导入" />
      </el-steps>

      <!-- 步骤1：上传文件 -->
      <div v-if="activeStep === 0" class="step-content">
        <div class="upload-area" v-if="!parsing">
          <el-upload
            ref="uploadRef"
            class="upload-demo"
            drag
            action="#"
            :auto-upload="false"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :before-upload="beforeUpload"
            accept=".xlsx,.xls,.csv"
            :limit="1"
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              将文件拖到此处，或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持 Excel (.xlsx) 或 CSV 格式，请先 
                <el-link type="primary" :underline="false" @click="downloadTemplate">
                  <el-icon><Download /></el-icon> 下载模板
                </el-link>
              </div>
            </template>
          </el-upload>
        </div>
        
        <div v-if="parsing" class="parsing-loading">
          <el-icon class="is-loading" :size="48"><Loading /></el-icon>
          <p>正在解析文件...</p>
        </div>
        
        <div v-if="previewData.length > 0 && !parsing" class="preview-ready">
          <el-alert type="success" :closable="false">
            <template #title>
              已成功解析 {{ previewData.length }} 条数据
            </template>
            有效数据: {{ validCount }} 条 | 异常数据: {{ invalidCount }} 条
          </el-alert>
          <el-button type="primary" size="large" class="mt-20" @click="activeStep = 1">
            下一步：查看预览
          </el-button>
        </div>
        
        <div v-if="isExcelFile && currentFile && !parsing" class="excel-ready">
          <el-alert type="info" :closable="false">
            <template #title>
              已选择 Excel 文件: {{ currentFile.name }}
            </template>
            前端不支持预览 Excel 内容，数据将在导入时验证。
          </el-alert>
          <el-button type="primary" size="large" class="mt-20" @click="activeStep = 1">
            下一步：开始导入
          </el-button>
        </div>
        
        <div class="import-tips">
          <h4>注意事项：</h4>
          <ul>
            <li>单次导入建议不超过 2000 条数据</li>
            <li>用户名（账号）不可重复，重复数据将被跳过</li>
            <li>角色字段请填写：学生、教师、管理员</li>
            <li>请为每个账号单独设置初始密码</li>
            <li>文件第一行为表头，不要删除</li>
          </ul>
        </div>
      </div>

      <!-- 步骤2：数据预览 -->
      <div v-if="activeStep === 1" class="step-content">
        <div v-if="previewData.length > 0">
          <div class="preview-stats mb-20">
            <el-row :gutter="20">
              <el-col :span="8">
                <el-statistic title="有效数据" :value="validCount" value-style="color: #67c23a" />
              </el-col>
              <el-col :span="8">
                <el-statistic title="异常数据" :value="invalidCount" value-style="color: #f56c6c" />
              </el-col>
              <el-col :span="8">
                <el-statistic title="总计" :value="previewData.length" />
              </el-col>
            </el-row>
          </div>

          <el-table :data="previewData" height="400" border>
            <el-table-column type="index" label="行号" width="70" />
            <el-table-column prop="username" label="用户名" width="120" />
            <el-table-column prop="name" label="姓名" width="120" />
            <el-table-column prop="role" label="角色" width="100">
              <template #default="{ row }">
                <el-tag :type="getRoleType(row.role)">{{ row.role }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.error ? 'danger' : 'success'">
                  {{ row.error ? '异常' : '正常' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="error" label="备注" show-overflow-tooltip>
              <template #default="{ row }">
                {{ row.error || '-' }}
              </template>
            </el-table-column>
          </el-table>

          <div v-if="invalidCount > 0" class="error-notice mt-20">
            <el-alert
              title="存在异常数据"
              type="warning"
              :description="`有 ${invalidCount} 条数据存在问题，建议修正后重新上传。确认继续导入将跳过异常数据。`"
              show-icon
            />
          </div>
        </div>

        <div v-else class="excel-notice">
          <el-alert
            title="Excel 文件预览"
            type="info"
            description="Excel 文件已选择，将直接进行导入。前端不支持预览 Excel 内容，请确认文件内容正确后点击下方「开始导入」按钮。"
            show-icon
            :closable="false"
          />
          <div class="file-info mt-20">
            <el-icon><Document /></el-icon>
            <span class="ml-10">{{ currentFile?.name }}</span>
          </div>
        </div>
      </div>

      <!-- 步骤3：导入结果 -->
      <div v-if="activeStep === 2" class="step-content result-step">
        <el-result
          :icon="importResult.success ? 'success' : 'error'"
          :title="importResult.success ? '导入完成' : '导入失败'"
          :sub-title="importResult.message"
        >
          <template #extra>
            <div class="result-stats">
              <el-row :gutter="20" class="mb-20">
                <el-col :span="8">
                  <div class="stat-item success">
                    <div class="stat-value">{{ importResult.successCount || 0 }}</div>
                    <div class="stat-label">导入成功</div>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="stat-item warning">
                    <div class="stat-value">{{ importResult.skipCount || 0 }}</div>
                    <div class="stat-label">已存在跳过</div>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="stat-item error">
                    <div class="stat-value">{{ importResult.failCount || 0 }}</div>
                    <div class="stat-label">导入失败</div>
                  </div>
                </el-col>
              </el-row>
            </div>
            <el-button type="primary" @click="$router.push('/admin/users')">返回用户列表</el-button>
            <el-button @click="resetImport">继续导入</el-button>
          </template>
        </el-result>

        <!-- 导入详情 -->
        <div class="import-details mt-20" v-if="hasAnyResults">
          <el-tabs>
            <el-tab-pane label="成功导入" v-if="importResult.successList && importResult.successList.length > 0">
              <el-table :data="importResult.successList" max-height="300">
                <el-table-column type="index" label="序号" width="60" />
                <el-table-column prop="username" label="用户名" width="150" />
                <el-table-column prop="name" label="姓名" width="150" />
                <el-table-column prop="role" label="角色" width="100">
                  <template #default="{ row }">
                    <el-tag size="small" :type="getRoleType(row.role)">{{ row.role }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="line" label="行号" width="80" />
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="已跳过" v-if="importResult.skipCount > 0">
              <el-table :data="skipList" max-height="300">
                <el-table-column type="index" label="序号" width="60" />
                <el-table-column prop="data" label="数据" show-overflow-tooltip />
                <el-table-column prop="reason" label="跳过原因" />
                <el-table-column prop="line" label="行号" width="80" />
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="失败详情" v-if="importResult.failCount > 0">
              <el-table :data="importResult.failList" max-height="300">
                <el-table-column type="index" label="序号" width="60" />
                <el-table-column prop="data" label="数据" show-overflow-tooltip />
                <el-table-column prop="reason" label="失败原因" />
                <el-table-column prop="line" label="行号" width="80" />
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="actions mt-40" v-if="activeStep === 1">
        <el-button @click="activeStep--">上一步</el-button>
        <el-button 
          type="primary" 
          @click="doImport" 
          :loading="loading"
        >
          开始导入
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { ArrowLeft, UploadFilled, Download, Document, Loading } from '@element-plus/icons-vue'
import type { UploadFile, UploadRawFile } from 'element-plus'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

interface PreviewItem {
  username: string;
  name: string;
  role: string;
  password?: string;
  status: string;
  error?: string;
  lineNumber: number;
}

interface ImportResult {
  success: boolean;
  message: string;
  successCount?: number;
  skipCount?: number;
  failCount?: number;
  successList?: any[];
  failList?: any[];
}

const activeStep = ref(0)
const loading = ref(false)
const currentFile = ref<UploadRawFile | null>(null)
const previewData = ref<PreviewItem[]>([])
const parsing = ref(false)
const isExcelFile = ref(false)
const importResult = ref<ImportResult>({
  success: false,
  message: ''
})
const uploadRef = ref()

const validCount = computed(() => previewData.value.filter(i => !i.error).length)
const invalidCount = computed(() => previewData.value.filter(i => i.error).length)
const canProceed = computed(() => {
  if (activeStep.value === 0) {
    // Step 0: Can proceed if file is selected and not currently parsing
    // For CSV: need preview data; For Excel: just need the file
    return currentFile.value !== null && !parsing.value && 
           (previewData.value.length > 0 || isExcelFile.value)
  }
  if (activeStep.value === 1) {
    // Step 1: Can always proceed to import
    return true
  }
  return false
})

const hasAnyResults = computed(() => {
  return (importResult.value.successList?.length || 0) > 0 || 
         (importResult.value.skipCount || 0) > 0 || 
         (importResult.value.failCount || 0) > 0
})

const skipList = computed(() => {
  return importResult.value.failList?.filter((item: any) => 
    item.reason?.includes('用户名已存在')
  ) || []
})

// 下载模板
const downloadTemplate = async () => {
  try {
    // 使用 axios 直接下载，避免响应拦截器处理 blob
    const axios = (await import('axios')).default
    const token = localStorage.getItem('auth_token')
    
    const response = await axios({
      url: '/api/admin/users/template',
      method: 'get',
      responseType: 'blob',
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })
    
    const blob = new Blob([response.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = 'user_import_template.xlsx'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(link.href)
    
    ElMessage.success('模板下载成功')
  } catch (error: any) {
    console.error('下载模板失败:', error)
    if (error.response?.status === 400) {
      ElMessage.error('下载失败：请求格式错误')
    } else {
      ElMessage.error('下载模板失败')
    }
  }
}

// 解析CSV文件
const parseCSV = (content: string): PreviewItem[] => {
  // 处理不同换行符格式：Windows \r\n, Unix \n, old Mac \r
  const lines = content.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n')
  const result: PreviewItem[] = []
  
  // 跳过第一行（表头）
  for (let i = 1; i < lines.length; i++) {
    let line = lines[i].trim()
    
    // 跳过空行和注释行
    if (!line || line.startsWith('#')) {
      continue
    }
    
    const parts = line.split(',')
    const username = (parts[0] || '').trim()
    const name = (parts[1] || '').trim()
    const role = (parts[2] || '').trim()
    const password = (parts[3] || '').trim()
    
    const item: PreviewItem = {
      username,
      name,
      role,
      password,
      status: '正常',
      lineNumber: i + 1
    }
    
    // 验证数据
    const errors: string[] = []
    
    if (!username) {
      errors.push('用户名不能为空')
    }
    if (!name) {
      errors.push('姓名不能为空')
    }
    if (!role) {
      errors.push('角色不能为空')
    } else if (!['学生', '教师', '管理员'].includes(role)) {
      errors.push('角色必须是：学生、教师、管理员')
    }
    
    if (errors.length > 0) {
      item.error = errors.join('；')
      item.status = '异常'
    }
    
    result.push(item)
  }
  
  return result
}

// 文件变更处理
const handleFileChange = (file: any) => {
  console.log('handleFileChange called:', file.name, file)
  
  // 获取文件对象 - Element Plus 可能使用 raw 或 file 属性
  const rawFile = file.raw || file.file || file
  
  if (!rawFile) {
    ElMessage.error('文件读取失败')
    return
  }
  
  currentFile.value = rawFile
  previewData.value = []
  
  // 检查是否是Excel文件
  const isExcel = rawFile.name?.endsWith?.('.xlsx') || rawFile.name?.endsWith?.('.xls') || false
  isExcelFile.value = isExcel
  
  if (isExcel) {
    // Excel文件不在前端预览，直接提示
    ElMessage.success(`已选择 Excel 文件: ${rawFile.name}，点击下一步进行导入`)
    return
  }
  
  // CSV文件在前端预览
  parsing.value = true
  console.log('Starting to read CSV file:', rawFile.name)
  
  const reader = new FileReader()
  reader.onload = (e) => {
    try {
      const content = e.target?.result as string
      console.log('CSV content received, length:', content.length)
      previewData.value = parseCSV(content)
      console.log('Parsed items count:', previewData.value.length)
      parsing.value = false
      if (previewData.value.length > 0) {
        ElMessage.success(`成功读取 ${previewData.value.length} 条数据`)
      } else {
        ElMessage.warning('未解析到有效数据，请检查文件格式')
      }
    } catch (err) {
      console.error('Parse error:', err)
      parsing.value = false
      ElMessage.error('解析CSV文件失败')
    }
  }
  reader.onerror = () => {
    console.error('FileReader error')
    parsing.value = false
    ElMessage.error('读取文件失败')
  }
  reader.readAsText(rawFile, 'UTF-8')
}

const beforeUpload = (file: File) => {
  console.log('beforeUpload called:', file.name)
  return false // 阻止自动上传
}

// 文件移除处理
const handleFileRemove = () => {
  currentFile.value = null
  previewData.value = []
  isExcelFile.value = false
}

// 获取角色标签类型
const getRoleType = (role: string) => {
  const typeMap: Record<string, string> = {
    '学生': 'success',
    '教师': 'warning',
    '管理员': 'danger'
  }
  return typeMap[role] || 'info'
}

// 执行导入
const doImport = async () => {
  if (!currentFile.value) {
    ElMessage.warning('请选择文件')
    return
  }
  
  loading.value = true
  
  try {
    const formData = new FormData()
    formData.append('file', currentFile.value)
    
    const res: any = await request({
      url: '/admin/users/import',
      method: 'post',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    
    importResult.value = res
    activeStep.value = 2
    
    if (res.success) {
      ElMessage.success('导入完成')
    } else {
      ElMessage.error(res.message || '导入失败')
    }
  } catch (error: any) {
    console.error('导入失败:', error)
    importResult.value = {
      success: false,
      message: error.message || '导入失败'
    }
    activeStep.value = 2
    ElMessage.error('导入失败')
  } finally {
    loading.value = false
  }
}

// 下一步
const nextStep = () => {
  if (activeStep.value === 0) {
    // 检查是否有文件
    if (!currentFile.value) {
      ElMessage.warning('请先上传文件')
      return
    }
    
    // 如果是CSV文件且没有解析到数据，提示错误
    const isExcel = currentFile.value.name.endsWith('.xlsx') || currentFile.value.name.endsWith('.xls')
    if (!isExcel && previewData.value.length === 0) {
      ElMessage.warning('未读取到有效数据，请检查文件格式')
      return
    }
    
    activeStep.value = 1
  } else if (activeStep.value === 1) {
    doImport()
  }
}

// 重置导入
const resetImport = () => {
  activeStep.value = 0
  currentFile.value = null
  previewData.value = []
  isExcelFile.value = false
  importResult.value = {
    success: false,
    message: ''
  }
  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }
}
</script>

<style scoped>
.page-header { 
  display: flex; 
  align-items: center; 
  margin-bottom: 24px; 
}
.page-title { 
  margin: 0; 
  font-size: 20px; 
  font-weight: 600; 
}
.import-card { 
  border-radius: 12px; 
  min-height: 500px; 
  display: flex; 
  flex-direction: column; 
}
.step-content { 
  flex: 1; 
  padding: 20px 0; 
}
.upload-area { 
  max-width: 600px; 
  margin: 40px auto; 
}
.upload-area:has(.is-dragover) {
  opacity: 0.8;
}
.import-tips { 
  max-width: 600px; 
  margin: 0 auto; 
  padding: 20px; 
  background: #fdf6ec; 
  border-radius: 8px; 
  color: #e6a23c; 
}
.import-tips h4 { 
  margin: 0 0 10px 0; 
  font-size: 14px; 
}
.import-tips ul { 
  margin: 0; 
  padding-left: 20px; 
  font-size: 13px; 
  line-height: 2; 
}
.actions { 
  display: flex; 
  justify-content: center; 
  gap: 16px; 
  border-top: 1px solid #f0f0f0; 
  padding-top: 30px; 
}
.result-step { 
  display: flex; 
  flex-direction: column;
  align-items: center; 
  justify-content: center; 
}
.ml-10 { 
  margin-left: 10px; 
}
.ml-20 { 
  margin-left: 20px; 
}
.mt-20 { 
  margin-top: 20px; 
}
.mt-40 { 
  margin-top: 40px; 
}
.mb-20 { 
  margin-bottom: 20px; 
}
.mb-40 { 
  margin-bottom: 40px; 
}
.preview-stats {
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
}
.error-notice {
  max-width: 800px;
  margin: 0 auto;
}
.result-stats {
  width: 100%;
  max-width: 600px;
  margin: 20px auto;
}
.stat-item {
  text-align: center;
  padding: 20px;
  border-radius: 8px;
  background: #f5f7fa;
}
.stat-item.success {
  background: #f0f9eb;
}
.stat-item.warning {
  background: #fdf6ec;
}
.stat-item.error {
  background: #fef0f0;
}
.stat-value {
  font-size: 28px;
  font-weight: bold;
  margin-bottom: 8px;
}
.stat-item.success .stat-value {
  color: #67c23a;
}
.stat-item.warning .stat-value {
  color: #e6a23c;
}
.stat-item.error .stat-value {
  color: #f56c6c;
}
.stat-label {
  font-size: 14px;
  color: #606266;
}
.fail-detail {
  width: 100%;
  max-width: 800px;
  margin-top: 30px;
}
.fail-detail h4 {
  margin-bottom: 15px;
  color: #f56c6c;
}
.excel-notice {
  max-width: 600px;
  margin: 40px auto;
}
.file-info {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  font-size: 16px;
}
.file-info .el-icon {
  font-size: 24px;
  color: #409eff;
}
.parsing-loading {
  text-align: center;
  padding: 60px 20px;
  color: #409eff;
}
.parsing-loading p {
  margin-top: 20px;
  font-size: 16px;
}
.preview-ready {
  max-width: 600px;
  margin: 40px auto;
}
.excel-ready {
  max-width: 600px;
  margin: 40px auto;
}
</style>
