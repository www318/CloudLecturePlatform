<template>
  <div class="forum-container">
    <el-row :gutter="20">
      <!-- 左侧内容区 -->
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="forum-header">
              <h2>📋 论坛交流</h2>
              <el-button type="primary" @click="goToCreate">发布新帖</el-button>
            </div>
          </template>

          <!-- 搜索框 -->
          <div class="search-box">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索帖子标题、内容、标签..."
              @keyup.enter="handleSearch"
              clearable
            >
              <template #append>
                <el-button :icon="Search" @click="handleSearch" />
              </template>
            </el-input>
          </div>

          <!-- 标签筛选 + 排序 -->
          <div class="filter-bar">
            <el-radio-group v-model="selectedCategory" @change="handleCategoryChange">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="general">综合</el-radio-button>
              <el-radio-button value="question">提问</el-radio-button>
              <el-radio-button value="share">分享</el-radio-button>
              <el-radio-button value="note">笔记</el-radio-button>
            </el-radio-group>
            
            <el-select v-model="sortBy" @change="handleSortChange" style="width: 120px; margin-left: 10px;">
              <el-option value="latest" label="最新发布" />
              <el-option value="hot" label="热门帖子" />
              <el-option value="most_reply" label="最多评论" />
            </el-select>
          </div>

          <!-- 帖子列表 -->
          <div class="post-list" v-loading="loading">
            <div v-if="posts.length === 0" class="empty-state">
              <el-empty :description="searchKeyword ? '未找到相关帖子' : '暂无帖子，快来发布第一篇吧！'" />
            </div>
            
            <div 
              v-for="post in posts" 
              :key="post.id" 
              class="post-item"
              @click="goToDetail(post.id!)"
            >
              <div class="post-avatar">
                <el-avatar :src="post.userAvatar || defaultAvatar" :size="50">
                  {{ post.username?.charAt(0)?.toUpperCase() }}
                </el-avatar>
              </div>
              <div class="post-content">
                <div class="post-title">
                  <el-tag v-if="post.isTop === 1" type="danger" size="small">置顶</el-tag>
                  <el-tag v-if="post.isEssence === 1" type="warning" size="small">精华</el-tag>
                  <span v-html="getHighlightedTitle(post)"></span>
                </div>
                <div class="post-meta">
                  <span class="author">{{ post.username }}</span>
                  <el-tag :type="getRoleTagType(post.userRole)" size="small">{{ getRoleName(post.userRole) }}</el-tag>
                  <span class="category">{{ getCategoryName(post.category) }}</span>
                </div>
                <div class="post-stats">
                  <span><el-icon><View /></el-icon> {{ post.viewCount }}</span>
                  <span><el-icon><ChatDotRound /></el-icon> {{ post.replyCount }}</span>
                  <span><el-icon><Star /></el-icon> {{ post.likeCount }}</span>
                  <span class="time">{{ formatTime(post.createdAt) }}</span>
                </div>
                <div class="post-tags" v-if="post.tags">
                  <el-tag 
                    v-for="tag in post.tags.split(',')" 
                    :key="tag" 
                    size="small" 
                    type="info"
                    class="tag-item"
                  >
                    {{ tag.trim() }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>

          <!-- 分页 -->
          <div class="pagination" v-if="posts.length > 0">
            <el-pagination
              v-model:current-page="currentPage"
              :page-size="pageSize"
              :total="total"
              layout="total, prev, pager, next"
              @current-change="handlePageChange"
            />
          </div>
        </el-card>
      </el-col>

      <!-- 右侧侧边栏 -->
      <el-col :span="8">
        <!-- 统计卡片 -->
        <el-card class="stats-card" shadow="hover">
          <template #header>
            <span>📊 论坛统计</span>
          </template>
          <div class="stats-grid">
            <div class="stat-item">
              <div class="stat-value">{{ stats.totalPosts }}</div>
              <div class="stat-label">帖子总数</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ stats.totalComments }}</div>
              <div class="stat-label">评论总数</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ stats.totalUsers }}</div>
              <div class="stat-label">活跃用户</div>
            </div>
          </div>
        </el-card>

        <!-- 热门帖子 -->
        <el-card class="hot-card" shadow="hover">
          <template #header>
            <span>🔥 热门帖子</span>
          </template>
          <div class="hot-list" v-loading="hotLoading">
            <div 
              v-for="(post, index) in hotPosts" 
              :key="post.id" 
              class="hot-item"
              @click="goToDetail(post.id!)"
            >
              <span class="hot-rank" :class="'rank-' + (index + 1)">{{ index + 1 }}</span>
              <div class="hot-content">
                <div class="hot-title">{{ post.title }}</div>
                <div class="hot-meta">
                  <span><el-icon><Star /></el-icon> {{ post.likeCount }}</span>
                  <span><el-icon><ChatDotRound /></el-icon> {{ post.replyCount }}</span>
                </div>
              </div>
            </div>
            <div v-if="hotPosts.length === 0" class="empty-hot">
             暂无热门帖子
            </div>
          </div>
        </el-card>

        <!-- 最新帖子 -->
        <el-card class="latest-card" shadow="hover">
          <template #header>
            <span>🕐 最新帖子</span>
          </template>
          <div class="latest-list" v-loading="latestLoading">
            <div 
              v-for="post in latestPosts" 
              :key="post.id" 
              class="latest-item"
              @click="goToDetail(post.id!)"
            >
              <div class="latest-title">{{ post.title }}</div>
              <div class="latest-meta">
                <span>{{ post.username }}</span>
                <span>{{ formatTime(post.createdAt) }}</span>
              </div>
            </div>
            <div v-if="latestPosts.length === 0" class="empty-latest">
              暂无最新帖子
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { View, ChatDotRound, Star, Search } from '@element-plus/icons-vue'
import { getPosts, getPostsByCategory, getHotPosts, getLatestPosts, searchPosts, searchPostsWithHighlight, getForumStats, type ForumPost, type ForumPostSearchResult, type ForumStats } from '@/api/forum'

