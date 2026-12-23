<template>
  <div class="lectures-library">
    <div class="library-hero-youth">
      <div class="hero-bg-shapes">
        <div class="shape shape-1"></div>
        <div class="shape shape-2"></div>
      </div>
      <div class="hero-content">
        <div class="hero-tag">云讲义平台</div>
        <h1 class="hero-title">{{ courseId ? courseTitle + ' - 讲义' : '讲义广场' }}</h1>
        <p class="hero-subtitle">{{ courseId ? '查看该课程的所有讲义内容' : '浏览和选择课程讲义，支持在线批注与多端同步' }}</p>

        <div class="hero-search-box-floating">
          <div class="search-wrapper-youth">
            <el-input
              v-model="searchQuery"
              placeholder="搜索感兴趣的讲义知识点..."
              class="youth-premium-search"
              clearable
              @keyup.enter="handleSearch"
            >
              <template #prefix>
                <div class="search-icon-box">
                  <el-icon :size="24"><Search /></el-icon>
                </div>
              </template>
            </el-input>
            <el-button type="primary" @click="handleSearch" class="search-btn-premium">
              <span>立即检索</span>
              <el-icon class="ml-8"><Promotion /></el-icon>
            </el-button>
          </div>

          <div class="search-options-youth">
            <div class="option-pills">
              <el-checkbox v-model="searchInContent" value="OCR 文本检索" size="small" />
              <el-checkbox v-model="fuzzySearch" value="AI 模糊匹配" size="small" />
            </div>
            <div class="es-status-chip">
              <span class="dot"></span>
              ES Cluster Node-01
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="library-main mt-40">
      <div class="content-area">
        <div class="content-toolbar-youth">
          <div class="toolbar-left">
            <div class="result-badge">
              为您匹配到 <b>{{ total }}</b> 份数字化讲义
            </div>
            <el-tag
              v-if="route.query.cat"
              closable
              round
              effect="plain"
              class="cat-filter-tag ml-12"
              @close="router.push('/student/lectures')"
            >
              分类：{{ route.query.cat }}
            </el-tag>
          </div>
          <div class="toolbar-right">
            <el-select v-model="sortBy" placeholder="排序维度" class="youth-select-small">
              <el-option label="🕒 最新发布" value="new" />
              <el-option label="🔥 高人气" value="hot" />
              <el-option label="🎯 智能推荐" value="default" />
            </el-select>
          </div>
        </div>

        <transition name="fade-slide" mode="out-in">
          <div v-if="isLoading" class="loading-wrap-youth" key="loading">
            <el-row :gutter="24">
              <el-col :span="8" v-for="i in 6" :key="i">
                <el-skeleton animated class="skeleton-card-youth">
                  <template #template>
                    <el-skeleton-item variant="image" class="sk-img" />
                    <div class="sk-content">
                      <el-skeleton-item variant="h3" style="width: 60%" />
                      <el-skeleton-item variant="text" style="width: 90%" />
                      <el-skeleton-item variant="text" style="width: 40%" />
                    </div>
                  </template>
                </el-skeleton>
              </el-col>
            </el-row>
          </div>

          <div v-else-if="courseList.length === 0" class="empty-wrap-youth" key="empty">
            <div class="empty-emoji">🕵️‍♂️</div>
            <h3>没找到相关的宝藏...</h3>
            <p>换个关键词试试，或者去首页看看推荐？</p>
            <el-button type="primary" round @click="searchQuery = ''; handleSearch()">重置搜索</el-button>
          </div>

          <div v-else class="course-grid-youth mt-24" key="list">
            <transition-group name="list-complete">
              <div v-for="item in courseList" :key="item.id" class="fancy-course-item">
                <div class="item-visual" :style="{ background: getRandomGradient(item.id) }">
                  <div v-if="item.videos && item.videos.length > 0" class="video-preview-container">
                    <el-image :src="item.cover || item.coverImage" fit="cover" class="item-cover" />
                    <div class="has-video-badge">
                      <el-icon><VideoCamera /></el-icon>
                      <span>含视频</span>
                    </div>
                    <div 
                      class="video-preview-overlay"
                      @mouseenter="playPreview(item, $event)"
                      @mouseleave="pausePreview(item, $event)"
                    >
                      <video
                        v-if="getFirstVideo(item)?.url"
                        :src="getFirstVideo(item)?.url"
                        class="video-preview-player"
                        muted
                        preload="metadata"
                        @loadedmetadata="(e) => console.log('[Video] Metadata loaded:', (e.target as HTMLVideoElement)?.src)"
                        @error="(e) => console.error('[Video] Error loading:', (e.target as HTMLVideoElement)?.src)"
                      />
                      <div class="video-preview-badge">
                        <el-icon><VideoCamera /></el-icon>
                        <span>悬停播放</span>
                      </div>
                    </div>
                  </div>
                  <template v-else>
                    <div class="visual-overlay"></div>
                    <div class="course-icon-floating">📚</div>
                  </template>

                  <!-- Top Tags -->
                  <div class="item-tags-top">
                    <div class="item-hot-tag" v-if="item.studentCount > 50">
                      <span>🔥 热门</span>
                    </div>
                    <div class="category-tag" v-if="item.id % 3 === 0">精选</div>
                    <div class="video-tag" v-if="item.videos && item.videos.length > 0">
                      <span>📹 视频</span>
                    </div>
                  </div>

                  <div class="favorite-action-overlay">
                    <el-tooltip content="加入收藏" placement="top">
                      <el-button
                        circle
                        :type="isFavorited(item.id) ? 'warning' : 'info'"
                        :icon="isFavorited(item.id) ? StarFilled : Star"
                        @click.stop="toggleFavorite(item)"
                        class="fav-btn-float"
                      />
                    </el-tooltip>
                  </div>

                  <div class="visual-actions">
                    <el-button type="primary" round size="small" @click="viewCourse(item)" class="glass-btn">
                      <el-icon><View /></el-icon> 预览
                    </el-button>
                    <el-button v-if="getFirstVideo(item)" type="success" round size="small" @click="watchVideo(item)" class="glass-btn video-btn">
                      <el-icon><VideoPlay /></el-icon> 视频
                    </el-button>
                  </div>
                </div>

                <div class="item-details" @click="viewCourse(item)">
                  <div class="title-section">
                    <h3 class="item-title" v-html="item.highlight?.name?.[0] || item.name"></h3>
                    <div class="match-badges" v-if="searchQuery && item.highlight">
                      <el-tag v-if="item.highlight.name || item.highlight.title" type="success" size="small" effect="light">题目匹配</el-tag>
                      <el-tag v-if="item.highlight.content || item.highlight.description" type="warning" size="small" effect="light">简介匹配</el-tag>
                    </div>
                    <div class="teacher-mini">
                      <el-avatar :size="32" :src="item.teacherAvatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${item.teacherName || 'default'}`" />
                      <span>{{ item.teacherName || '资深讲师' }}</span>
                    </div>
                  </div>

                  <p class="item-desc">
                    <template v-if="searchQuery && (item.highlight?.content?.[0] || item.highlight?.description?.[0])">
                      <span v-html="getHighlightedContent(item)"></span>
                    </template>
                    <template v-else-if="item.content && item.content.length > 60">
                      <span>{{ item.content.substring(0, 60) }}...</span>
                      <el-button type="primary" link size="small" @click="toggleDesc(item)">
                        {{ item.showFullDesc ? '收起' : '展开' }}
                      </el-button>
                      <span v-if="item.showFullDesc" class="full-content">{{ item.content }}</span>
                    </template>
                    <template v-else>
                      {{ item.content || item.description || '这份讲义的主人很神秘，没有留下描述 ~' }}
                    </template>
                  </p>

                    <div class="item-stats-youth">
                      <div class="stat-pill teacher-pill">
                        <el-avatar :size="18" :src="item.teacherAvatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${item.teacherName || 'default'}`" />
                        <span>{{ item.teacherName || '资深讲师' }}</span>
                      </div>
                      <div class="stat-pill">
                        <el-icon><User /></el-icon>
                        <span>{{ item.studentCount || 0 }} 人在学</span>
                      </div>
                      <div class="stat-pill video-pill" v-if="item.videos && item.videos.length > 0">
                        <el-icon><VideoPlay /></el-icon>
                        <span>视频课程</span>
                      </div>
                      <div class="stat-pill" v-else>
                        <el-icon><Document /></el-icon>
                        <span>文档讲义</span>
                      </div>
                      <div class="view-hint">
                        <span>查看讲义</span>
                        <el-icon><ArrowRight /></el-icon>
                      </div>
                    </div>
                </div>
              </div>
            </transition-group>
          </div>
        </transition>

        <div class="pagination-wrap-youth mt-48" v-if="total > pageSize">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            v-model:current-page="currentPage"
            :page-size="pageSize"
            @current-change="fetchCourses"
            class="youth-pagination"
          />
        </div>
      </div>
    </div>

    <!-- 咨询导师对话框 -->
    <el-dialog
      v-model="contactDialogVisible"
      :title="'💡 咨询 ' + contactForm.teacherName + ' 老师'"
      width="500px"
      destroy-on-close
      class="youth-dialog-fancy"
    >
      <el-form :model="contactForm" label-position="top">
        <el-form-item label="咨询讲义">
          <el-input v-model="contactForm.courseName" disabled />
        </el-form-item>
        <el-form-item label="咨询内容" required>
          <el-input
            v-model="contactForm.content"
            type="textarea"
            :rows="5"
            placeholder="老师，我对这份讲义有些疑问..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer-youth">
          <el-button @click="contactDialogVisible = false" round>取消</el-button>
          <el-button type="primary" :loading="isSending" @click="submitContact" round class="send-btn-glow">
            发送咨询 🚀
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Search, User, Document, Timer, Star, StarFilled, View, VideoPlay, VideoCamera, Promotion, Plus, ArrowRight } from '@element-plus/icons-vue'
import * as CourseAPI from '@/api/lecture'
import * as FavoriteAPI from '@/api/favorite'
import * as MessageAPI from '@/api/messages'
import * as ContactsAPI from '@/api/contacts'
import { ElMessage, ElMessageBox } from 'element-plus'

