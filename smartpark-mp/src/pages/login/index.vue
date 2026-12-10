<template>
  <view class="login-page">
    <view class="card">
      <text class="title">SmartPark 智慧停车</text>
      <text class="sub">登录以使用车位预约、月卡续费与自动缴费</text>

      <input class="input" v-model="username" placeholder="账号（演示: demo）" />
      <input class="input" v-model="password" password placeholder="密码（演示: 123456）" />

      <button class="btn primary" :loading="loading" @click="handleLogin">账号登录</button>
      <button class="btn ghost" @click="handleWxDemoLogin">微信一键快捷登录（演示）</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { request } from '@/utils/request'

const username = ref('demo')
const password = ref('123456')
const loading = ref(false)

async function handleLogin() {
  loading.value = true
  try {
    const res: any = await request({
      url: '/auth/login',
      method: 'POST',
      data: { username: username.value, password: password.value }
    })
    uni.setStorageSync('smartpark_mp_token', res.token)
    uni.setStorageSync('smartpark_mp_user', res.user)
    uni.showToast({ title: '登录成功', icon: 'success' })
    uni.switchTab({ url: '/pages/index/index' })
  } finally {
    loading.value = false
  }
}

async function handleWxDemoLogin() {
  const res: any = await request({
    url: '/auth/wx-login',
    method: 'POST',
    data: { code: 'mp_demo_code' }
  })
  uni.setStorageSync('smartpark_mp_token', res.token)
  uni.setStorageSync('smartpark_mp_user', res.user)
  uni.showToast({ title: '微信快捷登录成功', icon: 'success' })
  uni.switchTab({ url: '/pages/index/index' })
}
</script>

<style scoped>
.login-page { padding: 80rpx 32rpx; }
.card { background: #fff; border-radius: 24rpx; padding: 48rpx 32rpx; }
.title { display: block; font-size: 40rpx; font-weight: 700; color: #111827; }
.sub { display: block; font-size: 24rpx; color: #6b7280; margin: 12rpx 0 40rpx; }
.input { background: #f3f4f6; border-radius: 14rpx; padding: 22rpx 24rpx; margin-bottom: 24rpx; font-size: 28rpx; }
.btn { border-radius: 14rpx; font-size: 30rpx; margin-top: 16rpx; }
.btn.primary { background: #2563eb; color: #fff; }
.btn.ghost { background: #eff6ff; color: #2563eb; }
</style>
