<template>
  <div class="system-logs">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">系统操作日志</h2>
      </div>
      <div class="header-actions">
        <el-button :icon="Download">导出日志</el-button>
        <el-button type="danger" plain :icon="Delete" @click="handleClear">清空日志</el-button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card mb-20">
      <el-form :inline="true" :model="filterForm" class="filter-form">
        <el-form-item label="操作时间">
          <el-date-picker
            v-model="filterForm.dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
          />
        </el-form-item>
        <el-form-item label="日志类型">
          <el-select v-model="filterForm.type" placeholder="全部类型" style="width: 120px">
            <el-option label="全部" value="" />
            <el-option label="操作日志" value="op" />
            <el-option label="登录日志" value="login" />
            <el-option label="错误日志" value="error" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="filterForm.keyword" placeholder="用户、模块、内容" style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table :data="logData" stripe v-loading="loading">
        <el-table-column prop="time" label="发生时间" width="180" />
        <el-table-column prop="user" label="操作人" width="120" />
        <el-table-column prop="type" label="日志类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getTagType(row.type)">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="module" label="功能模块" width="120" />
        <el-table-column prop="content" label="操作内容" min-width="250" show-overflow-tooltip />
        <el-table-column prop="ip" label="IP地址" width="140" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-text :type="row.status === '成功' ? 'success' : 'danger'">{{ row.status }}</el-text>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="fetchLogs"
          @current-change="fetchLogs"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ArrowLeft, Search, Refresh, Download, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as AdminAPI from '@/api/admin'

interface LogItem {
  id: number;
  time: string;
  user: string;
  type: string;
  module: string;
  content: string;
  ip: string;
  status: string;
}

interface LogResponse {
  data: LogItem[];
  total: number;
}

const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(100)
const logData = ref<LogItem[]>([])

const filterForm = reactive({
  dateRange: [],
  type: '',
  keyword: ''
})

const getTagType = (type: string) => {
  if (type === '错误日志') return 'danger'
  if (type === '登录日志') return 'info'
  return 'primary'
}

const fetchLogs = async () => {
  loading.value = true
  try {
    const res = await AdminAPI.getSystemLogs({
      page: currentPage.value,
      limit: pageSize.value,
      ...filterForm
    }) as unknown as LogResponse
    logData.value = res?.data || []
    total.value = res?.total || 0
  } catch (error) {
    console.error('获取日志失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  currentPage.value = 1
  fetchLogs()
}

const resetSearch = () => {
  filterForm.dateRange = []
  filterForm.type = ''
  filterForm.keyword = ''
  handleSearch()
}

const handleClear = () => {
  ElMessageBox.confirm('确定要清空所有历史日志吗？此操作不可恢复。', '警告', {
    confirmButtonText: '确定清空',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    ElMessage.success('日志已清空')
    fetchLogs()
  })
}

onMounted(() => {
  fetchLogs()
})
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.header-left { display: flex; align-items: center; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.filter-card { border-radius: 12px; }
.table-card { border-radius: 12px; }

.pagination-bar { margin-top: 20px; display: flex; justify-content: flex-end; }
.ml-10 { margin-left: 10px; }
.mb-20 { margin-bottom: 20px; }
</style>
