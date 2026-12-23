<template>
  <div class="maintenance-tools">
    <div class="page-header">
      <h2 class="page-title">运维工具</h2>
      <el-button :icon="Refresh" @click="refreshStatus">刷新状态</el-button>
    </div>

    <el-row :gutter="20">
      <!-- Card 1: Cache -->
      <el-col :span="8">
        <el-card shadow="never" class="tool-card">
          <template #header>
            <div class="card-header">
              <el-icon :size="20" class="mr-8"><Coin /></el-icon>
              <span>缓存管理</span>
            </div>
          </template>
          <div class="card-body">
            <div class="stat-info">
              <div class="stat-row">
                <span class="label">已用缓存</span>
                <span class="value">{{ cacheStats.used }} GB</span>
              </div>
              <el-progress :percentage="cacheStats.percentage" :stroke-width="12" />
              <div class="total-label">总容量 {{ cacheStats.total }} GB</div>
            </div>
            <div class="actions mt-20">
              <el-button type="danger" style="width: 100%" @click="clearAllCache">清理全部缓存</el-button>
              <el-button type="primary" plain style="width: 100%; margin: 12px 0 0 0" @click="clearExpiredCache">清理过期缓存</el-button>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- Card 2: Logs -->
      <el-col :span="8">
        <el-card shadow="never" class="tool-card">
          <template #header>
            <div class="card-header">
              <el-icon :size="20" class="mr-8"><Document /></el-icon>
              <span>系统日志摘要</span>
            </div>
          </template>
          <div class="card-body">
            <div class="filter-mini mb-12">
              <el-select v-model="logType" size="small" style="width: 100px">
                <el-option label="全部类型" value="all" />
                <el-option label="操作日志" value="op" />
                <el-option label="错误日志" value="error" />
              </el-select>
              <el-button link type="primary" size="small" class="ml-auto" @click="$router.push('/admin/maintenance/logs')">完整日志</el-button>
            </div>
            <el-scrollbar height="180px">
              <div class="log-list">
                <div v-for="log in miniLogs" :key="log.id" class="log-item">
                  <span class="log-time">{{ log.time }}</span>
                  <span class="log-user">{{ log.user }}</span>
                  <span class="log-content">{{ log.content }}</span>
                  <el-tag size="small" :type="log.status === '成功' ? 'success' : 'danger'">{{ log.status }}</el-tag>
                </div>
              </div>
            </el-scrollbar>
          </div>
        </el-card>
      </el-col>

      <!-- Card 3: Monitor -->
      <el-col :span="8">
        <el-card shadow="never" class="tool-card">
          <template #header>
            <div class="card-header">
              <el-icon :size="20" class="mr-8"><Cpu /></el-icon>
              <span>异常监控</span>
            </div>
          </template>
          <div class="card-body">
            <div class="monitor-status" :class="{ danger: exceptions.length > 0 }">
              <el-icon :size="48">
                <CircleCheck v-if="exceptions.length === 0" />
                <Warning v-else />
              </el-icon>
              <div class="status-text">
                {{ exceptions.length === 0 ? '无未处理异常' : `${exceptions.length} 条待处理异常` }}
              </div>
            </div>
            <div class="exception-list mt-20" v-if="exceptions.length > 0">
              <div v-for="ex in exceptions" :key="ex.id" class="ex-item">
                <div class="ex-info">
                  <div class="ex-type">{{ ex.type }}</div>
                  <div class="ex-meta">{{ ex.time }} · 影响：{{ ex.scope }}</div>
                </div>
                <div class="ex-ops">
                  <el-button link type="primary">处理</el-button>
                  <el-button link type="info">忽略</el-button>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import {
  Refresh, Coin, Document, Cpu, CircleCheck, Warning
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as AdminAPI from '@/api/admin'

interface SystemLog {
  id: number;
  time: string;
  user: string;
  content: string;
  status: string;
}

interface SystemException {
  id: number;
  type: string;
  time: string;
  scope: string;
}

const logType = ref('all')
const isLoading = ref(false)
const miniLogs = ref<SystemLog[]>([])
const exceptions = ref<SystemException[]>([])
const cacheStats = ref({ used: 0, total: 0, percentage: 0 })

onMounted(() => {
  refreshStatus()
})

async function fetchLogs() {
  try {
    isLoading.value = true
    const res = await AdminAPI.getSystemLogs({ type: logType.value, limit: 10 })
    miniLogs.value = (res.data || []).slice(0, 10)
  } catch (error) {
    console.error('获取日志失败:', error)
  } finally {
    isLoading.value = false
  }
}

async function fetchExceptions() {
  try {
    const res = await AdminAPI.getSystemExceptions()
    exceptions.value = (res.data || [])
  } catch (error) {
    console.error('获取异常失败:', error)
  }
}

async function fetchCacheStats() {
  try {
    const res = await AdminAPI.getCacheStats()
    cacheStats.value = res.data || { used: 0, total: 0, percentage: 0 }
  } catch (error) {
    console.error('获取缓存统计失败:', error)
    cacheStats.value = { used: 0, total: 0, percentage: 0 }
  }
}

const refreshStatus = async () => {
  await fetchLogs()
  await fetchExceptions()
  await fetchCacheStats()
  ElMessage.success('运维状态已更新')
}

const clearAllCache = async () => {
  try {
    await ElMessageBox.confirm('确定要清理所有系统缓存吗？这将导致短时间内响应变慢。', '危险操作', {
      confirmButtonText: '确定清理',
      confirmButtonClass: 'el-button--danger',
      type: 'error'
    })
    await AdminAPI.clearAllCache()
    ElMessage.success('已启动全量缓存清理计划')
  } catch (err) {
    console.error('清理缓存失败:', err)
  }
}

const clearExpiredCache = async () => {
  try {
    await AdminAPI.clearExpiredCache()
    ElMessage.success('过期缓存清理完成')
  } catch (err) {
    console.error('清理过期缓存失败:', err)
  }
}
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.tool-card { border-radius: 12px; height: 420px; }

.card-header { display: flex; align-items: center; font-weight: bold; }

.stat-info { margin-top: 10px; }
.stat-row { display: flex; justify-content: space-between; margin-bottom: 12px; }
.stat-row .label { font-size: 14px; color: #606266; }
.stat-row .value { font-weight: bold; font-size: 18px; color: #262626; }
.total-label { font-size: 12px; color: #909399; margin-top: 8px; text-align: right; }

.filter-mini { display: flex; align-items: center; border-bottom: 1px solid #f0f2f5; padding-bottom: 10px; }

.log-item {
  padding: 8px 0;
  border-bottom: 1px solid #f9f9f9;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}
.log-time { color: #bfbfbf; }
.log-user { font-weight: 500; color: #595959; min-width: 45px; }
.log-content { flex: 1; color: #8c8c8c; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.monitor-status {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px 0;
  color: #67c23a;
}
.monitor-status.danger { color: #f5222d; }
.status-text { margin-top: 12px; font-size: 16px; font-weight: 500; }

.ex-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background: #fff1f0;
  border-radius: 8px;
  margin-bottom: 10px;
}
.ex-type { font-size: 14px; font-weight: bold; color: #f5222d; margin-bottom: 4px; }
.ex-meta { font-size: 11px; color: #909399; }

.mr-8 { margin-right: 8px; }
.ml-auto { margin-left: auto; }
.mb-12 { margin-bottom: 12px; }
.mt-20 { margin-top: 20px; }
</style>
