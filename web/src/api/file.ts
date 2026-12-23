import request from '../utils/request'

/**
 * 上传文件
 * @param file 文件对象
 * @param type 文件类型（homework, assignment等）
 */
export function uploadFile(file: File, type: string = 'homework') {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', type)

  return request({
    url: '/files/upload',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 下载文件
 * @param type 文件类型
 * @param filename 文件名
 */
export function downloadFile(type: string, filename: string) {
  return request({
    url: `/files/download/${type}/${filename}`,
    method: 'get',
    responseType: 'blob'
  })
}

/**
 * 删除文件
 * @param type 文件类型
 * @param filename 文件名
 */
export function deleteFile(type: string, filename: string) {
  return request({
    url: `/files/delete/${type}/${filename}`,
    method: 'delete'
  })
}
