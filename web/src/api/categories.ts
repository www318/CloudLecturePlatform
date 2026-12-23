import request from '../utils/request'

export function getCategories() {
  return request({
    url: '/categories',
    method: 'get'
  })
}

export function getCategoryById(id: number) {
  return request({
    url: `/categories/${id}`,
    method: 'get'
  })
}

export function createCategory(data: { parentId?: number; label: string; sort?: number }) {
  return request({
    url: '/categories',
    method: 'post',
    data
  })
}

export function updateCategory(id: number, data: { label?: string; sort?: number }) {
  return request({
    url: `/categories/${id}`,
    method: 'put',
    data
  })
}

export function deleteCategory(id: number) {
  return request({
    url: `/categories/${id}`,
    method: 'delete'
  })
}
