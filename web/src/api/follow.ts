import request from '../utils/request'

export interface FollowStatus {
  following: boolean
  follower: boolean
  followingCount: number
  followerCount: number
}

export function followUser(userId: number) {
  return request.post<any>(`/forum/follow/${userId}`)
}

export function unfollowUser(userId: number) {
  return request.delete<any>(`/forum/follow/${userId}`)
}

export function getFollowStatus(userId: number) {
  return request.get<any>(`/forum/follow/status/${userId}`)
}

export function getFollowingList(userId: number) {
  return request.get<any[]>(`/forum/follow/following/${userId}`)
}

export function getFollowerList(userId: number) {
  return request.get<any[]>(`/forum/follow/followers/${userId}`)
}