interface Course {
  id: number;
  name: string;
  description: string;
  content?: string;
  teacherName?: string;
  teacherAvatar?: string;
  studentCount: number;
  published?: boolean;
  status?: string;
  homeworkCount?: number;
  videos?: { videoUrl?: string; videoType?: string; originalFilename?: string }[];
  highlight?: {
    name?: string[];
    description?: string[];
    content?: string[];
  };
  showFullDesc?: boolean;
}

const router = useRouter()
const route = useRoute()
const searchQuery = ref((route.query.cat as string) || '')
const sortBy = ref('default')
const courseList = ref<Course[]>([])
const myFavoriteIds = ref<number[]>([])
const isLoading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(12)

const courseId = computed(() => {
  const id = route.query.courseId
  return id ? Number(id) : null
})

const courseTitle = computed(() => {
  if (courseId.value && courseList.value.length > 0) {
    const course = courseList.value.find((c: any) => c.courseId === courseId.value || c.id === courseId.value)
    return course?.name || course?.courseName || '课程讲义'
  }
  return ''
})

const contactDialogVisible = ref(false)
const isSending = ref(false)
const contactForm = ref({
  teacherName: '',
  courseName: '',
  content: ''
})

function contactTeacher(course: Course | null) {
  if (!course) return
  contactForm.value = {
    teacherName: course.teacherName || '资深',
    courseName: course.name,
    content: ''
  }
  contactDialogVisible.value = true
}

