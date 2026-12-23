<template>
  <div class="admin-stats">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">数据统计</h2>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          class="ml-20"
        />
      </div>
      <div class="header-right">
        <el-dropdown split-button type="primary" @click="handleExport">
          导出报表
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item>导出当前页 (Excel)</el-dropdown-item>
              <el-dropdown-item>导出全量数据 (PDF)</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button :icon="Refresh" class="ml-10" @click="refreshData">刷新数据</el-button>
      </div>
    </div>

    <el-tabs v-model="activeStatTab" type="card" class="stat-tabs">
      <el-tab-pane label="平台整体统计" name="overall">
        <el-row :gutter="20">
          <el-col :span="6" v-for="s in overallStats" :key="s.label">
            <el-card shadow="never" class="stat-mini-card">
              <div class="mini-val">{{ s.value }}</div>
              <div class="mini-label">{{ s.label }}</div>
            </el-card>
          </el-col>
        </el-row>
        <el-card shadow="never" class="mt-20">
          <template #header>
            <div class="card-header">平台访问与下载趋势</div>
          </template>
          <div ref="overallChartRef" class="chart-container"></div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="学科维度统计" name="subject">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-card shadow="never" header="学科讲义分布占比">
              <div ref="subjectPieRef" class="chart-container"></div>
            </el-card>
          </el-col>
          <el-col :span="12">
            <el-card shadow="never" header="学科访问量对比">
              <div ref="subjectBarRef" class="chart-container"></div>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>

      <el-tab-pane label="明细数据汇总" name="user">
        <el-row :gutter="20">
          <el-col :span="14">
            <el-card shadow="never" header="教师活跃度排行 (TOP 10)">
              <div ref="teacherRankRef" class="chart-container"></div>
            </el-card>
          </el-col>
          <el-col :span="10">
            <el-card shadow="never" header="学生学习行为分布">
              <div ref="studentBehaviorRef" class="chart-container"></div>
            </el-card>
          </el-col>
        </el-row>
        <el-card shadow="never" header="明细数据汇总" class="mt-20">
          <el-table :data="detailRecords" stripe size="small">
            <el-table-column prop="username" label="用户名" />
            <el-table-column prop="role" label="身份" />
            <el-table-column prop="upload" label="上传数" sortable />
            <el-table-column prop="view" label="浏览数" sortable />
            <el-table-column prop="download" label="下载数" sortable />
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="报表导出" name="export">
        <el-card shadow="never" class="export-card">
          <div class="export-header">
            <h3>报表导出中心</h3>
            <p>选择需要的维度和时间范围，生成系统分析报告</p>
          </div>
          <el-form label-width="120px" class="export-form mt-32">
            <el-form-item label="报表类型">
              <el-radio-group v-model="exportConfig.type">
                <el-radio value="daily">日运行简报</el-radio>
                <el-radio value="weekly">周度分析报告</el-radio>
                <el-radio value="monthly">月度运营报告</el-radio>
                <el-radio value="custom">自定义明细</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="包含模块">
              <el-checkbox-group v-model="exportConfig.modules">
                <el-checkbox value="user">用户信息</el-checkbox>
                <el-checkbox value="lecture">讲义数据</el-checkbox>
                <el-checkbox value="ops">运维日志</el-checkbox>
                <el-checkbox value="stats">流量统计</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            <el-form-item label="导出格式">
              <el-select v-model="exportConfig.format" style="width: 200px">
                <el-option label="Excel (.xlsx)" value="excel" />
                <el-option label="PDF (.pdf)" value="pdf" />
                <el-option label="CSV (.csv)" value="csv" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" @click="handleExport">开始生成并下载</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { getPlatformStats, getSubjectStats, getUserStats, getOverallChartData, getStudentLearningStats } from '@/api/stats'
import type { UserStat, SubjectStat, StudentLearningStat } from '@/api/stats'

const route = useRoute()
const dateRange = ref([])
const activeStatTab = ref('overall')

watch(() => route.query.tab, (newTab) => {
  if (newTab) {
    activeStatTab.value = newTab as string
  }
}, { immediate: true })

const exportConfig = reactive({
  type: 'daily',
  modules: ['user', 'lecture'],
  format: 'excel'
})

const loading = ref(true)

interface StatItem {
  label: string
  value: string
}

const overallStats = ref<StatItem[]>([
  { label: '总用户数', value: '-' },
  { label: '总讲义数', value: '-' },
  { label: '累计访问', value: '-' },
  { label: '存储占用率', value: '-' }
])

const detailRecords = ref<UserStat[]>([])

const overallChartRef = ref<HTMLElement>()
const subjectPieRef = ref<HTMLElement>()
const subjectBarRef = ref<HTMLElement>()
const teacherRankRef = ref<HTMLElement>()
const studentBehaviorRef = ref<HTMLElement>()

const loadPlatformStats = async () => {
  try {
    const res = await getPlatformStats()
    const data = res.data
    overallStats.value = [
      { label: '总用户数', value: String(data.totalUsers || 0) },
      { label: '总讲义数', value: String(data.totalLectures || 0) },
      { label: '累计访问', value: String(data.totalViews || 0).replace(/\B(?=(\d{3})+(?!\d))/g, ',') },
      { label: '存储占用率', value: (data.storageUsage || 0) + '%' }
    ]
  } catch (e) {
    console.error('Failed to load platform stats:', e)
  }
}

