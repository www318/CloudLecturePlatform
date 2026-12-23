<template>
  <div class="post-detail-container">
    <el-button @click="goBack" class="back-btn">
      <el-icon><ArrowLeft /></el-icon> 返回
    </el-button>

    <el-row :gutter="20">
      <el-col :span="16">
        <el-card v-loading="loading">
          <!-- 帖子内容 -->
          <div class="post-header">
            <div class="post-title">
              <el-tag v-if="post.isTop === 1" type="danger">置顶</el-tag>
              <el-tag v-if="post.isEssence === 1" type="warning">精华</el-tag>
              <h1>{{ post.title }}</h1>
            </div>
            <div class="post-info">
              <el-avatar :src="post.userAvatar || defaultAvatar" :size="40">
                {{ post.username?.charAt(0)?.toUpperCase() }}
              </el-avatar>
              <div class="info-text">
                <span class="username">{{ post.username }}</span>
                <el-tag :type="getRoleTagType(post.userRole)" size="small">{{ getRoleName(post.userRole) }}</el-tag>
                <span class="time">{{ formatTime(post.createdAt) }}</span>
                <span v-if="!isOwner && currentUserId" class="follow-count">
                  <span @click="showFollowers" style="cursor:pointer">{{ followerCount }} 粉丝</span>
                  <span @click="showFollowing" style="cursor:pointer; margin-left: 8px;">{{ followingCount }} 关注</span>
                </span>
              </div>
              <el-button 
                v-if="!isOwner && currentUserId && post.userId" 
                :type="isFollowing ? 'info' : 'primary'" 
                size="small" 
                @click="handleFollow"
              >
                {{ isFollowing ? '已关注' : '关注' }}
              </el-button>
              <div class="post-actions" v-if="isOwner || isAdmin">
                <el-button size="small" @click="handleEdit">编辑</el-button>
                <el-button size="small" type="danger" @click="handleDelete">删除</el-button>
              </div>
              <div class="admin-actions" v-if="userRole === 'admin' && !isOwner">
                <el-button size="small" @click="toggleTop">{{ post.isTop === 1 ? '取消置顶' : '置顶' }}</el-button>
                <el-button size="small" @click="toggleEssence">{{ post.isEssence === 1 ? '取消加精' : '加精' }}</el-button>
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

          <!-- 帖子正文 -->
          <div class="post-content" v-html="processedContent" @click="handleContentClick"></div>

          <!-- 点赞按钮 -->
          <div class="action-bar">
            <el-button 
              :type="liked ? 'primary' : 'default'" 
              @click="handleLike"
            >
              <el-icon><Star /></el-icon> {{ liked ? '已赞' : '点赞' }} ({{ post.likeCount }})
            </el-button>
            <el-button @click="showShareDialog = true">
              <el-icon><Share /></el-icon> 分享
            </el-button>
            <el-button type="warning" plain @click="showReportDialog = true">
              <el-icon><Warning /></el-icon> 举报
            </el-button>
          </div>

          <el-divider />

          <!-- 评论区域 -->
          <div class="comments-section">
            <h3>💬 评论 ({{ comments.length }})</h3>

            <!-- 评论输入框 -->
            <div class="comment-input">
              <el-input
                v-model="newComment"
                type="textarea"
                :rows="3"
                placeholder="写下你的评论..."
              />
              
              <div class="comment-upload">
                <el-upload
                  :show-file-list="false"
                  :before-upload="handleCommentImageUpload"
                  accept="image/*"
                >
                  <el-button size="small">
                    <el-icon><Picture /></el-icon>
                    添加图片
                  </el-button>
                </el-upload>
                <span class="upload-tip">图片最大10MB</span>
              </div>

              <div v-if="commentImages.length > 0" class="comment-images-preview">
                <div v-for="(img, index) in commentImages" :key="index" class="preview-item">
                  <img :src="img.url" />
                  <el-button type="danger" size="small" circle @click="removeCommentImage(index)">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </div>
              </div>

              <el-button type="primary" @click="submitComment" :disabled="!newComment.trim() && commentImages.length === 0">
                发表评论
              </el-button>
            </div>

            <!-- 评论列表 -->
            <div class="comment-list">
              <div v-if="comments.length === 0" class="no-comments">
                暂无评论，快来抢沙发吧！
              </div>
              
              <div 
                v-for="(comment, index) in comments" 
                :key="comment.id" 
                class="comment-item"
              >
                <div class="comment-floor" v-if="!comment.parentId">
                  {{ getFloorNumber(index) }}楼
                </div>
                <el-avatar :src="comment.userAvatar || defaultAvatar" :size="36">
                  {{ comment.username?.charAt(0)?.toUpperCase() }}
                </el-avatar>
                <div class="comment-content">
                  <div class="comment-header">
                    <span class="username">{{ comment.username }}</span>
                    <el-tag :type="getRoleTagType(comment.userRole)" size="small">{{ getRoleName(comment.userRole) }}</el-tag>
                    <span v-if="comment.parentId" class="reply-to">
                      回复 <span class="parent-user">@{{ comment.parentUsername }}</span>
                    </span>
                    <span class="time">{{ formatTime(comment.createdAt) }}</span>
                  </div>
                  <div class="comment-text" v-html="processCommentContent(comment.content)" @click="handleContentClick"></div>
                  <div class="comment-actions">
                    <el-button link type="primary" size="small" @click="replyToComment(comment)">回复</el-button>
                    <el-button 
                      link 
                      :type="comment.liked ? 'primary' : 'default'" 
                      size="small" 
                      @click="handleCommentLike(comment)"
                    >
                      赞 ({{ comment.likeCount }})
                    </el-button>
                    <el-button 
                      v-if="comment.userId === currentUserId || userRole === 'admin'" 
                      link 
                      type="danger" 
                      size="small" 
                      @click="deleteComment(comment.id!)"
                    >
                      删除
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧边栏 -->
      <el-col :span="8">
        <el-card shadow="hover">
          <template #header>
            <span>👤 作者信息</span>
          </template>
          <div class="author-info">
            <el-avatar :src="post.userAvatar || defaultAvatar" :size="60">
              {{ authorProfile?.displayName?.charAt(0)?.toUpperCase() || post.username?.charAt(0)?.toUpperCase() }}
            </el-avatar>
            <div class="author-name">{{ authorProfile?.displayName || post.username }}</div>
            <div class="author-account">账号: {{ authorProfile?.username || post.username }}</div>
            <div class="author-tags">
              <el-tag :type="getRoleTagType(post.userRole)">{{ getRoleName(post.userRole) }}</el-tag>
              <el-tag v-if="authorProfile && authorProfile.gender" :type="getGenderTagType(authorProfile.gender)">
                {{ getGenderName(authorProfile.gender) }}
              </el-tag>
            </div>
            <div class="author-stats" v-if="authorProfile">
              <div class="stat-item">
                <span class="stat-value">{{ authorProfile.postCount || 0 }}</span>
                <span class="stat-label">帖子</span>
              </div>
              <div class="stat-item">
                <span class="stat-value">{{ authorProfile.commentCount || 0 }}</span>
                <span class="stat-label">评论</span>
              </div>
              <div class="stat-item">
                <span class="stat-value">{{ authorProfile.totalLikes || 0 }}</span>
                <span class="stat-label">获赞</span>
              </div>
            </div>
            <div class="author-joined" v-if="authorProfile?.createdAt">
              <el-icon><Calendar /></el-icon>
              加入于 {{ authorProfile.createdAt }}
            </div>
          </div>
        </el-card>

        <el-card shadow="hover" class="related-posts">
          <template #header>
            <span>📚 相关帖子</span>
          </template>
          <div class="related-list">
            <div 
              v-for="related in relatedPosts" 
              :key="related.id" 
              class="related-item"
              @click="goToDetail(related.id!)"
            >
              {{ related.title }}
            </div>
            <div v-if="relatedPosts.length === 0" class="no-related">
              暂无相关帖子
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 回复对话框 -->
    <el-dialog v-model="replyDialogVisible" title="回复评论" width="500px">
      <div class="reply-info">
        回复 <span class="parent-user">@{{ replyingTo?.username }}</span>：
      </div>
      <el-input
        v-model="replyContent"
        type="textarea"
        :rows="3"
        placeholder="写下你的回复..."
      />
      <div class="comment-upload">
        <el-upload
          :show-file-list="false"
          :before-upload="handleReplyImageUpload"
          accept="image/*"
        >
          <el-button size="small">
            <el-icon><Picture /></el-icon>
            添加图片
          </el-button>
        </el-upload>
        <span class="upload-tip">图片最大10MB</span>
      </div>
      <div v-if="replyImages.length > 0" class="comment-images-preview">
        <div v-for="(img, index) in replyImages" :key="index" class="preview-item">
          <img :src="img.url" />
          <el-button type="danger" size="small" circle @click="removeReplyImage(index)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="closeReplyDialog">取消</el-button>
        <el-button type="primary" @click="submitReply" :disabled="!replyContent.trim() && replyImages.length === 0">回复</el-button>
      </template>
    </el-dialog>

    <!-- 分享对话框 -->
    <el-dialog v-model="showShareDialog" title="分享帖子" width="400px">
      <div class="share-content">
        <p>分享链接：</p>
        <el-input :model-value="shareUrl" readonly>
          <template #append>
            <el-button @click="copyLink">复制</el-button>
          </template>
        </el-input>
        <p class="share-title">标题：{{ post.title }}</p>
      </div>
    </el-dialog>

    <!-- 举报对话框 -->
    <el-dialog v-model="showReportDialog" title="举报帖子" width="400px">
      <el-form>
        <el-form-item label="举报原因">
          <el-select v-model="reportReason" placeholder="请选择举报原因" style="width: 100%;">
            <el-option value="spam" label="垃圾广告" />
            <el-option value="violence" label="暴力色情" />
            <el-option value="fake" label="虚假信息" />
            <el-option value="harassment" label="骚扰辱骂" />
            <el-option value="other" label="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="详细说明" v-if="reportReason === 'other'">
          <el-input v-model="reportDetail" type="textarea" :rows="3" placeholder="请详细说明举报原因..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showReportDialog = false">取消</el-button>
        <el-button type="primary" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>

    <!-- 图片预览对话框 -->
    <el-dialog v-model="showImagePreview" title="图片预览" width="90%" destroy-on-close>
      <div class="image-preview-container">
        <img :src="previewImageUrl" class="preview-image" @click="showImagePreview = false" />
      </div>
    </el-dialog>

    <!-- 关注/粉丝列表对话框 -->
    <el-dialog v-model="showFollowDialog" :title="followDialogType === 'following' ? '关注列表' : '粉丝列表'" width="400px">
      <div class="follow-list">
        <div v-if="followList.length === 0" class="empty-follow">
          {{ followDialogType === 'following' ? '暂无关注' : '暂无粉丝' }}
        </div>
        <div v-else v-for="user in followList" :key="user.id" class="follow-item" @click="goToUserProfile(user.id)">
          <el-avatar :src="user.avatar || defaultAvatar" :size="40">{{ user.name?.charAt(0) }}</el-avatar>
          <div class="follow-info">
            <div class="follow-name">{{ user.name }}</div>
            <div class="follow-role">{{ user.role === 'student' ? '学生' : user.role === 'teacher' ? '教师' : '管理员' }}</div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, View, ChatDotRound, Star, Share, Warning, Calendar, Picture, Delete } from '@element-plus/icons-vue'
