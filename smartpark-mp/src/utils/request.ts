const BASE_URL = '/api'

export interface ApiResult<T = any> {
  code: number
  message: string
  data: T
}

export function request<T = any>(options: UniApp.RequestOptions): Promise<T> {
  const token = uni.getStorageSync('smartpark_mp_token')
  return new Promise((resolve, reject) => {
    uni.request({
      ...options,
      url: options.url.startsWith('http') ? options.url : `${BASE_URL}${options.url}`,
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.header || {})
      },
      success: (res) => {
        const body = res.data as ApiResult<T>
        if (body && typeof body.code === 'number' && body.code !== 200) {
          uni.showToast({ title: body.message || '请求失败', icon: 'none' })
          reject(new Error(body.message || 'Request failed'))
          return
        }
        resolve((body?.data ?? body) as T)
      },
      fail: (err) => {
        uni.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
        reject(err)
      }
    })
  })
}