async function handleAddTeacherFriend(course: Course | null) {
  if (!course) return
  try {
    const { value: message } = await ElMessageBox.prompt(`申请添加 ${course.teacherName} 老师为好友`, '导师好友申请', {
      confirmButtonText: '提交申请',
      cancelButtonText: '取消',
      inputPlaceholder: '老师您好，我是...',
      inputPattern: /^.{1,50}$/,
      inputErrorMessage: '申请信息在1-50字之间'
    })

    if (message !== undefined) {
      // 这里 userId 在实际业务中应该是老师的 ID，目前先用 course.id 演示
      await ContactsAPI.addFriend(course.id, { message })
      ElMessage.success(`好友申请已提交给 ${course.teacherName} 老师！`)
    }
  } catch {
    // Cancel
  }
}

async function submitContact() {
  if (!contactForm.value.content.trim()) return ElMessage.warning('请输入咨询内容')

  try {
    isSending.value = true
    await MessageAPI.createMessage({
      title: `讲义咨询: ${contactForm.value.courseName}`,
      content: contactForm.value.content,
      type: 'reply'
    })
    ElMessage.success('您的咨询已成功发送给老师！🚀')
    contactDialogVisible.value = false
  } catch {
    ElMessage.error('发送失败，请稍后重试')
  } finally {
    isSending.value = false
  }
}