import { marked } from 'marked'
import { 
  getPostById, 
  getPostLikeStatus,
  getCommentsByPostId, 
  createComment, 
  deleteComment as deleteCommentApi,
  togglePostLike,
  toggleCommentLike,
  togglePostTop,
  togglePostEssence,
  deletePost,
  reportPost,
  getPostsByCategory,
  getUserProfile,
  type ForumPost,
  type ForumComment,
  type UserProfile
} from '@/api/forum'
import { getUserId, getRole } from '@/utils/request'
import { followUser, unfollowUser, getFollowStatus, getFollowingList, getFollowerList } from '@/api/follow'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const post = ref<ForumPost>({} as ForumPost)
const comments = ref<ForumComment[]>([])
const relatedPosts = ref<ForumPost[]>([])
const authorProfile = ref<UserProfile | null>(null)
const newComment = ref('')
const liked = ref(false)
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const currentUserId = ref<number>()
const userRole = ref<string>('')

const replyDialogVisible = ref(false)
const replyContent = ref('')
const replyingTo = ref<ForumComment | null>(null)
const commentImages = ref<{ name: string, url: string, size: number, sizeText: string }[]>([])
const replyImages = ref<{ name: string, url: string, size: number, sizeText: string }[]>([])
const MAX_IMAGE_SIZE = 10 * 1024 * 1024 // 10MB

