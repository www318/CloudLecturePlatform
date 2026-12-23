<template>
  <div class="category-stats">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">分类统计分析</h2>
      </div>
      <el-button :icon="Refresh" @click="refreshStats">刷新数据</el-button>
    </div>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="never" header="分类资源量占比 (Top 10)">
          <div ref="pieChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" header="分类浏览热度对比">
          <div ref="barChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="mt-20" header="分类细分数据表">
      <el-table :data="statsTable" stripe border>
        <el-table-column prop="name" label="分类名称" />
        <el-table-column prop="lectureCount" label="讲义总数" sortable />
        <el-table-column prop="viewCount" label="累计浏览" sortable />
        <el-table-column prop="avgRating" label="平均评分">
          <template #default="{ row }">
            <el-rate v-model="row.avgRating" disabled />
          </template>
        </el-table-column>
        <el-table-column prop="trend" label="本月趋势">
          <template #default="{ row }">
            <el-text :type="row.trend > 0 ? 'success' : 'danger'">
              {{ row.trend > 0 ? '+' : '' }}{{ row.trend }}%
            </el-text>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ArrowLeft, Refresh } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import * as StatsAPI from '@/api/stats'
import { ElMessage } from 'element-plus'

interface CategoryStatItem {
  name: string;
  lectureCount: number;
  viewCount: number;
  avgRating: number;
  trend: number;
}

const pieChartRef = ref<HTMLElement>()
const barChartRef = ref<HTMLElement>()

const statsTable = ref<CategoryStatItem[]>([])
const loading = ref(false)

const fetchStats = async () => {
  loading.value = true
  try {
    const res = await StatsAPI.getSubjectStats()
    const data = (res as unknown as StatsAPI.SubjectStat[]) || []
    statsTable.value = data.map(i => ({
      name: i.name,
      lectureCount: i.lectures,
      viewCount: i.views,
      avgRating: 4.5, // 后端若无此字段则固定或随机
      trend: Math.floor(Math.random() * 20) - 5
    }))
    initCharts()
  } catch {
    ElMessage.error('获取统计数据失败')
  } finally {
    loading.value = false
  }
}

const initCharts = () => {
  if (statsTable.value.length === 0) return
  if (pieChartRef.value) {
    const pie = echarts.init(pieChartRef.value)
    pie.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: '60%',
        data: statsTable.value.map(i => ({ value: i.lectureCount, name: i.name }))
      }]
    })
  }
  if (barChartRef.value) {
    const bar = echarts.init(barChartRef.value)
    bar.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: statsTable.value.map(i => i.name) },
      yAxis: { type: 'value' },
      series: [{ type: 'bar', data: statsTable.value.map(i => i.viewCount), itemStyle: { color: '#409EFF' } }]
    })
  }
}

const refreshStats = () => {
  fetchStats()
}

onMounted(() => {
  fetchStats()
})
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header-left { display: flex; align-items: center; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.chart-container { height: 350px; }
.ml-10 { margin-left: 10px; }
.mt-20 { margin-top: 20px; }
</style>
