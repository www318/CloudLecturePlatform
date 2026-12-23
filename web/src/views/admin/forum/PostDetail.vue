<template>
  <div class="post-detail-container">
    <el-button @click="goBack" class="back-btn">
      <el-icon><ArrowLeft /></el-icon> 返回
    </el-button>

    <el-row :gutter="20">
      <el-col :span="16">
        <el-card v-loading="loading">
          <div class="post-header">
            <div class="post-title">
              <el-tag v-if="post.isTop === 1" type="danger">置顶</el-tag>
              <el-tag v-if="post.isEssence === 1" type="warning">精华</el-tag>
              <el-tag v-if="post.status === 'pending'" type="warning">待审核</el-tag>
              <el-tag v-if="post.status === 'approved'" type="success">已通过</el-tag>
              <el-tag v-if="post.status === 'rejected'" type="danger">已拒绝</el-tag>
              <h1>{{ post.title }}</h1>
            </div>
            <div class="post-info">
              <el-avatar :src="post.userAvatar || defaultAvatar" :size="40">
                {{ post.username?.charAt(0)?.toUpperCase() }}
              </el-avatar>
              <div class="info-text">
                <span class="username">{{ post.username || '未知' }}</span>
                <el-tag :type="getRoleTagType(post.userRole)" size="small">{{ getRoleName(post.userRole) }}</el-tag>
                <span class="time">{{ formatTime(post.createdAt) }}</span>
              </div>
            </div>
            <div class="post-stats">
              <span><el-icon><View /></el-icon> {{ post.viewCount }} 浏览</span>
              <span><el-icon><Star /></el-icon> {{ post.likeCount }} 点赞</span>
              <span><el-icon><ChatDotRound /></el-icon> {{ post.replyCount }} 回复</span>
            </div>
            <div class="post-tags" v-if="post.tags">
              <el-tag 
                v-for="tag in post.tags.split(',')" 
                :key="tag" 
                size="small" 
                type="info"
              >
                {{ tag.trim() }}
              </el-tag>
            </div>
          </div>

          <el-divider />

          <div class="post-content" v-html="processedContent"></div>

          <el-divider />

          <div class="post-footer">
            <span class="category">分类: {{ getCategoryName(post.category) }}</span>
            <span v-if="post.status === 'rejected' && post.rejectReason" class="reject-reason">
              拒绝原因: {{ post.rejectReason }}
            </span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <span>审核操作</span>
          </template>
          
          <div v-if="post.status === 'pending'" class="audit-actions">
            <el-button type="success" size="large" @click="handleApprove" :loading="approving">
              <el-icon><Check /></el-icon> 通过审核
            </el-button>
            <el-button type="danger" size="large" @click="showRejectDialog">
              <el-icon><Close /></el-icon> 拒绝
            </el-button>
          </div>

          <div v-else-if="post.status === 'approved'" class="audit-actions">
            <el-button @click="toggleTop">
              {{ post.isTop === 1 ? '取消置顶' : '置顶' }}
            </el-button>
            <el-button @click="toggleEssence">
              {{ post.isEssence === 1 ? '取消加精' : '加精' }}
            </el-button>
            <el-button type="danger" @click="handleDelete">删除帖子</el-button>
          </div>

          <div v-else-if="post.status === 'rejected'" class="audit-actions">
            <el-button type="success" @click="handleApprove">重新通过</el-button>
            <el-button type="danger" @click="handleDelete">删除帖子</el-button>
          </div>

          <el-divider />

          <div class="post-meta-info">
            <p><strong>帖子ID:</strong> {{ post.id }}</p>
            <p><strong>用户ID:</strong> {{ post.userId }}</p>
            <p><strong>创建时间:</strong> {{ formatTime(post.createdAt) }}</p>
            <p><strong>更新时间:</strong> {{ formatTime(post.updatedAt) }}</p>
            <p v-if="post.reviewTime"><strong>审核时间:</strong> {{ formatTime(post.reviewTime) }}</p>
            <p v-if="post.reviewerId"><strong>审核人ID:</strong> {{ post.reviewerId }}</p>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="rejectDialogVisible" title="拒绝帖子" width="400px">
      <el-form>
        <el-form-item label="拒绝原因">
          <el-input v-model="rejectReason" type="textarea" :rows="4" placeholder="请输入拒绝原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject" :loading="rejecting">确定拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, View, Star, ChatDotRound, Check, Close } from '@element-plus/icons-vue'
import { getPostById, approvePost, rejectPost, togglePostTop, togglePostEssence, deletePost, type ForumPost } from '@/api/forum'
import { marked } from 'marked'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const approving = ref(false)
const rejecting = ref(false)
const post = ref<ForumPost>({} as ForumPost)
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const rejectDialogVisible = ref(false)
const rejectReason = ref('')

const processedContent = computed(() => {
  if (!post.value.content) return ''
  return marked(post.value.content)
})

