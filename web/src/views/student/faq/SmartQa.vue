<template>
  <div class="faq-container">
    <el-card class="faq-card">
      <template #header>
        <div class="card-header">
          <h2>🤖 智能问答助手</h2>
          <span class="subtitle">{{ roleTitle }}</span>
        </div>
      </template>

      <!-- 搜索框 -->
      <div class="search-box">
        <el-input
          v-model="searchQuestion"
          :placeholder="searchPlaceholder"
          size="large"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button :icon="Search" @click="handleSearch" :loading="loading">提问</el-button>
          </template>
        </el-input>
      </div>

      <!-- 热门问题标签 -->
      <div class="hot-tags" v-if="!searchResult && !loading">
        <span class="hot-label">热门问题：</span>
        <el-tag
          v-for="faq in hotFaqs"
          :key="faq.id"
          class="hot-tag"
          @click="viewFaqDetail(faq)"
        >
          {{ faq.question }}
        </el-tag>
      </div>

      <!-- 搜索结果 -->
      <div class="search-result" v-if="searchResult">
        <div class="result-header">
          <span class="match-badge" :class="getMatchClass(searchResult.matchType)">
            {{ searchResult.matchType || '推荐' }}
          </span>
          <span class="result-keywords">
            关键词：{{ searchResult.keywords?.join('、') }}
          </span>
        </div>

        <!-- 最佳匹配 -->
        <div class="best-match" v-if="searchResult.bestMatch">
          <div class="answer-box">
            <h3>📌 {{ searchResult.bestMatch.question }}</h3>
            <div class="answer-content">{{ searchResult.bestMatch.answer }}</div>
            
            <div class="answer-actions">
              <span class="helpful-text">这个回答有帮助吗？</span>
              <el-button 
                type="success" 
                size="small" 
                @click="handleFeedback(searchResult.bestMatch.id, true)"
              >
                👍 有帮助 ({{ searchResult.bestMatch.usefulCount }})
              </el-button>
              <el-button 
                type="info" 
                size="small" 
                @click="handleFeedback(searchResult.bestMatch.id, false)"
              >
                👎 没帮助
              </el-button>
            </div>
          </div>
        </div>

        <!-- 推荐问题 -->
        <div class="recommendations" v-if="searchResult.recommendations?.length > 1">
          <h4>💡 相关问题推荐：</h4>
          <div class="recommend-list">
            <div
              v-for="faq in searchResult.recommendations.slice(1)"
              :key="faq.id"
              class="recommend-item"
              @click="viewFaqDetail(faq)"
            >
              <span class="recommend-question">{{ faq.question }}</span>
              <el-tag size="small" type="info">{{ getCategoryName(faq.category) }}</el-tag>
            </div>
          </div>
        </div>

        <!-- 无结果 -->
        <div class="no-result" v-if="searchResult.message === '未找到相关问题'">
          <el-empty description="未找到相关答案">
            <template #image>
              <span style="font-size: 60px">🤔</span>
            </template>
          </el-empty>
          <p>{{ noResultTip }}</p>
        </div>

        <!-- 提问人工 -->
        <div class="ask-human" v-if="searchResult.canAskHuman">
          <el-alert
            :title="askHumanTitle"
            type="warning"
            :closable="false"
          >
            <template #default>
              <p>{{ askHumanTip }}</p>
              <el-button type="primary" size="small" @click="contactSupport">
                {{ askHumanBtn }}
              </el-button>
            </template>
          </el-alert>
        </div>

        <!-- 返回按钮 -->
        <div class="back-btn">
          <el-button @click="clearSearch">返回首页</el-button>
        </div>
      </div>

      <!-- 加载中 -->
      <div class="loading" v-if="loading">
        <el-skeleton :rows="5" animated />
        <p>正在智能分析您的问题...</p>
      </div>
    </el-card>

    <!-- 常见问题分类 -->
    <el-row :gutter="20" class="category-row">
      <el-col :span="24">
        <el-card class="category-card">
          <template #header>
            <h3>📚 问题分类</h3>
          </template>
          <div class="categories">
            <div
              v-for="cat in displayCategories"
              :key="cat.name"
              class="category-item"
              @click="selectCategory(cat.name)"
            >
              <span class="category-icon">{{ getCategoryIcon(cat.name) }}</span>
              <span class="category-name">{{ getCategoryName(cat.name) }}</span>
              <span class="category-count">{{ cat.count }} 个问题</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getRole } from '@/utils/request'
