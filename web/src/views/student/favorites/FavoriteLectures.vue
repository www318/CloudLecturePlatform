<template>
  <div class="favorite-lectures-youth">
    <div class="fav-hero-youth">
      <div class="hero-content">
        <div class="hero-tag">💖 我的私藏</div>
        <h1>宝藏库 Collection</h1>
        <p>共 {{ totalFavs }} 份心动讲义，存放在 {{ folders.length }} 个收藏夹中 💎</p>
      </div>
      <div class="hero-actions-glass">
        <el-button type="primary" :icon="Plus" round @click="addFolder" class="youth-btn-glow">新建文件夹</el-button>
      </div>
    </div>

    <div class="favorites-layout-youth mt-32">
      <!-- Left: Folder Sidebar -->
      <div class="sidebar-glass-youth">
        <div class="sidebar-title">我的目录 📁</div>
        <div class="folder-list-youth">
          <div
            v-for="folder in folders"
            :key="folder.id"
            class="folder-item-youth"
            :class="{ active: activeFolder === folder.id }"
            @click="activeFolder = folder.id"
          >
            <div class="folder-main-link">
              <span class="folder-emoji">{{ activeFolder === folder.id ? '📂' : '📁' }}</span>
              <span class="folder-name">{{ folder.name }}</span>
              <span class="item-count-pill">{{ folder.items?.length || 0 }}</span>
            </div>

            <el-dropdown trigger="click" class="folder-ops-youth">
              <el-icon @click.stop><MoreFilled /></el-icon>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item :icon="Edit">重命名</el-dropdown-item>
                  <el-dropdown-item :icon="Delete" class="text-danger">删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </div>

      <!-- Right: Content Area -->
      <div class="content-glass-youth">
        <div class="content-toolbar-youth">
          <div class="toolbar-left">
            <el-input
              v-model="searchKey"
              placeholder="在当前目录下搜一搜..."
              :prefix-icon="Search"
              class="youth-search-rounded"
              clearable
            />
          </div>
          <div class="toolbar-right">
            <div class="view-switcher-youth">
              <div
                class="switcher-item"
                :class="{ active: viewMode === 'grid' }"
                @click="viewMode = 'grid'"
              >
                <el-icon><Grid /></el-icon>
              </div>
              <div
                class="switcher-item"
                :class="{ active: viewMode === 'list' }"
                @click="viewMode = 'list'"
              >
                <el-icon><Memo /></el-icon>
              </div>
            </div>
          </div>
        </div>

        <transition name="fade-slide" mode="out-in">
          <div v-if="currentFolderItems.length > 0" class="items-display-youth mt-32" :key="activeFolder || 'default'">
            <template v-if="viewMode === 'grid'">
              <transition-group
                name="list-complete"
                tag="div"
                class="fav-grid-youth"
              >
                <div v-for="item in paginatedItems" :key="item.id" class="fav-card-youth">
                  <div class="card-visual" :style="{ background: getRandomGradient(item.id) }">
                    <div class="visual-icon">{{ item.hasVideo ? '🎬' : '📄' }}</div>
                    <div class="card-overlay-youth">
                      <div class="action-buttons">
                        <el-button v-if="item.hasVideo" round type="success" @click="router.push('/student/video/' + item.id)">
                          <el-icon><VideoPlay /></el-icon> 看视频
                        </el-button>
                        <el-button round type="primary" @click="router.push('/student/annotate/' + item.id)">
                          <el-icon><Document /></el-icon> 看讲义
                        </el-button>
                      </div>
                    </div>
                  </div>
                  <div class="card-info-youth">
                    <h4 class="item-title">{{ item.title }}</h4>
                    <div class="item-meta-youth">
                      <span class="teacher">👤 {{ item.teacher }}</span>
                      <span class="time">🕒 {{ formatDate(item.time) }}</span>
                    </div>
                    <div class="card-footer-youth">
                      <el-button link type="danger" size="small" @click="handleRemoveFav(item)">
                        <el-icon><Delete /></el-icon> 移除
                      </el-button>
                    </div>
                  </div>
                </div>
              </transition-group>
            </template>

            <div v-else class="fav-table-youth">
              <el-table :data="paginatedItems" style="width: 100%">
                <el-table-column label="讲义名称" min-width="240">
                  <template #default="{ row }">
                    <div class="name-cell-youth" @click="row.hasVideo ? router.push('/student/video/' + row.id) : router.push('/student/annotate/' + row.id)">
                      <div class="cell-icon">{{ row.hasVideo ? '🎬' : '📚' }}</div>
                      <span>{{ row.title }}</span>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="teacher" label="授课教师" width="150" />
                <el-table-column label="类型" width="80" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.hasVideo" type="success" size="small">视频</el-tag>
                    <el-tag v-else type="primary" size="small">文档</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="收藏时间" width="180">
                  <template #default="{ row }">
                    {{ formatDate(row.time) }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="180" align="right">
                  <template #default="{ row }">
                    <el-button v-if="row.hasVideo" link type="success" size="small" @click="router.push('/student/video/' + row.id)">
                      <el-icon><VideoPlay /></el-icon> 看视频
                    </el-button>
                    <el-button link type="primary" size="small" @click="router.push('/student/annotate/' + row.id)">
                      <el-icon><Document /></el-icon> 看讲义
                    </el-button>
                    <el-button link type="danger" @click="handleRemoveFav(row)">移除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>

            <div class="pagination-wrap-youth mt-40" v-if="currentFolderItems.length > pageSize">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="currentFolderItems.length"
                v-model:current-page="currentPage"
                :page-size="pageSize"
                class="youth-pagination"
              />
            </div>
          </div>

          <div v-else class="empty-state-youth mt-48" key="empty">
            <div class="empty-emoji">🏜️</div>
            <h3>当前目录是空的哦</h3>
            <p>快去发现并收藏你感兴趣的讲义吧</p>
            <el-button type="primary" round @click="router.push('/student/lectures')">去讲义库转转</el-button>
          </div>
        </transition>
      </div>
    </div>

    <!-- New Folder Dialog -->
    <el-dialog v-model="folderDialogVisible" title="新建收藏夹" width="420px" class="youth-dialog">
      <el-form label-position="top" class="youth-form">
        <el-form-item label="起个好听的名字" required>
          <el-input v-model="newFolderName" placeholder="如：期末冲刺宝典、算法进阶..." class="youth-input" />
        </el-form-item>
        <el-form-item label="文件夹描述">
          <el-input v-model="newFolderDesc" type="textarea" :rows="3" placeholder="写点什么介绍这个文件夹..." class="youth-textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="folderDialogVisible = false" round>取消</el-button>
          <el-button type="primary" @click="submitFolder" round class="submit-glow">创建文件夹</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Plus, MoreFilled, Grid, Memo, Delete, Search, Edit, VideoPlay, Document
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as FavoriteAPI from '@/api/favorite'

interface FavItem {
  id: string;
  title: string;
  teacher: string;
  time: string;
  type?: string;
  hasVideo?: boolean;
}

interface FolderData {
  id: string;
  name: string;
  items: FavItem[];
}

const router = useRouter()
const activeFolder = ref<string | null>(null)
const searchKey = ref('')
const viewMode = ref('grid')
const folderDialogVisible = ref(false)
const newFolderName = ref('')
const newFolderDesc = ref('')
const folders = ref<FolderData[]>([])
const isLoading = ref(false)
const currentPage = ref(1)
const pageSize = ref(12)

const gradients = [
  'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
  'linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%)',
  'linear-gradient(135deg, #84fab0 0%, #8fd3f4 100%)',
  'linear-gradient(135deg, #f6d365 0%, #fda085 100%)',
  'linear-gradient(135deg, #a6c0fe 0%, #f68084 100%)'
]

function getRandomGradient(id: string) {
  const numId = parseInt(id) || 0
  return gradients[numId % gradients.length]
}

onMounted(() => {
  fetchFolders()
})

watch(searchKey, () => {
  currentPage.value = 1
  fetchFolders()
})

watch(activeFolder, () => {
  currentPage.value = 1
})

async function fetchFolders() {
  try {
    isLoading.value = true
    const res = await FavoriteAPI.getFavorites({ q: searchKey.value || undefined })
    const resData = (res as any)?.data || (res as any) || []
    folders.value = resData

    if (folders.value.length > 0 && !activeFolder.value) {
      activeFolder.value = folders.value[0].id
    }
  } catch (error) {
    console.error('获取收藏夹失败:', error)
  } finally {
    isLoading.value = false
  }
}

const totalFavs = computed(() => folders.value.reduce((acc, f) => acc + (f.items?.length || 0), 0))

const currentFolderItems = computed(() => {
  const folder = folders.value.find(f => f.id === activeFolder.value)
  if (!folder || !folder.items) return []
  if (!searchKey.value) return folder.items
  const q = searchKey.value.toLowerCase()
  return folder.items.filter((i: FavItem) => i.title?.toLowerCase().includes(q))
})

const paginatedItems = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return currentFolderItems.value.slice(start, start + pageSize.value)
})

