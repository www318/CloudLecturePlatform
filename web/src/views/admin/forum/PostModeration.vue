<template>
  <div class="pending-posts">
    <div class="page-header">
      <h2 class="page-title">帖子审核</h2>
      <div class="header-right">
        <el-badge :value="pendingCount" :hidden="pendingCount === 0" type="danger">
          <el-button @click="refreshList">刷新</el-button>
        </el-badge>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="admin-tabs">
      <el-tab-pane label="待审核" name="pending">
        <el-card shadow="never" v-loading="loading">
          <div v-if="pendingPosts.length === 0 && !loading" class="empty-state">
            <el-icon :size="64" color="#909399"><CircleCheck /></el-icon>
            <p>暂无待审核帖子</p>
          </div>

          <div v-else class="post-list">
            <div v-for="post in pendingPosts" :key="post.id" class="post-item">
              <div class="post-main">
                <div class="post-info">
                  <div class="post-title">{{ post.title }}</div>
                  <div class="post-meta">
                    <el-tag size="small" :type="getRoleTagType(post.userRole)">{{ getRoleName(post.userRole) }}</el-tag>
                    <span class="author">作者: {{ post.username }}</span>
                    <span class="category" v-if="post.category">{{ post.category }}</span>
                    <span class="time">发布时间: {{ formatTime(post.createdAt) }}</span>
                  </div>
                  <div class="post-preview" v-html="getContentPreview(post.content)"></div>
                </div>
              </div>

              <div class="post-actions">
                <el-button type="primary" size="small" @click="viewPost(post)">
                  <el-icon><View /></el-icon> 查看
                </el-button>
                <el-button type="success" size="small" @click="handleApprove(post)">
                  <el-icon><Check /></el-icon> 通过
                </el-button>
                <el-button type="danger" size="small" @click="showRejectDialog(post)">
                  <el-icon><Close /></el-icon> 拒绝
                </el-button>
              </div>
            </div>
          </div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="全部帖子" name="all">
        <el-card shadow="never" v-loading="loading">
          <el-table :data="allPosts" style="width: 100%" @row-click="viewPost">
            <el-table-column prop="id" label="ID" width="60" />
            <el-table-column prop="title" label="标题" min-width="200">
              <template #default="{ row }">
                <span class="post-title-link">{{ row.title }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="username" label="作者" width="100" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusTagType(row.status)">{{ getStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="isTop" label="置顶" width="60">
              <template #default="{ row }">
                <el-tag v-if="row.isTop === 1" type="danger" size="small">置顶</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="isEssence" label="精华" width="60">
              <template #default="{ row }">
                <el-tag v-if="row.isEssence === 1" type="warning" size="small">精华</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="发布时间" width="160">
              <template #default="{ row }">
                {{ formatTime(row.createdAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === 'pending'" type="success" size="small" @click.stop="handleApprove(row)">通过</el-button>
                <el-button v-if="row.status === 'pending'" type="danger" size="small" @click.stop="showRejectDialog(row)">拒绝</el-button>
                <el-button v-if="row.status === 'approved'" type="warning" size="small" @click.stop="toggleTop(row)">
                  {{ row.isTop === 1 ? '取消置顶' : '置顶' }}
                </el-button>
                <el-button v-if="row.status === 'approved'" type="info" size="small" @click.stop="toggleEssence(row)">
                  {{ row.isEssence === 1 ? '取消加精' : '加精' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="rejectDialogVisible" title="拒绝帖子" width="400px">
      <el-form>
        <el-form-item label="拒绝原因">
          <el-input v-model="rejectReason" type="textarea" :rows="4" placeholder="请输入拒绝原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject">确定拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheck, View, Check, Close } from '@element-plus/icons-vue'
import { getPendingPosts, getAllPostsForAdmin, approvePost, rejectPost, togglePostTop, togglePostEssence, type ForumPost } from '@/api/forum'
import { marked } from 'marked'

const router = useRouter()

const loading = ref(false)
const activeTab = ref('pending')
const pendingPosts = ref<ForumPost[]>([])
const allPosts = ref<ForumPost[]>([])
const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const currentPost = ref<ForumPost | null>(null)

const pendingCount = computed(() => pendingPosts.value.length)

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
    default: return '学生'
  }
}

function getStatusTagType(status: string | undefined) {
  switch (status) {
    case 'approved': return 'success'
    case 'pending': return 'warning'
    case 'rejected': return 'danger'
    default: return 'info'
  }
}

function getStatusText(status: string | undefined) {
  switch (status) {
    case 'approved': return '已通过'
    case 'pending': return '待审核'
    case 'rejected': return '已拒绝'
    default: return status
  }
}

function getContentPreview(content: string | undefined) {
  if (!content) return ''
  const plainText = content.replace(/[#*`\[\]()]/g, '').substring(0, 150)
  return plainText + (content.length > 150 ? '...' : '')
}

async function refreshList() {
  loading.value = true
  try {
    const [pendingRes, allRes] = await Promise.all([
      getPendingPosts(),
      getAllPostsForAdmin()
    ])
    pendingPosts.value = pendingRes || []
    allPosts.value = allRes || []
  } catch (error) {
    console.error('Failed to load posts:', error)
  } finally {
    loading.value = false
  }
}

function viewPost(post: ForumPost) {
  router.push(`/admin/forum/post/${post.id}`)
}

async function handleApprove(post: ForumPost) {
  try {
    await approvePost(post.id!)
    ElMessage.success('帖子已通过审核')
    refreshList()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

function showRejectDialog(post: ForumPost) {
  currentPost.value = post
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

async function confirmReject() {
  if (!currentPost.value) return
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  try {
    await rejectPost(currentPost.value.id!, rejectReason.value)
    ElMessage.success('帖子已拒绝')
    rejectDialogVisible.value = false
    refreshList()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function toggleTop(post: ForumPost) {
  try {
    await togglePostTop(post.id!)
    ElMessage.success(post.isTop === 1 ? '已取消置顶' : '已置顶')
    refreshList()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function toggleEssence(post: ForumPost) {
  try {
    await togglePostEssence(post.id!)
    ElMessage.success(post.isEssence === 1 ? '已取消加精' : '已加精')
    refreshList()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

onMounted(() => {
  refreshList()
})
</script>

<style scoped>
.pending-posts {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 20px;
}

.empty-state {
  text-align: center;
  padding: 60px 0;
  color: #909399;
}

.empty-state p {
  margin-top: 16px;
  font-size: 16px;
}

.post-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.post-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  transition: all 0.3s;
}

.post-item:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.post-main {
  flex: 1;
}

.post-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
  color: #303133;
}

.post-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 13px;
  color: #909399;
}

.post-preview {
  font-size: 13px;
  color: #606266;
  max-height: 60px;
  overflow: hidden;
}

.post-actions {
  display: flex;
  gap: 8px;
}

.post-title-link {
  cursor: pointer;
  color: #409eff;
}

.post-title-link:hover {
  text-decoration: underline;
}

.admin-tabs {
  margin-top: 20px;
}
</style>