import { askQuestion, getHotFaqs, getFaqCategories, getFaqsByCategory, feedbackFaq, type Faq, type FaqSearchResult } from '@/api/faq'

const route = useRoute()
const searchQuestion = ref('')
const loading = ref(false)
const hotFaqs = ref<Faq[]>([])
const categories = ref<Array<{ name: string; count: number }>>([])
const searchResult = ref<FaqSearchResult | null>(null)
const categoryFaqs = ref<Faq[]>([])
const selectedCategory = ref<string | null>(null)

// 获取用户角色
const userRole = computed(() => {
  return getRole() || 'student'
})

// 根据角色显示不同的配置
const roleConfig = computed(() => {
  if (userRole.value === 'teacher') {
    return {
      title: '教师功能使用指南',
      searchPlaceholder: '请输入您的问题，例如：如何创建课程？如何发布作业？',
      noResultTip: '请尝试其他关键词，或联系管理员获取帮助',
      askHumanTitle: '没找到满意的答案？',
      askHumanTip: '请联系管理员获取人工帮助',
      askHumanBtn: '联系管理员',
      categories: ['course', 'homework', 'general']
    }
  }
  // 学生默认配置
  return {
    title: '遇到问题？请问我吧！',
    searchPlaceholder: '请输入您的问题，例如：如何选课？如何提交作业？',
    noResultTip: '请尝试其他关键词，或联系老师寻求帮助',
    askHumanTitle: '没找到满意的答案？',
    askHumanTip: '请联系课程老师或管理员获取人工帮助',
    askHumanBtn: '联系老师',
    categories: ['account', 'course', 'homework', 'general']
  }
})

const roleTitle = computed(() => roleConfig.value.title)
const searchPlaceholder = computed(() => roleConfig.value.searchPlaceholder)
const noResultTip = computed(() => roleConfig.value.noResultTip)
const askHumanTitle = computed(() => roleConfig.value.askHumanTitle)
const askHumanTip = computed(() => roleConfig.value.askHumanTip)
const askHumanBtn = computed(() => roleConfig.value.askHumanBtn)

// 显示符合条件的分类
const displayCategories = computed(() => {
  const allowed = roleConfig.value.categories
  return categories.value.filter(cat => allowed.includes(cat.name))
})

onMounted(async () => {
  await loadCategories()
  await loadHotFaqs()
})

async function loadHotFaqs() {
  try {
    const res = await getHotFaqs(8)
    let allFaqs = res || []
    // 根据角色过滤热门问题
    const allowed = roleConfig.value.categories
    hotFaqs.value = allFaqs.filter(faq => allowed.includes(faq.category)).slice(0, 8)
  } catch (error) {
    console.error('加载热门问题失败', error)
  }
}

async function loadCategories() {
  try {
    const res = await getFaqCategories()
    categories.value = res || []
  } catch (error) {
    console.error('加载分类失败', error)
  }
}

