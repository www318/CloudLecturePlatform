<template>
  <div class="my-posts">
    <div class="page-header">
      <h2 class="page-title">我的帖子</h2>
      <el-button type="primary" @click="goToCreate">发布新帖</el-button>
    </div>

    <el-card shadow="never" v-loading="loading">
      <div v-if="myPosts.length === 0 && !loading" class="empty-state">
        <el-icon :size="64" color="#909399"><Document /></el-icon>
        <p>您还没有发布过帖子</p>
        <el-button type="primary" @click="goToCreate">发布第一篇帖子</el-button>
      </div>

      <el-table v-else :data="myPosts" style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="标题" min-width="200">
          <template #default="{ row }">
            <span class="post-title-link" @click="goToDetail(row)">{{ row.title }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">
            {{ getCategoryName(row.category) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status)">{{ getStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览" width="70" />
        <el-table-column prop="likeCount" label="点赞" width="70" />
        <el-table-column prop="replyCount" label="评论" width="70" />
        <el-table-column prop="createdAt" label="发布时间" width="160">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="editPost(row)">编辑</el-button>
            <el-button type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document } from '@element-plus/icons-vue'
import { getPostsByUserId, deletePost, type ForumPost } from '@/api/forum'

const router = useRouter()

const loading = ref(false)
const myPosts = ref<ForumPost[]>([])

function getCurrentUserId(): number | null {
  const userStr = localStorage.getItem('auth_user')
  if (userStr) {
    try {
      const user = JSON.parse(userStr)
      return user.id || null
    } catch {
      return null
    }
  }
  return null
}

function formatTime(time: string | undefined) {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

function getCategoryName(category: string | undefined) {
  const map: Record<string, string> = {
    general: '综合',
    question: '提问',
    share: '分享',
    note: '笔记'
  }
  return map[category || ''] || category || '-'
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

async function loadMyPosts() {
  const userId = getCurrentUserId()
  if (!userId) {
    ElMessage.error('请先登录')
    return
  }

  loading.value = true
  try {
    const res = await getPostsByUserId(userId)
    myPosts.value = res || []
  } catch (error) {
    console.error('Failed to load posts:', error)
  } finally {
    loading.value = false
  }
}

function goToCreate() {
  router.push('/forum/create')
}

function goToDetail(post: ForumPost) {
  window.open(`#/forum/post/${post.id}`, '_blank')
}

function editPost(post: ForumPost) {
  router.push(`/forum/edit/${post.id}`)
}

async function handleDelete(post: ForumPost) {
  try {
    await ElMessageBox.confirm(
      `确定要删除帖子"${post.title}"吗？`,
      '删除确认',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    
    await deletePost(post.id!)
    ElMessage.success('删除成功')
    loadMyPosts()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadMyPosts()
})
</script>

<style scoped>
.my-posts {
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
  margin: 16px 0;
  font-size: 16px;
}

.post-title-link {
  cursor: pointer;
  color: #409eff;
}

.post-title-link:hover {
  text-decoration: underline;
}
</style>
