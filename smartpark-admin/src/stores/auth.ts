import { defineStore } from 'pinia'
import { ref } from 'vue'
import request from '@/utils/request'

export interface AdminUser {
  id: number
  username: string
  nickname: string
  role: string
}

export const useAuthStore = defineStore('adminAuth', () => {
  const token = ref<string>(localStorage.getItem('smartpark_admin_token') || '')
  const user = ref<AdminUser | null>(
    JSON.parse(localStorage.getItem('smartpark_admin_user') || 'null')
  )

  async function login(username: string, password: string) {
    const res: any = await request.post('/auth/login', { username, password })
    if (res.user?.role !== 'ADMIN') {
      throw new Error('该账号不是管理员，无法登录管理后台')
    }
    token.value = res.token
    user.value = res.user
    localStorage.setItem('smartpark_admin_token', res.token)
    localStorage.setItem('smartpark_admin_user', JSON.stringify(res.user))
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('smartpark_admin_token')
    localStorage.removeItem('smartpark_admin_user')
  }

  return { token, user, login, logout }
})