const showShareDialog = ref(false)

// 关注相关
const isFollowing = ref(false)
const followingCount = ref(0)
const followerCount = ref(0)
const showFollowDialog = ref(false)
const followDialogType = ref<'following' | 'followers'>('following')
const followList = ref<any[]>([])

const processedContent = computed(() => {
  if (!post.value.content) return ''
  let content = post.value.content.replace(/__([^_]+)__/g, '<strong>$1</strong>')
  content = content.replace(/!\[([^\]]*)\]\((data:[^)]+)\)/g, '<img src="$2" alt="$1" />')
  return marked(content)
})

function processCommentContent(content: string): string {
  if (!content) return ''
  let processed = content.replace(/__([^_]+)__/g, '<strong>$1</strong>')
  processed = processed.replace(/!\[([^\]]*)\]\((data:[^)]+)\)/g, '<img src="$2" alt="$1" />')
  return marked(processed)
}
const showReportDialog = ref(false)
const reportReason = ref('')
const reportDetail = ref('')

const showImagePreview = ref(false)
const previewImageUrl = ref('')

function openImagePreview(url: string) {
  previewImageUrl.value = url
  showImagePreview.value = true
}

const isOwner = computed(() => {
  return post.value.userId === currentUserId.value
})

const isAdmin = computed(() => {
  return userRole.value === 'admin'
})

