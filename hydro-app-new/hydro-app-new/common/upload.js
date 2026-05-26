// 文件上传工具
import { BASE } from '@/common/request.js'

// 上传单张图片到服务器
export function uploadPhoto(tempFilePath) {
  return new Promise((resolve) => {
    const token = uni.getStorageSync('token')
    uni.uploadFile({
      url: BASE + '/file/upload',
      filePath: tempFilePath,
      name: 'file',
      header: token ? { 'Authorization': 'Bearer ' + token } : {},
      success: (res) => {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200 && data.data) {
            resolve({ ok: true, url: data.data })
          } else {
            resolve({ ok: false, url: tempFilePath })
          }
        } catch {
          resolve({ ok: false, url: tempFilePath })
        }
      },
      fail: () => {
        resolve({ ok: false, url: tempFilePath })
      }
    })
  })
}

// 选一张照片（带方形裁剪）
export function takePhoto() {
  return new Promise((resolve) => {
    uni.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['camera', 'album'],
      crop: { width: 300, height: 300, resize: true },
      success: (res) => resolve(res.tempFilePaths[0]),
      fail: () => resolve(null)
    })
  })
}
