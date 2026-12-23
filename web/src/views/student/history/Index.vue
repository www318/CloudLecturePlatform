<template>
  <div class="history-container">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">学习足迹</h2>
        <p class="page-subtitle">记录你的每一次进步，温故而知新</p>
      </div>
      <div class="header-right">
        <el-input 
          v-model="searchKey" 
          placeholder="搜索历史记录..." 
          prefix-icon="Search" 
          style="width: 200px" 
          class="mr-16"
          clearable
        />
        <el-button type="danger" plain :icon="Delete" @click="clearHistory">清空全部</el-button>
      </div>
    </div>

    <div class="history-content mt-24">
      <div v-if="Object.keys(groupedHistory).length > 0" class="timeline-wrapper">
        <el-timeline>
          <el-timeline-item 
            v-for="(group, date) in groupedHistory" 
            :key="date" 
            :timestamp="String(date)" 
            placement="top"
            type="primary"
          >
            <div class="history-group-cards">
              <div v-for="item in group" :key="item.id" class="history-card-item">
                <div class="item-time">{{ item.timeOnly }}</div>
                <div class="item-main" @click="router.push('/student/annotate/' + item.id)">
                  <div class="item-icon" :style="{ background: item.color + '15', color: item.color }">
                    <el-icon :size="20"><Document /></el-icon>
                  </div>
                  <div class="item-info">
                    <h4 class="item-title">{{ item.title }}</h4>
                    <div class="item-meta">
                      <span>{{ item.teacher }}</span>
                      <el-divider direction="vertical" />
                      <span>专注学习 {{ item.duration }}</span>
                    </div>
                  </div>
                  <div class="item-actions">
                    <el-button link type="primary" :icon="View">继续阅读</el-button>
                    <el-button link type="info" :icon="CircleClose" @click.stop="deleteItem(item.id)" />
                  </div>
                </div>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- Empty State -->
      <div v-else class="empty-state">
        <el-empty description="尚无学习足迹，快去开始你的第一课吧" :image-size="200">
          <el-button type="primary" round @click="router.push('/student/lectures')">立即出发</el-button>
        </el-empty>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Delete, Search, Document, View, CircleClose } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import * as HistoryAPI from '@/api/history'

const router = useRouter()
const searchKey = ref('')
const historyList = ref<any[]>([])
const isLoading = ref(false)

onMounted(() => {
  fetchHistory()
})

watch(searchKey, () => {
  fetchHistory()
})

async function fetchHistory() {
  try {
    isLoading.value = true
    const res = await HistoryAPI.getHistory({ q: searchKey.value || undefined })
    historyList.value = (res as any[]) || []
  } catch (error) {
    console.error('获取学习历史失败:', error)
  } finally {
    isLoading.value = false
  }
}

const filteredHistory = computed(() => {
  if (!searchKey.value) return historyList.value
  const q = searchKey.value.toLowerCase()
  return historyList.value.filter(h => h.title?.toLowerCase().includes(q))
})

const groupedHistory = computed(() => {
  const groups: Record<string, any[]> = {}
  filteredHistory.value.forEach(item => {
    const [date, time] = item.time.split(' ')
    if (!groups[date]) groups[date] = []
    groups[date].push({ ...item, timeOnly: time })
  })
  return groups
})

const clearHistory = async () => {
  try {
    await ElMessageBox.confirm('确定要清空所有学习足迹吗？', '提示', { type: 'warning' })
    await HistoryAPI.clearHistory()
    historyList.value = []
    ElMessage.success('已清空')
  } catch (err) {}
}

const deleteItem = (id: string) => {
  historyList.value = historyList.value.filter(h => h.id !== id)
  ElMessage.success('已移除该记录')
}
</script>

<style scoped>
.history-container { padding-bottom: 40px; }

.page-header { display: flex; justify-content: space-between; align-items: flex-end; }
.page-title { margin: 0 0 4px 0; font-size: 28px; font-weight: bold; color: #262626; }
.page-subtitle { font-size: 14px; color: #8c8c8c; }

.history-content { max-width: 900px; margin-left: auto; margin-right: auto; }

.history-group-cards { display: flex; flex-direction: column; gap: 12px; margin-top: 16px; }

.history-card-item { display: flex; align-items: center; gap: 20px; }
.item-time { font-size: 13px; color: #bfbfbf; width: 60px; font-family: monospace; }

.item-main {
  flex: 1; background: #fff; border-radius: 12px; padding: 16px 20px;
  display: flex; align-items: center; gap: 16px; transition: all 0.3s;
  border: 1px solid #f0f0f0; cursor: pointer;
}
.item-main:hover { transform: translateX(8px); border-color: #409eff; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }

.item-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
.item-info { flex: 1; }
.item-title { margin: 0 0 4px 0; font-size: 15px; color: #262626; font-weight: 600; }
.item-meta { font-size: 12px; color: #8c8c8c; display: flex; align-items: center; }

.item-actions { display: flex; align-items: center; gap: 16px; opacity: 0; transition: opacity 0.3s; }
.item-main:hover .item-actions { opacity: 1; }

.empty-state { padding-top: 60px; }

.mt-24 { margin-top: 24px; }
.mr-16 { margin-right: 16px; }
</style>