async function handleSearch() {
  if (!searchQuestion.value.trim()) {
    ElMessage.warning('请输入问题')
    return
  }
  
  loading.value = true
  searchResult.value = null
  selectedCategory.value = null
  
  try {
    const res = await askQuestion(searchQuestion.value, userRole.value)
    searchResult.value = res
  } catch (error) {
    ElMessage.error('搜索失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function viewFaqDetail(faq: Faq) {
  searchQuestion.value = faq.question
  handleSearch()
}

async function handleFeedback(id: number, isUseful: boolean) {
  try {
    await feedbackFaq(id, isUseful)
    ElMessage.success(isUseful ? '感谢您的反馈！' : '我们会继续改进')
    if (searchResult.value?.bestMatch) {
      if (isUseful) {
        searchResult.value.bestMatch.usefulCount++
      } else {
        searchResult.value.bestMatch.notUsefulCount++
      }
    }
  } catch (error) {
    ElMessage.error('反馈失败')
  }
}

function clearSearch() {
  searchResult.value = null
  searchQuestion.value = ''
  selectedCategory.value = null
}

async function selectCategory(category: string) {
  selectedCategory.value = category
  loading.value = true
  try {
    const res = await getFaqsByCategory(category)
    categoryFaqs.value = res || []
    // 将分类结果展示为搜索结果
    searchResult.value = {
      success: true,
      message: '',
      question: '',
      keywords: [],
      bestMatch: categoryFaqs.value[0] || undefined,
      recommendations: categoryFaqs.value,
      canAskHuman: false
    }
  } catch (error) {
    ElMessage.error('加载分类失败')
  } finally {
    loading.value = false
  }
}

function contactSupport() {
  if (userRole.value === 'teacher') {
    ElMessage.info('请联系管理员获取帮助')
  } else {
    ElMessage.info('请联系课程老师或管理员获取帮助')
  }
}

function getMatchClass(matchType?: string) {
  if (matchType === '完全匹配') return 'match-perfect'
  if (matchType === '高度相似') return 'match-high'
  if (matchType === '可能相关') return 'match-medium'
  return 'match-low'
}

function getCategoryIcon(category: string) {
  const icons: Record<string, string> = {
    account: '👤',
    course: '📚',
    homework: '📝',
    general: '❓',
    other: '💡'
  }
  return icons[category] || '❓'
}

function getCategoryName(category: string) {
  const names: Record<string, string> = {
    account: '账号问题',
    course: '课程问题',
    homework: '作业问题',
    general: '常见问题',
    other: '其他问题'
  }
  return names[category] || category
}
</script>

<style scoped>
.faq-container {
  padding: 20px;
  max-width: 900px;
  margin: 0 auto;
}

.faq-card {
  margin-bottom: 20px;
}

.card-header {
  text-align: center;
}

.card-header h2 {
  margin: 0;
  color: #409eff;
}

.subtitle {
  color: #909399;
  font-size: 14px;
}

.search-box {
  margin: 20px 0;
}

.hot-tags {
  margin-top: 20px;
}

.hot-label {
  font-weight: bold;
  margin-right: 10px;
}

.hot-tag {
  margin-right: 10px;
  cursor: pointer;
}

.hot-tag:hover {
  background-color: #409eff;
  color: white;
}

.search-result {
  margin-top: 30px;
}

.result-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 20px;
}

.match-badge {
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: bold;
}

.match-perfect {
  background-color: #67c23a;
  color: white;
}

.match-high {
  background-color: #409eff;
  color: white;
}

.match-medium {
  background-color: #e6a23c;
  color: white;
}

.match-low {
  background-color: #909399;
  color: white;
}

.result-keywords {
  color: #909399;
  font-size: 14px;
}

.best-match {
  margin-bottom: 20px;
}

.answer-box {
  background: #f5f7fa;
  padding: 20px;
  border-radius: 8px;
  border-left: 4px solid #409eff;
}

.answer-box h3 {
  margin-top: 0;
  color: #303133;
}

.answer-content {
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.answer-actions {
  margin-top: 15px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.helpful-text {
  color: #909399;
  font-size: 14px;
}

.recommendations {
  margin-top: 20px;
}

.recommendations h4 {
  margin-bottom: 15px;
}

.recommend-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.recommend-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
  cursor: pointer;
  transition: background 0.3s;
}

.recommend-item:hover {
  background: #ecf5ff;
}

.recommend-question {
  color: #409eff;
}

.no-result {
  text-align: center;
  padding: 40px 0;
}

.ask-human {
  margin-top: 20px;
}

.back-btn {
  margin-top: 30px;
  text-align: center;
}

.loading {
  text-align: center;
  padding: 40px 0;
}

.loading p {
  color: #909399;
  margin-top: 20px;
}

.category-row {
  margin-top: 20px;
}

.category-card h3 {
  margin: 0;
}

.categories {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 15px;
}

.category-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
}

.category-item:hover {
  background: #ecf5ff;
  transform: translateY(-2px);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.category-icon {
  font-size: 32px;
  margin-bottom: 10px;
}

.category-name {
  font-weight: bold;
  color: #303133;
  margin-bottom: 5px;
}

.category-count {
  font-size: 12px;
  color: #909399;
}
</style>