const addFolder = () => {
  newFolderName.value = ''
  newFolderDesc.value = ''
  folderDialogVisible.value = true
}

const submitFolder = async () => {
  if (!newFolderName.value) return ElMessage.warning('请输入文件夹名称')
  try {
    await FavoriteAPI.createFavorite({
      name: newFolderName.value,
      description: newFolderDesc.value
    })
    ElMessage.success('文件夹创建成功 ✨')
    folderDialogVisible.value = false
    fetchFolders()
  } catch (err) {
    console.error('Failed to create folder:', err)
  }
}

const handleRemoveFav = (item: FavItem) => {
  ElMessageBox.confirm('确定要将这份讲义移出收藏吗？', '提示', {
    confirmButtonText: '确定移出',
    cancelButtonText: '留着',
    type: 'warning',
    roundButton: true
  }).then(async () => {
    try {
      await FavoriteAPI.uncollectLecture(parseInt(item.id))
      ElMessage.success('已移出收藏')
      fetchFolders()
    } catch {
      // 💡 Mock logic for demo
      folders.value = folders.value.map(folder => ({
        ...folder,
        items: folder.items.filter(i => i.id !== item.id)
      }))
      ElMessage.success('[Mock] 已从收藏书架移除 ✨')
    }
  }).catch(() => {})
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleDateString()
}
</script>

