import request from '../utils/request'

export interface User {
  id: number
  name: string
  role: string
  avatar?: string
  level?: number
  remark?: string
  groupName?: string
  username?: string
}

export interface FriendRequest {
  id: number
  fromUser: User
  message: string
  createdAt: string
}

export interface Friendship {
  id: number
  userId: number
  friendId: number
  status: 'pending' | 'accepted' | 'rejected'
  remark?: string
  createdAt: string
}

export function getFriends() {
  return request.get<{ list: User[]; total: number }>('/friendships')
}

export function searchUsers(keyword?: string) {
  return request.get<User[]>('/friendships/search', { params: { keyword } })
}

export function sendFriendRequest(userId: number, remark?: string) {
  return request.post('/friendships', { friendId: userId, remark })
}

export function getPendingRequests() {
  return request.get<{ list: any[]; total: number }>('/friendships/pending')
}

export function getSentRequests() {
  return request.get<{ list: any[]; total: number }>('/friendships/sent')
}

export function acceptRequest(requestId: number) {
  return request.put<{ message: string }>(`/friendships/${requestId}/accept`)
}

export function rejectRequest(requestId: number) {
  return request.put<{ message: string }>(`/friendships/${requestId}/reject`)
}

export function deleteFriend(friendId: number) {
  return request.delete<{ message: string }>(`/friendships/${friendId}`)
}