const router = useRouter()
const loading = ref(false)
const hotLoading = ref(false)
const latestLoading = ref(false)

const posts = ref<(ForumPost | ForumPostSearchResult)[]>([])
const hotPosts = ref<ForumPost[]>([])
const latestPosts = ref<ForumPost[]>([])
const stats = reactive<ForumStats>({ totalPosts: 0, totalComments: 0, totalUsers: 0 })

const selectedCategory = ref('')
const sortBy = ref('latest')
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const allPostsCache = ref<ForumPost[]>([])
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

onMounted(async () => {
  await Promise.all([
    loadPosts(),
    loadHotPosts(),
    loadLatestPosts(),
    loadStats()
  ])
})

async function loadPosts() {
  loading.value = true
  try {
    let res
    if (searchKeyword.value) {
      res = await searchPostsWithHighlight(searchKeyword.value)
    } else if (selectedCategory.value) {
      res = await getPostsByCategory(selectedCategory.value)
    } else {
      res = await getPosts()
    }
    
    let allPosts = res || []
    if (sortBy.value === 'hot') {
      allPosts.sort((a, b) => (b.likeCount || 0) - (a.likeCount || 0))
    } else if (sortBy.value === 'most_reply') {
      allPosts.sort((a, b) => (b.replyCount || 0) - (a.replyCount || 0))
    }
    
    allPostsCache.value = allPosts
    total.value = allPosts.length
    
    // 分页处理
    const start = (currentPage.value - 1) * pageSize.value
    const end = start + pageSize.value
    posts.value = allPosts.slice(start, end)
  } catch (error) {
    console.error('加载帖子失败', error)
  } finally {
    loading.value = false
  }
}

async function loadHotPosts() {
  hotLoading.value = true
  try {
    const res = await getHotPosts(5)
    hotPosts.value = res || []
  } catch (error) {
    console.error('加载热门帖子失败', error)
  } finally {
    hotLoading.value = false
  }
}

async function loadLatestPosts() {
  latestLoading.value = true
  try {
    const res = await getLatestPosts(5)
    latestPosts.value = res || []
  } catch (error) {
    console.error('加载最新帖子失败', error)
  } finally {
    latestLoading.value = false
  }
}

async function loadStats() {
  try {
    const res = await getForumStats()
    if (res) {
      Object.assign(stats, res)
    }
  } catch (error) {
    console.error('加载统计失败', error)
  }
}

function handleSearch() {
  currentPage.value = 1
  loadPosts()
}

function handleCategoryChange() {
  currentPage.value = 1
  loadPosts()
}

function handleSortChange() {
  currentPage.value = 1
  loadPostsFromCache()
}

function handlePageChange(page: number) {
  currentPage.value = page
  loadPostsFromCache()
}