const shareUrl = computed(() => {
  return `${window.location.origin}/forum/post/${post.value.id}`
})

function handleContentClick(event: Event) {
  const target = event.target as HTMLElement
  if (target.tagName === 'IMG') {
    const src = target.getAttribute('src')
    if (src) {
      openImagePreview(src)
    }
  }
}

onMounted(async () => {
  currentUserId.value = getUserId()
  userRole.value = getRole() || ''
  await loadPost()
  await loadComments()
})

async function loadPost() {
  loading.value = true
  try {
    const idParam = route.params.id
    const id = Number(idParam)
    
    if (!id || isNaN(id)) {
      console.error('Invalid post ID:', idParam)
      router.push('/forum')
      return
    }
    
    const res = await getPostById(id)
    post.value = res || {} as ForumPost
    
    // 获取点赞状态
    try {
      const likeRes = await getPostLikeStatus(id)
      liked.value = likeRes.liked
    } catch (e) {
      // 未登录时忽略
    }

    // 获取作者详细信息
    if (post.value.userId) {
      try {
        const profileRes = await getUserProfile(post.value.userId)
        console.log('Author profile:', profileRes)
        if (profileRes) {
          authorProfile.value = profileRes as unknown as UserProfile
        }
      } catch (e) {
        console.error('获取作者信息失败', e)
      }
    }

    // 加载关注状态
    await loadFollowStatus()

    // Load related posts
    if (post.value.category) {
      const related = await getPostsByCategory(post.value.category)
      relatedPosts.value = (related || []).filter((p: ForumPost) => p.id !== post.value.id).slice(0, 5)
    }
  } catch (error) {
    console.error('加载帖子失败', error)
    ElMessage.error('帖子不存在')
    router.push('/forum')
  } finally {
    loading.value = false
  }
}

async function loadComments() {
  try {
    const idParam = route.params.id
    const id = Number(idParam)
    
    if (!id || isNaN(id)) {
      return
    }
    
    const res = await getCommentsByPostId(id)
    comments.value = res || []
    
    // 加载每个评论的点赞状态
    for (const comment of comments.value) {
      try {
        const likeRes = await toggleCommentLike(comment.id!)
        comment.liked = likeRes.liked || false
      } catch (e) {
        comment.liked = false
      }
    }
  } catch (error) {
    console.error('加载评论失败', error)
  }
}

