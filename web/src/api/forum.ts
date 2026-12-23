import request from '../utils/request'

export function convertFileToMarkdown(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<string>('/forum/posts/convert', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

export interface ForumPost {
  id?: number
  userId: number
  title: string
  content: string
  category?: string
  tags?: string
  viewCount?: number
  likeCount?: number
  replyCount?: number
  status?: string
  isTop?: number
  isEssence?: number
  createdAt?: string
  updatedAt?: string
  username?: string
  userAvatar?: string
  userRole?: string
  reviewTime?: string
  reviewerId?: number
  rejectReason?: string
}

export interface ForumComment {
  id?: number
  postId: number
  userId: number
  parentId?: number | null
  content: string
  likeCount?: number
  status?: string
  createdAt?: string
  updatedAt?: string
  username?: string
  userAvatar?: string
  userRole?: string
  parentUsername?: string
}

export interface LikeStatus {
  liked: boolean
  likeCount: number
}

export function getPosts() {
  return request.get<ApiResponse<ForumPost[]>>('/forum/posts')
}

export function getPostsByCategory(category: string) {
  return request.get<ApiResponse<ForumPost[]>>(`/forum/posts/category/${category}`)
}

export function getPostsByUserId(userId: number) {
  return request.get<ApiResponse<ForumPost[]>>(`/forum/posts/user/${userId}`)
}

export function getTopPosts() {
  return request.get<ApiResponse<ForumPost[]>>('/forum/posts/top')
}

export function getPostById(id: number) {
  return request.get<ApiResponse<ForumPost>>(`/forum/posts/${id}`)
}

export function createPost(data: Partial<ForumPost>) {
  return request.post<ApiResponse<ForumPost>>('/forum/posts', data)
}

export function updatePost(id: number, data: Partial<ForumPost>) {
  return request.put<ApiResponse<ForumPost>>(`/forum/posts/${id}`, data)
}

export function deletePost(id: number) {
  return request.delete<ApiResponse<void>>(`/forum/posts/${id}`)
}

export function togglePostTop(id: number) {
  return request.put<ApiResponse<ForumPost>>(`/forum/posts/${id}/top`, {})
}

export function togglePostEssence(id: number) {
  return request.put<ApiResponse<ForumPost>>(`/forum/posts/${id}/essence`, {})
}

export function getPostLikeStatus(id: number) {
  return request.get<ApiResponse<LikeStatus>>(`/forum/posts/${id}/like`)
}

export function togglePostLike(id: number) {
  return request.post<ApiResponse<LikeStatus>>(`/forum/posts/${id}/like`, {})
}

export function getCommentsByPostId(postId: number) {
  return request.get<ApiResponse<ForumComment[]>>(`/forum/comments/post/${postId}`)
}

export function getCommentsByUserId(userId: number) {
  return request.get<ApiResponse<ForumComment[]>>(`/forum/comments/user/${userId}`)
}

export function getCommentById(id: number) {
  return request.get<ApiResponse<ForumComment>>(`/forum/comments/${id}`)
}

export function createComment(data: Partial<ForumComment>) {
  return request.post<ApiResponse<ForumComment>>('/forum/comments', data)
}

export function updateComment(id: number, data: Partial<ForumComment>) {
  return request.put<ApiResponse<ForumComment>>(`/forum/comments/${id}`, data)
}

export function deleteComment(id: number) {
  return request.delete<ApiResponse<void>>(`/forum/comments/${id}`)
}

export function getCommentLikeStatus(id: number) {
  return request.get<ApiResponse<LikeStatus>>(`/forum/comments/${id}/like`)
}

export function toggleCommentLike(id: number) {
  return request.post<ApiResponse<LikeStatus>>(`/forum/comments/${id}/like`, {})
}

export function searchPosts(keyword: string) {
  return request.get<ApiResponse<ForumPost[]>>(`/forum/search?keyword=${encodeURIComponent(keyword)}`)
}

export interface ForumPostSearchResult extends ForumPost {
  highlight?: {
    title?: string[]
    content?: string[]
  }
}

export function searchPostsWithHighlight(keyword: string) {
  return request.get<ApiResponse<ForumPostSearchResult[]>>(`/forum/search?keyword=${encodeURIComponent(keyword)}`)
}

export function getHotPosts(limit: number = 10) {
  return request.get<ApiResponse<ForumPost[]>>(`/forum/posts/hot?limit=${limit}`)
}

export function getLatestPosts(limit: number = 10) {
  return request.get<ApiResponse<ForumPost[]>>(`/forum/posts/latest?limit=${limit}`)
}

export interface UserProfile {
  userId: number
  username: string
  displayName: string
  role: string
  gender: string | null
  createdAt: string
  postCount: number
  commentCount: number
  totalLikes: number
  posts: ForumPost[]
  recentComments: ForumComment[]
}

export function getUserProfile(userId: number) {
  return request.get<ApiResponse<UserProfile>>(`/forum/user/${userId}/profile`)
}

export function reportPost(id: number, reason: string) {
  return request.post<ApiResponse<void>>(`/forum/posts/${id}/report`, { reason })
}

export function reportComment(id: number, reason: string) {
  return request.post<ApiResponse<void>>(`/forum/comments/${id}/report`, { reason })
}

export interface ForumStats {
  totalPosts: number
  totalComments: number
  totalUsers: number
}

export function getForumStats() {
  return request.get<ApiResponse<ForumStats>>('/forum/stats')
}

export function getPendingPosts() {
  return request.get<ApiResponse<ForumPost[]>>('/forum/admin/pending-posts')
}

export function getAllPostsForAdmin() {
  return request.get<ApiResponse<ForumPost[]>>('/forum/admin/all-posts')
}

export function approvePost(id: number) {
  return request.post<ApiResponse<ForumPost>>(`/forum/admin/posts/${id}/approve`, {})
}

export function rejectPost(id: number, reason: string) {
  return request.post<ApiResponse<ForumPost>>(`/forum/admin/posts/${id}/reject`, { reason })
}
