<template>
  <div class="learning-history-youth">
    <div class="history-hero-youth">
      <div class="hero-content">
        <div class="hero-tag">⏳ 学习足迹</div>
        <h1>成长轨迹 Memory</h1>
        <p>记录你在这里留下的每一个进步瞬间 ✨</p>
      </div>
      <div class="hero-visual">
        <div class="pulse-circle"></div>
        <div class="pulse-circle second"></div>
        <el-icon :size="80"><Timer /></el-icon>
      </div>
      <div class="hero-actions-glass" v-if="historyList.length > 0">
        <el-button
          type="danger"
          plain
          round
          :icon="Delete"
          @click="handleClearAll"
          class="clear-all-btn"
        >
          清空全部记录
        </el-button>
      </div>
    </div>

    <div class="history-content mt-32">
      <transition name="fade-slide" mode="out-in">
        <div v-if="isLoading" class="loading-wrap-youth" key="loading">
          <el-skeleton :rows="5" animated />
        </div>
        <div v-else-if="historyList.length === 0" class="empty-state-youth" key="empty">
          <div class="empty-emoji">🌱</div>
          <h3>开启你的第一个挑战吧</h3>
          <p>这里还没有你的活动记录 ~</p>
          <el-button type="primary" round @click="router.push('/student/lectures')">前往讲义库</el-button>
        </div>
        <div v-else class="timeline-container-youth" key="list">
          <transition-group name="list-complete">
            <div v-for="(group, date) in groupedHistory" :key="date" class="history-group">
              <div class="date-header-youth">
                <span class="calendar-icon">📅</span>
                <span class="date-text">{{ date }}</span>
              </div>
              <div class="history-items">
                <transition-group name="list-complete">
                  <div v-for="item in group" :key="item.id" class="history-card-youth">
                    <div class="card-left">
                      <div class="time-stamp">{{ item.timeOnly }}</div>
                      <div class="activity-icon" :style="{ background: item.color + '15', color: item.color }">
                        <el-icon><Document /></el-icon>
                      </div>
                    </div>
                    <div class="card-main">
                      <div class="item-title-row">
                        <h4 class="item-title">{{ item.title }}</h4>
                        <el-tag size="small" round effect="plain" class="youth-tag-inner">
                          正在进修
                        </el-tag>
                      </div>
                      <p class="item-detail">由 {{ item.teacher }} 导师发布，你已学习了 {{ item.duration }}</p>
                    </div>
                    <div class="card-actions">
                      <el-button
                        circle
                        @click="router.push('/student/annotate/' + (item.lectureId || item.id))"
                        title="继续钻研"
                      >
                        <el-icon><ArrowRight /></el-icon>
                      </el-button>
                      <el-button
                        circle
                        type="danger"
                        plain
                        @click="handleDeleteItem(item)"
                        title="删除记录"
                        class="delete-item-btn"
                      >
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                  </div>
                </transition-group>
              </div>
            </div>
          </transition-group>
        </div>
      </transition>

      <div class="pagination-wrap-youth mt-40" v-if="total > pageSize">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          v-model:current-page="currentPage"
          :page-size="pageSize"
          @current-change="fetchHistory"
          class="youth-pagination"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Timer, ArrowRight, Document, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as HistoryAPI from '@/api/history'

interface HistoryItem {
  id: string;
  lectureId?: string;
  title: string;
  time: string;
  teacher: string;
  duration: string;
  color: string;
  timeOnly?: string;
}

const router = useRouter()
const searchKey = ref('')
const historyList = ref<HistoryItem[]>([])
const isLoading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(12)

interface ApiResponse {
  data?: HistoryItem[];
  list?: HistoryItem[];
  total?: number;
}

async function fetchHistory() {
  try {
    isLoading.value = true
    const res = await HistoryAPI.getHistory({
      q: searchKey.value || undefined,
      page: currentPage.value,
      limit: pageSize.value
    }) as unknown as ApiResponse
    const data = res.data || res.list || (res as unknown as HistoryItem[]) || []
    historyList.value = Array.isArray(data) ? data : []
    total.value = res.total || historyList.value.length
  } catch (error) {
    console.error('获取学习历史失败:', error)
  } finally {
    isLoading.value = false
  }
}

const groupedHistory = computed(() => {
  const groups: Record<string, HistoryItem[]> = {}
  historyList.value.forEach(item => {
    const timeParts = item.time.split(' ')
    const date = timeParts[0]
    const time = timeParts[1]
    if (!groups[date]) groups[date] = []
    groups[date].push({ ...item, timeOnly: time })
  })
  return groups
})

onMounted(() => {
  fetchHistory()
})

watch(searchKey, () => {
  currentPage.value = 1
  fetchHistory()
})