function formatTime(time: string | undefined) {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

function getRoleTagType(role: string | undefined) {
  switch (role) {
    case 'admin': return 'danger'
    case 'teacher': return 'warning'
    default: return 'info'
  }
}

function getRoleName(role: string | undefined) {
  switch (role) {
    case 'admin': return '管理员'
    case 'teacher': return '教师'
    case 'student': return '学生'
    default: return '用户'
  }
}

function getCategoryName(category: string | undefined) {
  const map: Record<string, string> = {
    general: '综合',
    question: '提问',
    share: '分享',
    note: '笔记'
  }
  return map[category || ''] || category || '未分类'
}

function goBack() {
  router.push('/admin/forum/moderation')
}

async function loadPost() {
  loading.value = true
  try {
    const idParam = route.params.id
    const id = Number(idParam)
    
    if (!id || isNaN(id)) {
      console.error('Invalid post ID:', idParam)
      router.push('/admin/forum/moderation')
      return
    }
    
    const res = await getPostById(id)
    post.value = res || {} as ForumPost
  } catch (error) {
    console.error('Failed to load post:', error)
    ElMessage.error('加载帖子失败')
  } finally {
    loading.value = false
  }
}

async function handleApprove() {
  approving.value = true
  try {
    await approvePost(post.value.id!)
    ElMessage.success('帖子已通过审核')
    await loadPost()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    approving.value = false
  }
}

function showRejectDialog() {
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

async function confirmReject() {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  
  rejecting.value = true
  try {
    await rejectPost(post.value.id!, rejectReason.value)
    ElMessage.success('帖子已拒绝')
    rejectDialogVisible.value = false
    await loadPost()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    rejecting.value = false
  }
}

async function toggleTop() {
  try {
    await togglePostTop(post.value.id!)
    ElMessage.success(post.value.isTop === 1 ? '已取消置顶' : '已置顶')
    await loadPost()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function toggleEssence() {
  try {
    await togglePostEssence(post.value.id!)
    ElMessage.success(post.value.isEssence === 1 ? '已取消加精' : '已加精')
    await loadPost()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除这篇帖子吗？', '提示', { type: 'warning' })
    await deletePost(post.value.id!)
    ElMessage.success('删除成功')
    router.push('/admin/forum/moderation')
  } catch (error) {
    // 用户取消
  }
}

onMounted(() => {
  loadPost()
})
</script>

<style scoped>
.post-detail-container {
  padding: 20px;
}

.back-btn {
  margin-bottom: 20px;
}

.post-header {
  margin-bottom: 20px;
}

.post-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
}

.post-title h1 {
  margin: 0;
  font-size: 24px;
}

.post-info {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 15px;
}

.info-text {
  display: flex;
  flex-direction: column;
}

.username {
  font-weight: bold;
}

.time {
  color: #909399;
  font-size: 12px;
}

.post-stats {
  display: flex;
  gap: 20px;
  color: #909399;
  margin-bottom: 10px;
}

.post-stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.post-tags {
  display: flex;
  gap: 8px;
}

.post-content {
  font-size: 15px;
  line-height: 1.8;
  color: #303133;
  min-height: 200px;
}

.post-footer {
  display: flex;
  justify-content: space-between;
  color: #909399;
}

.reject-reason {
  color: #f56c6c;
}

.audit-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.post-meta-info p {
  margin: 8px 0;
  font-size: 13px;
  color: #606266;
}

.post-content {
  font-size: 15px;
  line-height: 1.8;
  color: #303133;
}

.post-content :deep(h1) {
  font-size: 1.8em;
  font-weight: 600;
  margin: 1em 0 0.5em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid #ebeef5;
  color: #1a1a1a;
}

.post-content :deep(h2) {
  font-size: 1.5em;
  font-weight: 600;
  margin: 1em 0 0.5em;
  padding-bottom: 0.2em;
  border-bottom: 1px solid #ebeef5;
  color: #2c3e50;
}

.post-content :deep(h3) {
  font-size: 1.25em;
  font-weight: 600;
  margin: 1em 0 0.5em;
  color: #34495e;
}

.post-content :deep(h4),
.post-content :deep(h5),
.post-content :deep(h6) {
  font-weight: 600;
  margin: 1em 0 0.5em;
  color: #4a5568;
}

.post-content :deep(p) {
  margin: 0.8em 0;
  line-height: 1.8;
}

.post-content :deep(ul),
.post-content :deep(ol) {
  margin: 0.8em 0;
  padding-left: 2em;
}

.post-content :deep(li) {
  margin: 0.3em 0;
  line-height: 1.6;
}

.post-content :deep(blockquote) {
  margin: 1em 0;
  padding: 0.5em 1em;
  border-left: 4px solid #409eff;
  background-color: #f5f7fa;
  color: #606266;
}

.post-content :deep(code) {
  padding: 0.2em 0.4em;
  margin: 0 0.2em;
  font-size: 0.9em;
  background-color: #f1f3f5;
  border-radius: 3px;
  font-family: 'Consolas', 'Monaco', monospace;
  color: #e74c3c;
}

.post-content :deep(pre) {
  margin: 1em 0;
  padding: 1em;
  background-color: #282c34;
  border-radius: 6px;
  overflow-x: auto;
}

.post-content :deep(pre code) {
  padding: 0;
  margin: 0;
  background-color: transparent;
  color: #abb2bf;
  font-size: 0.9em;
  line-height: 1.5;
}

.post-content :deep(table) {
  width: 100%;
  margin: 1em 0;
  border-collapse: collapse;
  font-size: 0.95em;
}

.post-content :deep(th),
.post-content :deep(td) {
  padding: 0.6em 1em;
  border: 1px solid #dcdfe6;
  text-align: left;
}

.post-content :deep(th) {
  background-color: #f5f7fa;
  font-weight: 600;
}

.post-content :deep(tr:hover) {
  background-color: #f5f7fa;
}

.post-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 0.5em 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.post-content :deep(hr) {
  margin: 1.5em 0;
  border: none;
  border-top: 1px solid #ebeef5;
}

.post-content :deep(a) {
  color: #409eff;
  text-decoration: none;
}

.post-content :deep(a:hover) {
  text-decoration: underline;
}

.post-content :deep(strong) {
  font-weight: 600;
  color: #2c3e50;
}

.post-content :deep(em) {
  font-style: italic;
  color: #606266;
}
</style>