function loadPostsFromCache() {
  let allPosts = allPostsCache.value
  if (sortBy.value === 'hot') {
    allPosts = [...allPostsCache.value].sort((a, b) => (b.likeCount || 0) - (a.likeCount || 0))
  } else if (sortBy.value === 'most_reply') {
    allPosts = [...allPostsCache.value].sort((a, b) => (b.replyCount || 0) - (a.replyCount || 0))
  }
  
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  posts.value = allPosts.slice(start, end)
}

function goToDetail(id: number) {
  if (!id || isNaN(id)) {
    console.error('Invalid post ID:', id)
    return
  }
  router.push(`/forum/post/${id}`)
}

function goToCreate() {
  router.push('/forum/create')
}

function getCategoryName(category?: string) {
  const names: Record<string, string> = {
    general: '综合',
    question: '提问',
    share: '分享',
    note: '笔记'
  }
  return names[category || ''] || category || '综合'
}

function getRoleName(role?: string) {
  const names: Record<string, string> = {
    admin: '管理员',
    teacher: '教师',
    student: '学生'
  }
  return names[role || ''] || role || '学生'
}

function getRoleTagType(role?: string) {
  const types: Record<string, string> = {
    admin: 'danger',
    teacher: 'success',
    student: 'info'
  }
  return types[role || ''] || 'info'
}

function getHighlightedTitle(post: ForumPost | ForumPostSearchResult): string {
  // If has highlight, use highlighted title
  if ('highlight' in post && post.highlight?.title?.length) {
    return post.highlight.title[0]
  }
  // Otherwise use original title
  return post.title || ''
}

function formatTime(time?: string) {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  
  if (days === 0) {
    const hours = Math.floor(diff / (1000 * 60 * 60))
    if (hours === 0) {
      const minutes = Math.floor(diff / (1000 * 60))
      return minutes + '分钟前'
    }
    return hours + '小时前'
  } else if (days < 7) {
    return days + '天前'
  } else {
    return date.toLocaleDateString()
  }
}
</script>

<style scoped>
.forum-container {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.forum-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.forum-header h2 {
  margin: 0;
}

.search-box {
  margin-bottom: 15px;
}

.filter-bar {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
  flex-wrap: wrap;
  gap: 10px;
}

.post-list {
  min-height: 300px;
}

.post-item {
  display: flex;
  padding: 15px;
  border-bottom: 1px solid #eee;
  cursor: pointer;
  transition: background 0.3s;
}

.post-item:hover {
  background: #f5f7fa;
}

.post-item:last-child {
  border-bottom: none;
}

.post-avatar {
  margin-right: 15px;
  flex-shrink: 0;
}

.post-content {
  flex: 1;
  min-width: 0;
}

.post-title {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.post-title span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.post-meta {
  font-size: 13px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}

.post-stats {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 6px;
}

.post-stats span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.post-stats .time {
  margin-left: auto;
}

.post-tags {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.tag-item {
  cursor: pointer;
}

/* 搜索高亮样式 */
:deep(.post-title em) {
  color: #f56c6c;
  font-style: normal;
  font-weight: bold;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

.empty-state {
  padding: 40px 0;
}

/* 侧边栏样式 */
.stats-card, .hot-card, .latest-card {
  margin-bottom: 20px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  text-align: center;
}

.stat-item .stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
}

.stat-item .stat-label {
  font-size: 12px;
  color: #909399;
}

.hot-list, .latest-list {
  max-height: 300px;
  overflow-y: auto;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #eee;
  cursor: pointer;
}

.hot-item:hover {
  background: #f5f7fa;
}

.hot-rank {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  color: white;
  flex-shrink: 0;
}

.rank-1 { background: #ff6b6b; }
.rank-2 { background: #ffa500; }
.rank-3 { background: #ffd700; }
.rank-4, .rank-5 { background: #909399; }

.hot-content {
  flex: 1;
  min-width: 0;
}

.hot-title {
  font-size: 13px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hot-meta {
  font-size: 12px;
  color: #909399;
  display: flex;
  gap: 10px;
}

.hot-meta span {
  display: flex;
  align-items: center;
  gap: 3px;
}

.latest-item {
  padding: 10px 0;
  border-bottom: 1px solid #eee;
  cursor: pointer;
}

.latest-item:hover {
  background: #f5f7fa;
}

.latest-title {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 4px;
}

.latest-meta {
  font-size: 12px;
  color: #909399;
  display: flex;
  justify-content: space-between;
}

.empty-hot, .empty-latest {
  text-align: center;
  color: #909399;
  padding: 20px 0;
}
</style>