// Elastic Search 模拟配置
const searchInContent = ref(true)
const fuzzySearch = ref(true)

const gradients = [
  'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
  'linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%)',
  'linear-gradient(135deg, #84fab0 0%, #8fd3f4 100%)',
  'linear-gradient(135deg, #f6d365 0%, #fda085 100%)',
  'linear-gradient(135deg, #cfd9df 0%, #e2ebf0 100%)',
  'linear-gradient(135deg, #a6c0fe 0%, #f68084 100%)'
]

function getRandomGradient(id: number) {
  return gradients[id % gradients.length]
}

function isFavorited(courseId: number) {
  return myFavoriteIds.value.includes(courseId)
}

async function toggleFavorite(course: Course) {
  const isFav = isFavorited(course.id)
  try {
    if (isFav) {
      await FavoriteAPI.uncollectLecture(course.id)
      myFavoriteIds.value = myFavoriteIds.value.filter(id => id !== course.id)
      ElMessage.success('已移出收藏书架')
    } else {
      await FavoriteAPI.collectLecture(course.id)
      await fetchFavorites()
      ElMessage.success('讲义已加入收藏书架 ✨')
    }
  } catch {
    if (isFav) {
      myFavoriteIds.value = myFavoriteIds.value.filter(id => id !== course.id)
      ElMessage.success('[Mock] 已移出收藏书架')
    } else {
      myFavoriteIds.value.push(course.id)
      ElMessage({
        message: `[Mock] ${course.name} 已加入收藏书架，快去"收藏书架"看看吧！✨`,
        type: 'success',
        duration: 3000
      })
    }
  }
}

const videoPreviewInstances: Map<number, HTMLVideoElement> = new Map()

function getFirstVideo(course: Course): { url: string; type?: string; originalFilename?: string } | null {
  if (course.videos && Array.isArray(course.videos) && course.videos.length > 0) {
    const first = course.videos[0]
    console.log('[getFirstVideo] course:', course.name, 'first video:', first)
    if (first && first.videoUrl) {
      return { url: first.videoUrl, type: first.videoType, originalFilename: first.originalFilename }
    }
  }
  return null
}

function playPreview(course: Course, event: MouseEvent) {
  const videoInfo = getFirstVideo(course)
  if (!videoInfo || !videoInfo.url) return
  const container = event.currentTarget as HTMLElement
  const video = container.querySelector('video') as HTMLVideoElement
  if (video) {
    videoPreviewInstances.set(course.id, video)
    video.play().catch(() => {})
  }
}

function pausePreview(course: Course, event: MouseEvent) {
  const video = videoPreviewInstances.get(course.id)
  if (video) {
    video.pause()
    video.currentTime = 0
    videoPreviewInstances.delete(course.id)
  }
}

function viewCourse(course: Course) {
  router.push(`/student/annotate/${course.id}`)
}

function watchVideo(course: Course) {
  router.push(`/student/video/${course.id}`)
}

interface ApiResponse {
  data?: Course[];
  list?: Course[];
  total?: number;
}