async function handleDeleteItem(item: HistoryItem) {
  try {
    await ElMessageBox.confirm('确定要删除这条学习记录吗？', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
    await HistoryAPI.deleteHistoryItem(item.id)
    ElMessage.success('记录已移除')
    fetchHistory()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

async function handleClearAll() {
  try {
    await ElMessageBox.confirm('确定要清空所有学习足迹吗？此操作不可撤销。', '警告', {
      type: 'warning',
      confirmButtonText: '狠心清空',
      cancelButtonText: '再留一会儿'
    })
    await HistoryAPI.clearHistory()
    ElMessage.success('已清空全部足迹，开启新征程吧！')
    fetchHistory()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('清空失败')
    }
  }
}
</script>

<style scoped>
.learning-history-youth { padding-bottom: 60px; }

/* Hero Section */
.history-hero-youth {
  background: linear-gradient(135deg, #FF9A8B 0%, #FF6A88 55%, #FF99AC 100%);
  border-radius: 40px;
  padding: 60px 80px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
  overflow: hidden;
  box-shadow: 0 20px 40px rgba(255, 106, 136, 0.2);
}

.hero-actions-glass {
  position: absolute;
  bottom: 30px;
  right: 40px;
  z-index: 2;
}

.clear-all-btn {
  background: rgba(255, 255, 255, 0.2) !important;
  border: 1px solid rgba(255, 255, 255, 0.4) !important;
  color: #fff !important;
  backdrop-filter: blur(10px);
  transition: all 0.3s;
}

.clear-all-btn:hover {
  background: rgba(255, 255, 255, 0.4) !important;
  transform: translateY(-2px);
}

.hero-tag {
  background: rgba(255, 255, 255, 0.2); padding: 6px 16px; border-radius: 100px;
  display: inline-block; font-size: 14px; font-weight: bold; margin-bottom: 16px;
  backdrop-filter: blur(10px);
}

.hero-content h1 { font-size: 42px; font-weight: 900; margin: 0; }
.hero-content p { font-size: 18px; opacity: 0.9; margin-top: 8px; }

.hero-visual { position: relative; width: 120px; height: 120px; display: flex; align-items: center; justify-content: center; }
.pulse-circle {
  position: absolute; width: 100%; height: 100%; border: 2px solid rgba(255,255,255,0.4);
  border-radius: 50%; animation: pulse 2s infinite;
}
.pulse-circle.second { animation-delay: 1s; }

@keyframes pulse {
  0% { transform: scale(1); opacity: 0.6; }
  100% { transform: scale(1.8); opacity: 0; }
}

/* Timeline */
.timeline-container-youth { position: relative; padding-left: 20px; max-width: 900px; margin: 0 auto; }
.history-group { margin-bottom: 48px; }

.date-header-youth {
  display: flex; align-items: center; gap: 12px; margin-bottom: 24px;
}
.calendar-icon { font-size: 24px; }
.date-text { font-size: 20px; font-weight: 900; color: #2d3748; }

.history-items { display: flex; flex-direction: column; gap: 16px; }

.history-card-youth {
  background: #fff; border-radius: 24px; padding: 20px 24px;
  display: flex; align-items: center; gap: 24px;
  transition: all 0.3s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  border: 1px solid #f0f0f0;
}

.history-card-youth:hover {
  transform: translateX(12px) scale(1.02);
  box-shadow: 0 15px 30px rgba(0,0,0,0.05);
  border-color: #FF99AC;
}

.card-left { display: flex; flex-direction: column; align-items: center; min-width: 60px; }
.time-stamp { font-size: 14px; font-weight: 800; color: #718096; margin-bottom: 8px; }
.activity-icon {
  width: 44px; height: 44px; border-radius: 14px;
  display: flex; align-items: center; justify-content: center; font-size: 20px;
}

.card-main { flex: 1; }
.item-title-row { display: flex; align-items: center; gap: 12px; margin-bottom: 4px; }
.item-title { font-size: 17px; font-weight: 800; color: #2d3748; margin: 0; }
.item-detail { font-size: 14px; color: #718096; margin: 4px 0 8px; }
.item-meta { font-size: 12px; color: #a0aec0; }
.item-meta b { color: #4a5568; }

.card-actions {
  display: flex;
  gap: 12px;
}

.card-actions .el-button { border: none; background: #f7fafc; color: #718096; transition: all 0.3s; }
.history-card-youth:hover .card-actions .el-button { background: #f1f5f9; color: #64748b; }
.card-actions .el-button:hover { transform: scale(1.1); }
.card-actions .delete-item-btn:hover { background: #fff1f2 !important; color: #f43f5e !important; }

.empty-state-youth { text-align: center; padding: 100px 0; }
.empty-emoji { font-size: 64px; margin-bottom: 24px; }
.empty-state-youth h3 { font-size: 24px; font-weight: 900; color: #2d3748; margin-bottom: 8px; }
.empty-state-youth p { color: #a0aec0; font-weight: 600; margin-bottom: 24px; }

.mt-40 { margin-top: 40px; }

/* Pagination */
.pagination-wrap-youth {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px 0 20px;
  width: 100%;
}

.youth-pagination :deep(.el-pager li) {
  border-radius: 12px;
  font-weight: 800;
  height: 44px;
  min-width: 44px;
  line-height: 44px;
  margin: 0 4px;
  background-color: #f1f5f9 !important;
  color: #64748b;
  transition: all 0.3s;
}

.youth-pagination :deep(.el-pager li.is-active) {
  background: linear-gradient(135deg, #FF9A8B 0%, #FF6A88 100%) !important;
  color: #fff !important;
  box-shadow: 0 8px 16px rgba(255, 106, 136, 0.2);
}

.youth-pagination :deep(.btn-prev),
.youth-pagination :deep(.btn-next) {
  border-radius: 12px;
  height: 44px;
  width: 44px;
  background-color: #f1f5f9 !important;
}

/* Transitions */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.4s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(20px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-20px);
}

.list-complete-enter-active,
.list-complete-leave-active {
  transition: all 0.6s ease;
}
.list-complete-enter-from,
.list-complete-leave-to {
  opacity: 0;
  transform: translateX(30px);
}
.list-complete-move {
  transition: transform 0.6s ease;
}
</style>
