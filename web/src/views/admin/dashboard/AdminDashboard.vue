<template>
  <div class="admin-dashboard">
    <div class="page-header">
      <h2 class="page-title">平台仪表盘</h2>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="fetchData">刷新数据</el-button>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :span="6" v-for="card in statsCards" :key="card.title">
        <el-card shadow="hover" class="stats-card">
          <div class="card-body">
            <div class="card-icon" :style="{ backgroundColor: card.bgColor }">
              <el-icon :size="24" :color="card.iconColor"><component :is="card.icon" /></el-icon>
            </div>
            <div class="card-info">
              <div class="card-title">{{ card.title }}</div>
              <div class="card-value">{{ card.value }}</div>
              <div class="card-footer">{{ card.footer }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="mt-20">
      <el-col :span="8">
        <el-card shadow="never" class="dashboard-card">
          <template #header>
            <div class="card-header">
              <span class="title">系统统计</span>
            </div>
          </template>
          <div v-if="systemStats" class="system-stats">
            <div class="stat-row">
              <span class="label">用户总数</span>
              <span class="value">{{ systemStats.totalUsers || 0 }}</span>
            </div>
            <div class="stat-row">
              <span class="label">课程总数</span>
              <span class="value">{{ systemStats.totalCourses || 0 }}</span>
            </div>
            <div class="stat-row">
              <span class="label">教师数</span>
              <span class="value">{{ systemStats.totalTeachers || 0 }}</span>
            </div>
            <div class="stat-row">
              <span class="label">学生数</span>
              <span class="value">{{ systemStats.totalStudents || 0 }}</span>
            </div>
          </div>
          <el-skeleton v-else :rows="4" animated />
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card shadow="never" class="dashboard-card">
          <template #header>
            <div class="card-header">
              <span class="title">快捷管理</span>
            </div>
          </template>
          <div class="quick-links">
            <div class="link-item" @click="$router.push('/admin/users')">
              <el-icon :size="32" color="#409EFF"><User /></el-icon>
              <span>用户管理</span>
            </div>
            <div class="link-item" @click="$router.push('/admin/courses')">
              <el-icon :size="32" color="#67C23A"><Files /></el-icon>
              <span>课程管理</span>
            </div>
            <div class="link-item" @click="$router.push('/admin/categories')">
              <el-icon :size="32" color="#E6A23C"><Folder /></el-icon>
              <span>分类管理</span>
            </div>
            <div class="link-item" @click="$router.push('/admin/config')">
              <el-icon :size="32" color="#F56C6C"><Setting /></el-icon>
              <span>系统配置</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, markRaw } from 'vue'
import { Refresh, User, Document, View, PieChart, Files, Folder, Setting } from '@element-plus/icons-vue'
import * as AdminAPI from '@/api/admin'
import * as StatsAPI from '@/api/user'

interface SystemStats {
  totalUsers: number;
  totalCourses: number;
  totalTeachers: number;
  totalStudents: number;
  totalActiveUsers: number;
}

const systemStats = ref<SystemStats | null>(null)

const statsCards = computed(() => [
  {
    title: '总用户数',
    value: systemStats.value?.totalUsers || 0,
    footer: `教师${systemStats.value?.totalTeachers || 0} / 学生${systemStats.value?.totalStudents || 0}`,
    icon: markRaw(User),
    bgColor: '#e6f7ff',
    iconColor: '#1890ff'
  },
  {
    title: '总课程数',
    value: systemStats.value?.totalCourses || 0,
    footer: '已发布课程',
    icon: markRaw(Document),
    bgColor: '#f6ffed',
    iconColor: '#52c41a'
  },
  {
    title: '活跃用户',
    value: systemStats.value?.totalActiveUsers || 0,
    footer: '今日活跃',
    icon: markRaw(View),
    bgColor: '#fff7e6',
    iconColor: '#fa8c16'
  },
  {
    title: '平台数据',
    value: '正常',
    footer: '系统运行中',
    icon: markRaw(PieChart),
    bgColor: '#fff1f0',
    iconColor: '#f5222d'
  }
])

onMounted(async () => {
  await fetchData()
})

async function fetchData() {
  try {
    const [adminStats, overview] = await Promise.all([
      AdminAPI.getStats(),
      StatsAPI.getHomeOverview()
    ])
    systemStats.value = (adminStats as unknown as SystemStats) || {}
    Object.assign(systemStats.value, overview)
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.stats-card { border: none; border-radius: 12px; }

.card-body { display: flex; align-items: center; gap: 16px; }

.card-icon {
  width: 54px;
  height: 54px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-title { font-size: 13px; color: #8c8c8c; margin-bottom: 4px; }
.card-value { font-size: 24px; font-weight: bold; color: #262626; margin-bottom: 4px; }
.card-footer { font-size: 12px; color: #bfbfbf; }

.dashboard-card { border-radius: 12px; height: 280px; }

.card-header { display: flex; align-items: center; gap: 10px; }
.card-header .title { font-weight: bold; color: #262626; }

.system-stats { display: flex; flex-direction: column; gap: 20px; padding: 20px 0; }
.stat-row { display: flex; justify-content: space-between; align-items: center; }
.stat-row .label { font-size: 14px; color: #606266; }
.stat-row .value { font-size: 18px; font-weight: bold; color: #262626; }

.quick-links { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; padding: 20px 0; }
.link-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 24px;
  background: #f8f9fb;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
}
.link-item:hover { background: #ecf5ff; transform: translateY(-4px); }
.link-item span { font-size: 14px; color: #606266; }

.mt-20 { margin-top: 20px; }
</style>