<style scoped>
.favorite-lectures-youth { padding-bottom: 60px; }

/* Hero Section */
.fav-hero-youth {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 40px;
  padding: 48px 64px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(118, 75, 162, 0.2);
}

.hero-tag {
  background: rgba(255, 255, 255, 0.2); padding: 6px 16px; border-radius: 100px;
  display: inline-block; font-size: 14px; font-weight: bold; margin-bottom: 16px;
  backdrop-filter: blur(10px);
}

.hero-content h1 { font-size: 36px; font-weight: 900; margin: 0; }
.hero-content p { font-size: 16px; opacity: 0.9; margin-top: 8px; }

.youth-btn-glow { box-shadow: 0 10px 20px rgba(0,0,0,0.1); font-weight: 800; border: none; }

/* Layout */
.favorites-layout-youth { display: grid; grid-template-columns: 280px 1fr; gap: 32px; min-height: 600px; }

/* Sidebar */
.sidebar-glass-youth {
  background: #fff; border-radius: 32px; padding: 24px 16px;
  box-shadow: 0 10px 30px rgba(0,0,0,0.03); height: fit-content;
}

.sidebar-title { font-weight: 800; color: #718096; font-size: 13px; margin-bottom: 20px; padding-left: 12px; text-transform: uppercase; letter-spacing: 1px; }

.folder-list-youth { display: flex; flex-direction: column; gap: 8px; }

.folder-item-youth {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 16px; border-radius: 18px; cursor: pointer;
  transition: all 0.3s; color: #4a5568;
}

.folder-item-youth:hover { background: #f7fafc; color: #667eea; }
.folder-item-youth.active { background: #ebf8ff; color: #3182ce; }

.folder-main-link { display: flex; align-items: center; gap: 12px; flex: 1; overflow: hidden; }
.folder-emoji { font-size: 18px; }
.folder-name { font-weight: 700; font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.item-count-pill {
  background: rgba(0,0,0,0.05); padding: 2px 8px; border-radius: 100px;
  font-size: 11px; font-weight: 800; color: #a0aec0;
}
.folder-item-youth.active .item-count-pill { background: #3182ce; color: #fff; }

.folder-ops-youth { opacity: 0; transition: opacity 0.3s; }
.folder-item-youth:hover .folder-ops-youth { opacity: 1; }

/* Main Content */
.content-glass-youth {
  background: #fff; border-radius: 32px; padding: 32px;
  box-shadow: 0 10px 30px rgba(0,0,0,0.03);
}

.content-toolbar-youth { display: flex; justify-content: space-between; align-items: center; }

.youth-search-rounded :deep(.el-input__wrapper) { border-radius: 100px; padding: 0 20px; width: 280px; }

.view-switcher-youth {
  background: #f1f5f9; padding: 4px; border-radius: 12px; display: flex; gap: 4px;
}
.switcher-item {
  width: 36px; height: 36px; border-radius: 8px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; color: #94a3b8; transition: all 0.3s;
}
.switcher-item.active { background: #fff; color: #3182ce; box-shadow: 0 4px 10px rgba(0,0,0,0.05); }

/* Grid View */
.fav-grid-youth {
  display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 24px;
}

.fav-card-youth {
  background: #fff; border-radius: 24px; overflow: hidden;
  border: 1px solid #f1f5f9; transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}
.fav-card-youth:hover { transform: translateY(-8px); box-shadow: 0 20px 40px rgba(0,0,0,0.06); border-color: #e2e8f0; }

.card-visual { height: 120px; display: flex; align-items: center; justify-content: center; position: relative; }
.visual-icon { font-size: 48px; filter: drop-shadow(0 10px 10px rgba(0,0,0,0.1)); }

.card-overlay-youth {
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.2); backdrop-filter: blur(4px);
  display: flex; align-items: center; justify-content: center;
  opacity: 0; transition: all 0.3s;
}
.fav-card-youth:hover .card-overlay-youth { opacity: 1; }

.action-buttons {
  display: flex;
  gap: 12px;
}
.action-buttons .el-button {
  font-weight: 700;
}

.card-info-youth { padding: 16px; }
.item-title { font-size: 15px; font-weight: 800; color: #2d3748; margin: 0 0 12px; height: 40px; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.item-meta-youth { display: flex; flex-direction: column; gap: 4px; font-size: 12px; color: #94a3b8; font-weight: 600; }

.card-footer-youth { margin-top: 16px; padding-top: 12px; border-top: 1px solid #f1f5f9; }

/* Table View */
.name-cell-youth { display: flex; align-items: center; gap: 12px; font-weight: 700; color: #2d3748; cursor: pointer; }
.name-cell-youth:hover { color: #3182ce; }
.cell-icon { font-size: 20px; }

/* Empty State */
.empty-state-youth { text-align: center; padding: 80px 0; }
.empty-emoji { font-size: 64px; margin-bottom: 24px; }
.empty-state-youth h3 { font-size: 24px; font-weight: 900; color: #2d3748; }
.empty-state-youth p { color: #a0aec0; margin-bottom: 24px; font-weight: 600; }

/* Dialog */
.youth-dialog :deep(.el-dialog) { border-radius: 28px; overflow: hidden; }
.submit-glow { box-shadow: 0 10px 20px rgba(64, 158, 255, 0.2); font-weight: 800; }

.mt-48 { margin-top: 48px; }
.mt-40 { margin-top: 40px; }
.text-danger { color: #f56565; }

/* Pagination */
.pagination-wrap-youth {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px 0;
  width: 100%;
}

.youth-pagination :deep(.el-pager li) {
  border-radius: 12px;
  font-weight: 800;
  height: 40px;
  min-width: 40px;
  line-height: 40px;
  margin: 0 4px;
  background-color: #f1f5f9 !important;
  color: #64748b;
  transition: all 0.3s;
}

.youth-pagination :deep(.el-pager li.is-active) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%) !important;
  color: #fff !important;
  box-shadow: 0 8px 16px rgba(118, 75, 162, 0.2);
}

.youth-pagination :deep(.btn-prev),
.youth-pagination :deep(.btn-next) {
  border-radius: 12px;
  height: 40px;
  width: 40px;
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
  transform: translateY(30px);
}
.list-complete-move {
  transition: transform 0.6s ease;
}
</style>