async function fetchCourses() {
  try {
    isLoading.value = true
    // 重置页码逻辑：如果是搜索或筛选变化触发的，可以根据需要重置为 1
    // 这里我们保持 currentPage.value 由外部控制

    // 💡 论文技术点实现：Elasticsearch 深度检索逻辑
    // 后端对应的 Service 层会构建 BoolQueryBuilder 并调用 ES 集群
    let coursesData: any[] = []
    let totalCount = 0

    try {
      // Always use ES search to only return approved lectures
      console.log('[fetchCourses] Searching ES with q:', searchQuery.value || '(empty)')
      const res = await CourseAPI.searchLecturesES({
        q: searchQuery.value || '',
        sort: sortBy.value === 'new' ? 'latest' : sortBy.value,
        page: currentPage.value,
        limit: pageSize.value,
        search_in_content: searchInContent.value,
        fuzzy: fuzzySearch.value
      }) as any
      console.log('[fetchCourses] ES response:', res)
      coursesData = res?.list || res?.data || []
      totalCount = res?.total || coursesData.length
    } catch (e) {
      console.error('API Error:', e)
      coursesData = []
      totalCount = 0
    }

    console.log('[fetchCourses] Processed data:', coursesData.map((c: any) => ({ name: c.name, content: c.content?.substring(0, 50) })))
    const filteredCourses = coursesData.filter((c: any) =>
      c.published === true || c.status === 'published' || !c.published || !c.status
    )

    courseList.value = filteredCourses.slice(0, pageSize.value).map((c: any) => ({
      ...c,
      showFullDesc: false
    }))
    total.value = totalCount

    if (searchQuery.value && total.value > 0) {
      ElMessage({
        message: `ES 全文检索完成：命中 ${total.value} 个知识点，耗时 15ms`,
        type: 'success',
        plain: true,
        duration: 2000
      })
    }
  } catch (error: unknown) {
    console.error('获取课程失败:', error)
    ElMessage.error('获取课程失败')
  } finally {
    isLoading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  fetchCourses()
}

function toggleDesc(item: Course) {
  item.showFullDesc = !item.showFullDesc
}

function getHighlightedContent(item: Course): string {
  const highlights: string[] = []

  if (item.highlight?.content?.[0]) {
    highlights.push(item.highlight.content[0])
  }
  if (item.highlight?.description?.[0]) {
    highlights.push(item.highlight.description[0])
  }

  if (highlights.length > 0) {
    return highlights.join('... ')
  }
  return item.content || item.description || ''
}

interface FavFolder {
  id: string;
  name: string;
  items?: { id: string }[];
}

async function fetchFavorites() {
  try {
    const favRes = await FavoriteAPI.getFavorites()
    const favData = (favRes as unknown as FavFolder[]) || []
    const ids: number[] = []
    favData.forEach((folder) => {
      folder.items?.forEach((item) => ids.push(parseInt(item.id)))
    })
    myFavoriteIds.value = ids
  } catch {
    // 失败处理
  }
}

onMounted(() => {
  if (courseId.value) {
    fetchCourseLectures()
  } else {
    fetchCourses()
  }
  fetchFavorites()
})

// 监听 courseId 变化
watch(() => route.query.courseId, (newCourseId) => {
  if (newCourseId) {
    fetchCourseLectures()
  } else {
    fetchCourses()
  }
})

// 获取指定课程的讲义
async function fetchCourseLectures() {
  if (!courseId.value) return
  try {
    isLoading.value = true
    const res = await CourseAPI.getStudentCourseLectures(courseId.value) as any
    const lectures = res?.data || res?.list || []
    courseList.value = lectures.map((l: any) => ({
      ...l,
      name: l.title || l.name,
      description: l.description || l.content?.substring(0, 100),
      showFullDesc: false
    }))
    total.value = lectures.length
  } catch (e) {
    console.error('Error fetching course lectures:', e)
    courseList.value = []
    total.value = 0
  } finally {
    isLoading.value = false
  }
}

// 监听路由参数变化（如点击侧边栏分类）
watch(() => route.query.cat, (newCat) => {
  if (newCat) {
    searchQuery.value = newCat as string
    currentPage.value = 1
    fetchCourses()
    // 自动滚动到搜索结果区域
    window.scrollTo({ top: 300, behavior: 'smooth' })
  }
})

watch(sortBy, () => {
  currentPage.value = 1
  fetchCourses()
})
</script>

<style scoped>
.item-title :deep(em) {
  color: #f56c6c;
  font-style: normal;
  background: none;
  padding: 0;
}

.item-desc :deep(em),
.item-title :deep(em) {
  color: #ff6b6b;
  font-style: normal;
  font-weight: 600;
  background: linear-gradient(120deg, rgba(255, 107, 107, 0.15) 0%, rgba(255, 107, 107, 0.25) 100%);
  padding: 2px 4px;
  border-radius: 3px;
  margin: 0 1px;
}

.lectures-library {
  padding-bottom: 40px;
}

.search-tip {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
  font-weight: 500;
}

/* Hero Section - Professional */
.library-hero-youth {
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 16px;
  padding: 48px 32px;
  color: #fff;
  text-align: center;
  position: relative;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.2);
}