function goBack() {
  router.push('/forum')
}

function goToDetail(id: number) {
  router.push(`/forum/post/${id}`)
}

async function handleLike() {
  try {
    const res = await togglePostLike(post.value.id!)
    liked.value = res.liked
    post.value.likeCount = res.likeCount
  } catch (error) {
    ElMessage.warning('请先登录后再点赞')
  }
}

async function handleFollow() {
  if (!currentUserId.value) {
    ElMessage.warning('请先登录')
    return
  }
  
  try {
    if (isFollowing.value) {
      await unfollowUser(post.value.userId!)
      ElMessage.success('取消关注成功')
      isFollowing.value = false
      followerCount.value--
    } else {
      await followUser(post.value.userId!)
      ElMessage.success('关注成功')
      isFollowing.value = true
      followerCount.value++
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function loadFollowStatus() {
  if (!currentUserId.value || !post.value.userId) return
  if (currentUserId.value === post.value.userId) return
  
  try {
    const res = await getFollowStatus(post.value.userId!)
    isFollowing.value = res.following || false
    followingCount.value = res.followingCount || 0
    followerCount.value = res.followerCount || 0
  } catch (error) {
    console.error('加载关注状态失败', error)
  }
}

async function showFollowing() {
  if (!post.value.userId) return
  followDialogType.value = 'following'
  showFollowDialog.value = true
  try {
    const res = await getFollowingList(post.value.userId!)
    followList.value = res || []
  } catch (error) {
    console.error('加载关注列表失败', error)
  }
}

async function showFollowers() {
  if (!post.value.userId) return
  followDialogType.value = 'followers'
  showFollowDialog.value = true
  try {
    const res = await getFollowerList(post.value.userId!)
    followList.value = res || []
  } catch (error) {
    console.error('加载粉丝列表失败', error)
  }
}

function goToUserProfile(userId: number) {
  router.push(`/forum/user/${userId}`)
}

async function submitComment() {
  if (!newComment.value.trim() && commentImages.value.length === 0) return
  
  try {
    let content = newComment.value
    if (commentImages.value.length > 0) {
      const imagesHtml = commentImages.value
        .map(img => `<p><img src="${img.url}" alt="${img.name}" style="max-width: 100%; height: auto;" /></p>`)
        .join('')
      content = content + imagesHtml
    }
    
    await createComment({
      postId: post.value.id!,
      content: content,
      parentId: null
    })
    ElMessage.success('评论成功')
    newComment.value = ''
    commentImages.value = []
    await loadComments()
    post.value.replyCount = (post.value.replyCount || 0) + 1
  } catch (error) {
    ElMessage.error('评论失败')
  }
}

function formatFileSize(bytes: number): string {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

function handleCommentImageUpload(file: File) {
  if (file.size > MAX_IMAGE_SIZE) {
    ElMessage.warning(`图片大小不能超过 ${formatFileSize(MAX_IMAGE_SIZE)}`)
    return false
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    commentImages.value.push({
      name: file.name,
      url: e.target?.result as string,
      size: file.size,
      sizeText: formatFileSize(file.size)
    })
    ElMessage.success('图片已添加')
  }
  reader.readAsDataURL(file)

  return false
}

function removeCommentImage(index: number) {
  commentImages.value.splice(index, 1)
}

function replyToComment(comment: ForumComment) {
  replyingTo.value = comment
  replyContent.value = ''
  replyImages.value = []
  replyDialogVisible.value = true
}

function closeReplyDialog() {
  replyDialogVisible.value = false
  replyImages.value = []
}

async function submitReply() {
  if (!replyContent.value.trim() && replyImages.value.length === 0) return
  
  try {
    let content = replyContent.value
    if (replyImages.value.length > 0) {
      const imagesHtml = replyImages.value
        .map(img => `<p><img src="${img.url}" alt="${img.name}" style="max-width: 100%; height: auto;" /></p>`)
        .join('')
      content = content + imagesHtml
    }
    
    await createComment({
      postId: post.value.id!,
      content: content,
      parentId: replyingTo.value?.id || null
    })
    ElMessage.success('回复成功')
    replyDialogVisible.value = false
    replyContent.value = ''
    replyImages.value = []
    await loadComments()
    post.value.replyCount = (post.value.replyCount || 0) + 1
  } catch (error) {
    ElMessage.error('回复失败')
  }
}

function handleReplyImageUpload(file: File) {
  if (file.size > MAX_IMAGE_SIZE) {
    ElMessage.warning(`图片大小不能超过 ${formatFileSize(MAX_IMAGE_SIZE)}`)
    return false
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    replyImages.value.push({
      name: file.name,
      url: e.target?.result as string,
      size: file.size,
      sizeText: formatFileSize(file.size)
    })
    ElMessage.success('图片已添加')
  }
  reader.readAsDataURL(file)

  return false
}

function removeReplyImage(index: number) {
  replyImages.value.splice(index, 1)
}

async function handleCommentLike(comment: ForumComment) {
  try {
    const res = await toggleCommentLike(comment.id!)
    comment.liked = res.liked || false
    comment.likeCount = res.likeCount || comment.likeCount
  } catch (error) {
    ElMessage.warning('请先登录后再点赞')
  }
}

async function deleteComment(id: number) {
  try {
    await ElMessageBox.confirm('确定删除这条评论吗？', '提示', {
      type: 'warning'
    })
    await deleteCommentApi(id)
    ElMessage.success('删除成功')
    await loadComments()
    post.value.replyCount = Math.max(0, (post.value.replyCount || 1) - 1)
  } catch (error) {
    // 用户取消或删除失败
  }
}

async function handleEdit() {
  router.push(`/forum/edit/${post.value.id}`)
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除这篇帖子吗？', '提示', {
      type: 'warning'
    })
    await deletePost(post.value.id!)
    ElMessage.success('删除成功')
    router.push('/forum')
  } catch (error) {
    // 用户取消或删除失败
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

function copyLink() {
  navigator.clipboard.writeText(shareUrl.value)
  ElMessage.success('链接已复制到剪贴板')
}

async function submitReport() {
  if (!reportReason.value) {
    ElMessage.warning('请选择举报原因')
    return
  }
  try {
    const reason = reportReason.value === 'other' ? reportDetail.value : reportReason.value
    await reportPost(post.value.id!, reason)
    ElMessage.success('举报已提交')
    showReportDialog.value = false
    reportReason.value = ''
    reportDetail.value = ''
  } catch (error) {
    ElMessage.error('举报失败')
  }
}

function getFloorNumber(index: number): number {
  return index + 1
}

function renderContent(content: string): string {
  if (!content) return ''
  try {
    return marked(content)
  } catch (e) {
    return content.replace(/\n/g, '<br>')
  }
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

function getGenderName(gender?: string | null) {
  const names: Record<string, string> = {
    male: '男',
    female: '女',
    other: '其他'
  }
  return names[gender || ''] || gender || ''
}

function getGenderTagType(gender?: string | null) {
  const types: Record<string, string> = {
    male: 'primary',
    female: 'danger',
    other: 'warning'
  }
  return types[gender || ''] || 'info'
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
.post-detail-container {
  padding: 20px;
  max-width: 1100px;
  margin: 0 auto;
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
  gap: 12px;
  margin-bottom: 15px;
  flex-wrap: wrap;
}

.info-text {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}

.username {
  font-weight: bold;
}

.time {
  color: #909399;
  font-size: 13px;
}

.post-actions, .admin-actions {
  display: flex;
  gap: 8px;
}

.post-stats {
  display: flex;
  gap: 20px;
  color: #909399;
  font-size: 14px;
  margin-bottom: 10px;
}

.post-stats span {
  display: flex;
  align-items: center;
  gap: 4px;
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
  word-break: break-word;
}

.post-content :deep(img) {
  max-width: 100%;
  max-height: 500px;
  height: auto;
  border-radius: 4px;
  object-fit: contain;
}

.post-content :deep(p) {
  margin: 10px 0;
  word-break: break-word;
}

.post-content :deep(h1) {
  font-size: 1.8em;
  font-weight: 600;
  margin: 1.2em 0 0.6em;
  padding-bottom: 0.3em;
  border-bottom: 1px solid #ebeef5;
  color: #1a1a1a;
}

.post-content :deep(h2) {
  font-size: 1.5em;
  font-weight: 600;
  margin: 1.2em 0 0.5em;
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

.post-content :deep(ul),
.post-content :deep(ol) {
  margin: 0.8em 0;
  padding-left: 2em;
}

.post-content :deep(li) {
  margin: 0.4em 0;
  line-height: 1.7;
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

.action-bar {
  margin-top: 20px;
  display: flex;
  gap: 10px;
}

.comments-section h3 {
  margin: 0 0 20px 0;
}

.comment-input {
  margin-bottom: 30px;
}

.comment-input .el-input {
  margin-bottom: 10px;
}

.comment-upload {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.upload-tip {
  font-size: 12px;
  color: #909399;
}

.comment-images-preview {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.preview-item {
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 4px;
  overflow: hidden;
}

.preview-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.preview-item .el-button {
  position: absolute;
  top: 4px;
  right: 4px;
  padding: 4px;
}

.comment-list {
  margin-top: 20px;
}

.no-comments {
  text-align: center;
  color: #909399;
  padding: 40px 0;
}

.comment-item {
  display: flex;
  gap: 12px;
  padding: 15px 0;
  border-bottom: 1px solid #eee;
  position: relative;
}

.comment-floor {
  position: absolute;
  top: 15px;
  left: -10px;
  background: #409eff;
  color: white;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 2px;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.reply-to {
  color: #909399;
  font-size: 13px;
}

.parent-user {
  color: #409eff;
}

.time {
  margin-left: auto;
}

.comment-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.comment-text {
  color: #303133;
  line-height: 1.6;
  word-break: break-word;
  overflow-wrap: break-word;
}

.comment-text :deep(img) {
  max-width: 200px;
  max-height: 150px;
  height: auto;
  border-radius: 4px;
  object-fit: contain;
  word-break: keep-all;
  white-space: nowrap;
}

.reply-info {
  margin-bottom: 10px;
  color: #909399;
}

/* 侧边栏样式 */
.author-info {
  text-align: center;
  padding: 20px 0;
}

.author-name {
  font-size: 18px;
  font-weight: bold;
  margin: 10px 0 5px 0;
}

.author-account {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}

.author-tags {
  display: flex;
  justify-content: center;
  gap: 8px;
}

.author-tags {
  display: flex;
  justify-content: center;
  gap: 8px;
  margin-top: 8px;
}

.author-stats {
  display: flex;
  justify-content: space-around;
  margin: 15px 0;
  padding: 10px 0;
  border-top: 1px solid #eee;
  border-bottom: 1px solid #eee;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-value {
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
}

.stat-label {
  font-size: 12px;
  color: #909399;
}

.author-joined {
  margin-top: 10px;
  font-size: 13px;
  color: #909399;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
}

.related-posts {
  margin-top: 20px;
}

.related-list {
  max-height: 300px;
  overflow-y: auto;
}

.related-item {
  padding: 10px 0;
  border-bottom: 1px solid #eee;
  cursor: pointer;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-item:hover {
  color: #409eff;
}

.no-related {
  text-align: center;
  color: #909399;
  padding: 20px 0;
}

.share-content p {
  margin: 10px 0;
}

.share-title {
  font-weight: bold;
}

.image-preview-container {
  display: flex;
  justify-content: center;
  align-items: center;
  background: #000;
  min-height: 400px;
}

.preview-image {
  max-width: 100%;
  max-height: 80vh;
  object-fit: contain;
  cursor: pointer;
}

.follow-count {
  font-size: 13px;
  color: #909399;
  margin-left: 10px;
}

.follow-count span:hover {
  color: #409eff;
}

.follow-list {
  max-height: 400px;
  overflow-y: auto;
}

.empty-follow {
  text-align: center;
  color: #909399;
  padding: 30px 0;
}

.follow-item {
  display: flex;
  align-items: center;
  padding: 12px;
  border-bottom: 1px solid #eee;
  cursor: pointer;
  transition: background 0.2s;
}

.follow-item:hover {
  background: #f5f7fa;
}

.follow-info {
  margin-left: 12px;
  flex: 1;
}

.follow-name {
  font-weight: 500;
  font-size: 14px;
}

.follow-role {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
</style>
