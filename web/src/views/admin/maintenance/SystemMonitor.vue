<template>
  <div class="system-monitor">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">系统异常监控</h2>
      </div>
      <div class="header-actions">
        <el-button type="warning" plain @click="handleMarkAll">一键忽略</el-button>
        <el-button type="primary" :icon="Refresh" @click="fetchExceptions">立即刷新</el-button>
      </div>
    </div>

    <div class="monitor-summary mb-20">
      <el-row :gutter="20">
        <el-col :span="6" v-for="s in summary" :key="s.label">
          <el-card shadow="never" class="summary-card">
            <div class="s-label">{{ s.label }}</div>
            <div class="s-value" :class="s.type">{{ s.value }}</div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <el-card shadow="never" class="exception-table-card">
      <template #header>
        <div class="table-header">
          <span>待处理异常列表</span>
          <el-radio-group v-model="filterLevel" size="small">
            <el-radio-button value="all">全部</el-radio-button>
            <el-radio-button value="critical">致命</el-radio-button>
            <el-radio-button value="warning">警告</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-table :data="filteredExceptions" stripe v-loading="loading">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="ex-detail">
              <p><strong>异常堆栈：</strong></p>
              <pre class="stack-trace">{{ row.stack }}</pre>
              <p><strong>环境变量：</strong> {{ row.env }}</p>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="type" label="异常类型" width="150" />
        <el-table-column prop="level" label="级别" width="100">
          <template #default="{ row }">
            <el-tag :type="row.level === '致命' ? 'danger' : 'warning'">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="异常信息" min-width="300" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleResolve(row)">标记已修复</el-button>
            <el-button link type="info" @click="handleIgnore(row)">忽略</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ArrowLeft, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as AdminAPI from '@/api/admin'

interface SystemException {
  id: number;
  time: string;
  type: string;
  level: string;
  message: string;
  stack: string;
  env: string;
}

interface MonitorSummary {
  label: string;
  value: number | string;
  type: string;
}

const loading = ref(false)
const filterLevel = ref('all')
const exceptions = ref<SystemException[]>([])

const summary = ref<MonitorSummary[]>([
  { label: '今日异常总数', value: 24, type: 'info' },
  { label: '未处理致命', value: 3, type: 'danger' },
  { label: '已处理总数', value: 156, type: 'success' },
  { label: '系统健康度', value: '98%', type: 'warning' },
])

const filteredExceptions = computed(() => {
  if (filterLevel.value === 'all') return exceptions.value
  const levelText = filterLevel.value === 'critical' ? '致命' : '警告'
  return exceptions.value.filter(e => e.level === levelText)
})

interface ExceptionResponse {
  data: SystemException[];
}

const fetchExceptions = async () => {
  loading.value = true
  try {
    const res = await AdminAPI.getSystemExceptions() as unknown as ExceptionResponse
    exceptions.value = res?.data || []
  } catch (error) {
    console.error('获取异常监控失败:', error)
  } finally {
    loading.value = false
  }
}

const handleResolve = (row: SystemException) => {
  ElMessage.success(`已标记修复: ${row.type}`)
}

const handleIgnore = (row: SystemException) => {
  ElMessage.info(`已忽略: ${row.type}`)
}

const handleMarkAll = () => {
  ElMessageBox.confirm('确定要忽略所有当前未处理的异常吗？', '提示')
    .then(() => ElMessage.success('已全部标记为忽略'))
}

onMounted(() => {
  fetchExceptions()
})
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header-left { display: flex; align-items: center; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.summary-card { text-align: center; border-radius: 12px; }
.s-label { font-size: 13px; color: #909399; margin-bottom: 8px; }
.s-value { font-size: 24px; font-weight: bold; }
.s-value.danger { color: #f5222d; }
.s-value.warning { color: #e6a23c; }
.s-value.success { color: #67c23a; }

.exception-table-card { border-radius: 12px; }
.table-header { display: flex; justify-content: space-between; align-items: center; }

.ex-detail { padding: 20px; background: #f8f9fb; border-radius: 8px; }
.stack-trace { font-family: monospace; font-size: 12px; color: #f5222d; background: #fff; padding: 10px; border: 1px solid #f0f0f0; overflow-x: auto; }

.ml-10 { margin-left: 10px; }
.mb-20 { margin-bottom: 20px; }
</style>