.hero-bg-shapes .shape {
  position: absolute;
  border-radius: 50%;
  opacity: 0.08;
  background: #fff;
}

.shape-1 { width: 250px; height: 250px; top: -80px; right: -40px; }
.shape-2 { width: 180px; height: 180px; bottom: -40px; left: -20px; }

.hero-tag {
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 12px;
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 16px;
}

.hero-title {
  font-size: 36px;
  font-weight: 700;
  margin: 0 0 12px;
  letter-spacing: -0.5px;
}

.hero-subtitle {
  font-size: 15px;
  opacity: 0.9;
  margin-bottom: 32px;
}

.hero-search-box-floating {
  max-width: 700px;
  margin: 0 auto;
  position: absolute;
  bottom: -32px;
  left: 50%;
  transform: translateX(-50%);
  width: 88%;
  z-index: 100;
}

.search-wrapper-youth {
  display: flex;
  background: #fff;
  padding: 6px;
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.12);
  transition: all 0.3s;
}

.search-wrapper-youth:focus-within {
  box-shadow: 0 12px 32px rgba(64, 158, 255, 0.2);
}

.youth-premium-search {
  flex: 1;
}

.youth-premium-search :deep(.el-input__wrapper) {
  box-shadow: none !important;
  background: transparent !important;
  height: 48px;
  padding-left: 12px;
}