const loadUserStats = async () => {
  try {
    const res = await getUserStats()
    detailRecords.value = (res.data || [])
  } catch (e) {
    console.error('Failed to load user stats:', e)
  }
}

const initOverallChart = async () => {
  if (!overallChartRef.value) return
  try {
    const res = await getOverallChartData()
    const data = res.data
    const chart = echarts.init(overallChartRef.value)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['访问量', '下载量', '上传量'] },
      xAxis: { type: 'category', data: data.dates },
      yAxis: [
        { type: 'value', name: '次数' },
        { type: 'value', name: '份数', position: 'right' }
      ],
      series: [
        { name: '访问量', type: 'line', smooth: true, data: data.visits },
        { name: '下载量', type: 'line', smooth: true, data: data.downloads },
        { name: '上传量', type: 'bar', yAxisIndex: 1, data: data.uploads, itemStyle: { color: '#67C23A' } }
      ]
    })
  } catch (e) {
    console.error('Failed to load chart data:', e)
  }
}

const initSubjectCharts = async () => {
  try {
    const res = await getSubjectStats()
    const subjects = res.data || []

    if (subjectPieRef.value) {
      const pie = echarts.init(subjectPieRef.value)
      pie.setOption({
        tooltip: { trigger: 'item' },
        series: [{
          type: 'pie',
          radius: '60%',
          data: subjects.map((s: SubjectStat) => ({ value: s.lectures, name: s.name }))
        }]
      })
    }
    if (subjectBarRef.value) {
      const bar = echarts.init(subjectBarRef.value)
      bar.setOption({
        xAxis: { type: 'value' },
        yAxis: { type: 'category', data: subjects.map((s: SubjectStat) => s.name) },
        series: [{ type: 'bar', data: subjects.map((s: SubjectStat) => s.views), itemStyle: { color: '#409EFF' } }]
      })
    }
  } catch (e) {
    console.error('Failed to load subject stats:', e)
  }
}

const initUserCharts = async () => {
  try {
    const learningRes = await getStudentLearningStats()
    const learningData = learningRes.data || []

    if (teacherRankRef.value) {
      const rank = echarts.init(teacherRankRef.value)
      rank.setOption({
        xAxis: { type: 'category', data: learningData.slice(0, 5).map((s: StudentLearningStat) => s.name) },
        yAxis: { type: 'value' },
        series: [{
          type: 'bar',
          data: learningData.slice(0, 5).map((s: StudentLearningStat) => s.enrolledCourses),
          label: { show: true, position: 'top' },
          itemStyle: { color: '#409EFF' }
        }]
      })
    }
    if (studentBehaviorRef.value) {
      const behavior = echarts.init(studentBehaviorRef.value)
      behavior.setOption({
        tooltip: { trigger: 'item' },
        series: [{
          type: 'pie',
          radius: ['40%', '70%'],
          data: [
            { value: learningData.reduce((acc: number, s: StudentLearningStat) => acc + (s.enrolledCourses || 0), 0), name: '课程参与' },
            { value: learningData.reduce((acc: number, s: StudentLearningStat) => acc + (s.averageScore || 0), 0) / (learningData.length || 1), name: '平均表现' }
          ]
        }]
      })
    }
  } catch (e) {
    console.error('Failed to load user stats:', e)
  }
}

watch(activeStatTab, (val) => {
  nextTick(() => {
    if (val === 'overall') initOverallChart()
    if (val === 'subject') initSubjectCharts()
    if (val === 'user') initUserCharts()
  })
})

const handleExport = () => ElMessage.success('报表生成中，请稍后在下载列表查看')
const refreshData = async () => {
  loading.value = true
  await loadPlatformStats()
  await loadUserStats()
  if (activeStatTab.value === 'overall') await initOverallChart()
  if (activeStatTab.value === 'subject') await initSubjectCharts()
  if (activeStatTab.value === 'user') await initUserCharts()
  loading.value = false
  ElMessage.success('数据已更新至最新状态')
}

onMounted(async () => {
  await loadPlatformStats()
  await loadUserStats()
  await initOverallChart()
})
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header-left { display: flex; align-items: center; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.stat-tabs { background: #fff; padding: 20px; border-radius: 12px; }

.stat-mini-card {
  text-align: center;
  border: 1px solid #f0f2f5;
  background: #fcfcfc;
}

.mini-val { font-size: 28px; font-weight: bold; color: #1890ff; margin-bottom: 4px; }
.mini-label { font-size: 13px; color: #909399; }

.chart-container { height: 350px; }

.export-card { max-width: 800px; margin: 20px auto; padding: 40px; border-radius: 16px; }
.export-header { text-align: center; }
.export-header h3 { font-size: 22px; margin-bottom: 8px; }
.export-header p { color: #909399; }

.ml-10 { margin-left: 10px; }
.ml-20 { margin-left: 20px; }
.mt-20 { margin-top: 20px; }
</style>
