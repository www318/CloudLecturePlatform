import request from '@/utils/request'

// 设备管理API

export function getMyDevices() {
  return request({
    url: '/api/devices/my',
    method: 'get'
  })
}

export function getMyDeviceStats() {
  return request({
    url: '/api/devices/my/stats',
    method: 'get'
  })
}

export function registerDevice(deviceName: string) {
  return request({
    url: '/api/devices/register',
    method: 'post',
    data: { deviceName }
  })
}

export function updateDeviceActivity(deviceId: number) {
  return request({
    url: `/api/devices/${deviceId}/heartbeat`,
    method: 'post'
  })
}

export function removeDevice(deviceId: number) {
  return request({
    url: `/api/devices/${deviceId}`,
    method: 'delete'
  })
}

export function removeAllDevices() {
  return request({
    url: '/api/devices/all',
    method: 'delete'
  })
}

// 管理员API
export function getUserDevices(userId: number) {
  return request({
    url: `/api/devices/user/${userId}`,
    method: 'get'
  })
}

export function getAllDevices() {
  return request({
    url: '/api/devices/all',
    method: 'get'
  })
}

export function deleteDevice(deviceId: number) {
  return request({
    url: `/api/devices/${deviceId}`,
    method: 'delete'
  })
}