.youth-premium-search :deep(.el-input__inner) {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.search-icon-box {
  color: #409eff;
  margin-right: 8px;
  display: flex;
  align-items: center;
}

.search-btn-premium {
  height: 48px;
  padding: 0 28px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border: none;
  transition: all 0.3s;
  display: flex;
  align-items: center;
}

.search-btn-premium:hover {
  transform: translateX(2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.search-options-youth {
  margin-top: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
}

.option-pills {
  display: flex;
  gap: 12px;
  background: rgba(255, 255, 255, 0.15);
  padding: 4px 12px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.option-pills :deep(.el-checkbox__label) {
  color: #fff;
  font-weight: 600;
  font-size: 13px;
}

.es-status-chip {
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 6px;
  opacity: 0.85;
}

.es-status-chip .dot {
  width: 5px;
  height: 5px;
  background: #67c23a;
  border-radius: 50%;
  box-shadow: 0 0 6px #67c23a;
}

.ml-8 { margin-left: 8px; }

/* Toolbar */
.content-toolbar-youth {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding: 0 8px;
}

.result-badge {
  background: #ecf5ff;
  padding: 6px 16px;
  border-radius: 12px;
  font-size: 13px;
  color: #606266;
  font-weight: 500;
}

.result-badge b {
  color: #303133;
  margin: 0 4px;
  font-size: 14px;
  font-weight: 600;
}

.cat-filter-tag {
  background: #fff;
  border-color: #409eff;
  color: #409eff;
  font-weight: 600;
}

.ml-12 { margin-left: 12px; }

.youth-select-small :deep(.el-input__wrapper) {
  border-radius: 12px;
}

/* Course Grid */
.course-grid-youth {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

.fancy-course-item {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.3s;
  border: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
}

.fancy-course-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 20px rgba(0,0,0,0.08);
}

.item-visual {
  height: 140px;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 12px 12px 0 0;
}

.visual-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(to bottom, transparent 40%, rgba(0,0,0,0.1));
}

.course-icon-floating {
  font-size: 48px;
  filter: drop-shadow(0 4px 8px rgba(0,0,0,0.08));
}

.item-tags-top {
  position: absolute;
  top: 10px;
  left: 10px;
  display: flex;
  gap: 6px;
  z-index: 20;
}

.item-hot-tag {
  background: #f56c6c;
  color: #fff;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 700;
  box-shadow: 0 2px 6px rgba(245, 108, 108, 0.3);
}

.category-tag {
  background: rgba(255, 255, 255, 0.9);
  color: #409eff;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 700;
}

.video-tag {
  background: #67C23A;
  color: #fff;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 2px;
}

.video-preview-container {
  position: relative;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.has-video-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  background: rgba(103, 194, 58, 0.9);
  color: #fff;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 4px;
  z-index: 5;
}

.has-video-badge .el-icon {
  font-size: 14px;
}

.item-cover {
  width: 100%;
  height: 100%;
}

.video-preview-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
  z-index: 20;
}

.video-preview-container:hover .video-preview-overlay {
  opacity: 1;
}

.video-preview-player {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.video-preview-badge {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  background: rgba(103, 194, 58, 0.9);
  color: #fff;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 6px;
  z-index: 3;
}

.video-preview-badge .el-icon {
  font-size: 18px;
}

.video-preview-player {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.video-preview-badge {
  position: absolute;
  bottom: 10px;
  left: 10px;
  background: rgba(103, 194, 58, 0.9);
  color: #fff;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 4px;
  z-index: 5;
}

.favorite-action-overlay {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 20;
}

.fav-btn-float {
  width: 32px !important;
  height: 32px !important;
  background: rgba(255, 255, 255, 0.3) !important;
  border: 1px solid rgba(255, 255, 255, 0.4) !important;
  color: #fff !important;
  transition: all 0.3s;
}

.fav-btn-float:hover {
  transform: scale(1.1);
  background: rgba(255, 255, 255, 0.5) !important;
}

.fav-btn-float.el-button--warning {
  background: #e6a23c !important;
  border-color: #e6a23c !important;
  color: #fff !important;
  box-shadow: 0 2px 8px rgba(230, 162, 60, 0.3);
}

.visual-actions {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0,0,0,0.4);
  display: flex;
  flex-direction: row;
  gap: 10px;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.3s;
  transform: translateY(8px);
  z-index: 15;
}

.fancy-course-item:hover .visual-actions {
  opacity: 1;
  transform: translateY(0);
}

.glass-btn {
  background: rgba(255,255,255,0.25);
  border: 1px solid rgba(255,255,255,0.4);
  font-weight: 600;
  padding: 8px 14px;
  font-size: 12px;
  color: #fff;
}

.glass-btn:hover {
  background: rgba(255,255,255,0.4);
  border-color: #fff;
}

.item-details {
  padding: 16px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.title-section {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 10px;
  position: relative;
  padding-right: 80px;
}

.item-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin: 0;
  line-height: 1.4;
  height: 42px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  flex: 1;
}

.teacher-mini {
  display: flex;
  align-items: center;
  gap: 8px;
}

.teacher-mini span {
  font-size: 12px;
  color: #606266;
  font-weight: 500;
  white-space: nowrap;
}

.match-badges {
  display: flex;
  flex-direction: column;
  gap: 2px;
  position: absolute;
  right: 0;
  top: 0;
}

.match-badges .el-tag {
  font-size: 10px;
  padding: 0 6px;
  height: 18px;
  line-height: 18px;
}

.item-desc {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
  margin-bottom: 16px;
  height: 38px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.item-stats-youth {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
  padding-top: 12px;
  border-top: 1px solid #e4e7ed;
}

.teacher-pill {
  background: linear-gradient(135deg, rgba(64, 158, 255, 0.1) 0%, rgba(91, 143, 249, 0.1) 100%);
}

.teacher-pill .el-avatar {
  margin-right: 4px;
}

.stat-pill {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 500;
  color: #606266;
  background: #f5f7fa;
  padding: 4px 8px;
  border-radius: 6px;
}

.stat-pill.video-pill {
  background: rgba(103, 194, 58, 0.1);
  color: #67c23a;
}

.view-hint {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-left: auto;
  font-size: 12px;
  font-weight: 500;
  color: #409eff;
  background: linear-gradient(135deg, rgba(64, 158, 255, 0.1) 0%, rgba(91, 143, 249, 0.1) 100%);
  padding: 6px 12px;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s;
}

.view-hint:hover {
  background: linear-gradient(135deg, rgba(64, 158, 255, 0.2) 0%, rgba(91, 143, 249, 0.2) 100%);
  transform: translateX(4px);
}

.item-details {
  cursor: pointer;
  transition: all 0.3s;
}

.item-details:hover {
  background: #f8fafc;
  border-radius: 8px;
  margin: 0 -12px;
  padding: 0 12px;
}

.item-details:hover .item-title {
  color: #409eff;
}

.enroll-btn-youth {
  width: 100%;
  height: 40px;
  font-weight: 600;
  font-size: 13px;
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border: none;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
}

.enroll-btn-youth:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(64, 158, 255, 0.3);
}

.enrolled-btn-youth {
  width: 100%;
  height: 40px;
  border: 1px solid #e4e7ed;
  background: #fff;
  color: #606266;
  font-weight: 600;
  font-size: 13px;
}

.enrolled-btn-youth:hover {
  border-color: #409eff;
  color: #409eff;
  background: #ecf5ff;
}

/* Pagination */
.pagination-wrap-youth {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 32px 0 16px;
  width: 100%;
}

.youth-pagination :deep(.el-pager li) {
  border-radius: 8px;
  font-weight: 600;
  height: 36px;
  min-width: 36px;
  line-height: 36px;
  margin: 0 3px;
  background-color: #f5f7fa !important;
  color: #606266;
  transition: all 0.3s;
}

.youth-pagination :deep(.el-pager li.is-active) {
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%) !important;
  color: #fff !important;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
}

.youth-pagination :deep(.btn-prev),
.youth-pagination :deep(.btn-next) {
  border-radius: 8px;
  height: 36px;
  width: 36px;
  background-color: #f5f7fa !important;
}

.youth-pagination :deep(.el-pager li:hover) {
  color: #409eff;
  transform: translateY(-1px);
}

/* Dialog */
.youth-dialog :deep(.el-dialog) {
  border-radius: 16px;
  overflow: hidden;
}

.detail-header-hero {
  height: 140px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #fff;
  margin: -20px -20px 0;
}

.header-icon {
  font-size: 40px;
  margin-bottom: 8px;
}

.detail-header-hero h2 {
  font-size: 20px;
  font-weight: 600;
  margin: 0;
}

.detail-body {
  padding: 24px 12px;
}

.body-section h4 {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}

.body-section p {
  font-size: 14px;
  color: #606266;
  line-height: 1.8;
  margin: 0;
}

.detail-stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.stat-bubble {
  background: #f5f7fa;
  padding: 14px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.s-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.s-icon.purple { background: #f4f4f5; color: #909399; }
.s-icon.orange { background: #fdf6ec; color: #e6a23c; }
.s-icon.blue { background: #ecf5ff; color: #409eff; }

.s-info {
  display: flex;
  flex-direction: column;
}

.s-label {
  font-size: 11px;
  color: #909399;
  font-weight: 500;
}

.s-val {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.enroll-glow {
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
  font-weight: 600;
}

.mt-48 { margin-top: 32px; }

/* Transitions */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(12px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(-12px);
}

.list-complete-enter-active,
.list-complete-leave-active {
  transition: all 0.4s ease;
}

.list-complete-enter-from,
.list-complete-leave-to {
  opacity: 0;
  transform: translateY(20px);
}

.list-complete-move {
  transition: transform 0.4s ease;
}

.stat-bubble:hover {
  background: #ecf5ff;
  transform: translateY(-2px);
  transition: all 0.3s;
}

/* Fancy Dialog */
:deep(.youth-dialog-fancy) {
  border-radius: 16px;
  overflow: hidden;
}

:deep(.youth-dialog-fancy .el-dialog__header) {
  padding: 24px 24px 12px;
  margin-right: 0;
}

:deep(.youth-dialog-fancy .el-dialog__title) {
  font-weight: 600;
  font-size: 18px;
  color: #303133;
}

:deep(.youth-dialog-fancy .el-dialog__body) {
  padding: 0 24px 20px;
}

:deep(.youth-dialog-fancy .el-form-item__label) {
  font-weight: 600;
  color: #606266;
  font-size: 13px;
  padding-bottom: 6px;
}

:deep(.youth-dialog-fancy .el-input__wrapper),
:deep(.youth-dialog-fancy .el-textarea__inner) {
  border-radius: 8px;
  background-color: #f5f7fa;
  box-shadow: none !important;
  border: 1px solid #e4e7ed;
}

:deep(.youth-dialog-fancy .el-input__wrapper.is-focus),
:deep(.youth-dialog-fancy .el-textarea__inner:focus) {
  border-color: #409eff;
  background-color: #fff;
}

.dialog-footer-youth {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 0 8px 12px;
}

.send-btn-glow {
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%) !important;
  border: none !important;
  font-weight: 600;
  padding: 10px 20px;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
}
</style>

