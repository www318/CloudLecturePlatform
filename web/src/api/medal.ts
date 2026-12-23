import request from '@/utils/request'

// 勋章API

export function getMyMedals() {
  return request({
    url: '/api/medals/my',
    method: 'get'
  })
}

export function getMyMedalStats() {
  return request({
    url: '/api/medals/my/stats',
    method: 'get'
  })
}

export function getMyMedalsByType(type: string) {
  return request({
    url: `/api/medals/my/type/${type}`,
    method: 'get'
  })
}

export function checkAchievements(data: any) {
  return request({
    url: '/api/medals/check-achievements',
    method: 'post',
    data
  })
}

// 管理员API
export function getAllMedals() {
  return request({
    url: '/api/medals',
    method: 'get'
  })
}

export function getUserMedals(userId: number) {
  return request({
    url: `/api/medals/user/${userId}`,
    method: 'get'
  })
}

export function awardMedal(data: any) {
  return request({
    url: '/api/medals/award',
    method: 'post',
    data
  })
}

export function updateMedal(medalId: number, data: any) {
  return request({
    url: `/api/medals/${medalId}`,
    method: 'put',
    data
  })
}

export function deleteMedal(medalId: number) {
  return request({
    url: `/api/medals/${medalId}`,
    method: 'delete'
  })
}
