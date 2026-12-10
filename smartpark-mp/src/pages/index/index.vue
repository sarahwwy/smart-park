<template>
  <view class="page">
    <view class="hero">
      <view class="hero-top">
        <view>
          <text class="hero-title">您好，{{ nickname }}</text>
          <text class="hero-sub">智慧停车，畅行无忧</text>
        </view>
        <text v-if="!isLoggedIn" class="login-link" @click="go('/pages/login/index')">去登录</text>
      </view>

      <view class="timer-card" v-if="currentParking">
        <text class="timer-label">{{ currentParking.plateNumber }} · {{ currentParking.lotName }}</text>
        <text class="timer-value">{{ formattedDuration }}</text>
      </view>
      <view class="timer-card empty" v-else>
        <text class="timer-label">当前无在停车辆，点击下方预约车位或导航入场</text>
      </view>
    </view>

    <view class="grid-actions">
      <view class="action-item" @click="go('/pages/order/index', true)"><text class="action-title">停车缴费</text></view>
      <view class="action-item" @click="go('/pages/reserve/index')"><text class="action-title">车位预约</text></view>
      <view class="action-item" @click="go('/pages/parking/find-car')"><text class="action-title">反向寻车</text></view>
      <view class="action-item" @click="go('/pages/member/monthly-card')"><text class="action-title">月卡续费</text></view>
      <view class="action-item" @click="go('/pages/member/coupon')"><text class="action-title">优惠券</text></view>
    </view>

    <view class="section" v-if="latestNotice">
      <view class="notice-card">
        <text class="notice-title">{{ latestNotice.title }}</text>
        <text class="notice-content">{{ latestNotice.content }}</text>
      </view>
    </view>

    <view class="section">
      <text class="section-title">附近停车场</text>
      <view class="lot-card" v-for="lot in lots" :key="lot.id" @click="go(`/pages/lot/detail?id=${lot.id}`)">
        <view class="lot-top">
          <text class="lot-name">{{ lot.name }}</text>
          <text class="lot-dist">{{ lot.distanceKm }} km</text>
        </view>
        <text class="lot-addr">{{ lot.address }}</text>
        <view class="lot-bottom">
          <text class="lot-price">¥{{ lot.hourlyPrice }}/小时（免费{{ lot.freeMinutes }}分钟）</text>
          <text class="lot-free">剩余 {{ lot.availableSpaces }} 位</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const lots = ref<any[]>([])
const currentParking = ref<any>(null)
const latestNotice = ref<any>(null)
const nowMs = ref(Date.now())
let timer: any = null

const isLoggedIn = computed(() => Boolean(uni.getStorageSync('smartpark_mp_token')))
const nickname = computed(() => uni.getStorageSync('smartpark_mp_user')?.nickname || '车主朋友')

const formattedDuration = computed(() => {
  if (!currentParking.value?.entryTime) return '00:00:00'
  const start = new Date(currentParking.value.entryTime).getTime()
  const sec = Math.max(0, Math.floor((nowMs.value - start) / 1000))
  const days = Math.floor(sec / 86400)
  const h = String(Math.floor((sec % 86400) / 3600)).padStart(2, '0')
  const m = String(Math.floor((sec % 3600) / 60)).padStart(2, '0')
  const s = String(sec % 60).padStart(2, '0')
  return days > 0 ? `${days}天 ${h}:${m}:${s}` : `${h}:${m}:${s}`
})

async function loadNearby(lng = 116.458564, lat = 39.909652) {
  lots.value = (await request({
    url: `/mp/lots/nearby?lng=${lng}&lat=${lat}`,
    method: 'GET'
  })) as any
}

async function loadUserContext() {
  if (!isLoggedIn.value) {
    currentParking.value = null
    latestNotice.value = null
    return
  }
  try {
    currentParking.value = await request({ url: '/mp/parking/current', method: 'GET' })
    const notices: any = await request({ url: '/mp/notifications', method: 'GET' })
    latestNotice.value = Array.isArray(notices) && notices.length > 0 ? notices[0] : null
  } catch {
    // ignore unauthenticated fallback
  }
}

onShow(() => {
  uni.getLocation({
    type: 'gcj02',
    success: (pos) => loadNearby(pos.longitude, pos.latitude),
    fail: () => loadNearby()
  })
  loadUserContext()
  if (!timer) {
    timer = setInterval(() => {
      nowMs.value = Date.now()
    }, 1000)
  }
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

function go(url: string, isTab = false) {
  if (isTab) {
    uni.switchTab({ url })
  } else {
    uni.navigateTo({ url })
  }
}
</script>

<style scoped>
.page { padding-bottom: 40rpx; }
.hero { background: linear-gradient(135deg, #2563eb, #3b82f6); color: #fff; padding: 40rpx 32rpx 48rpx; border-bottom-left-radius: 32rpx; border-bottom-right-radius: 32rpx; }
.hero-top { display: flex; justify-content: space-between; align-items: center; }
.hero-title { display: block; font-size: 38rpx; font-weight: 700; }
.hero-sub { display: block; font-size: 24rpx; opacity: 0.9; margin-top: 6rpx; }
.login-link { font-size: 26rpx; background: rgba(255, 255, 255, 0.2); padding: 10rpx 24rpx; border-radius: 999rpx; }
.timer-card { margin-top: 28rpx; background: rgba(255, 255, 255, 0.16); border-radius: 20rpx; padding: 24rpx; }
.timer-label { display: block; font-size: 24rpx; opacity: 0.92; }
.timer-value { display: block; font-size: 48rpx; font-weight: 700; margin-top: 8rpx; }
.grid-actions { display: flex; justify-content: space-between; margin: -20rpx 24rpx 24rpx; background: #fff; border-radius: 20rpx; padding: 28rpx 16rpx; }
.action-item { flex: 1; text-align: center; }
.action-title { font-size: 26rpx; color: #1f2937; font-weight: 600; }
.section { padding: 0 24rpx; margin-bottom: 24rpx; }
.notice-card { background: #fff; border-radius: 18rpx; padding: 22rpx 24rpx; border-left: 8rpx solid #7c3aed; }
.notice-title { display: block; font-size: 28rpx; font-weight: 700; margin-bottom: 6rpx; }
.notice-content { font-size: 24rpx; color: #6b7280; }
.section-title { display: block; font-size: 32rpx; font-weight: 700; margin-bottom: 18rpx; }
.lot-card { background: #fff; border-radius: 20rpx; padding: 24rpx; margin-bottom: 18rpx; }
.lot-top { display: flex; justify-content: space-between; align-items: center; }
.lot-name { font-size: 30rpx; font-weight: 700; }
.lot-dist { font-size: 22rpx; color: #64748b; background: #f1f5f9; padding: 4rpx 12rpx; border-radius: 8rpx; }
.lot-addr { display: block; font-size: 24rpx; color: #6b7280; margin: 10rpx 0 14rpx; }
.lot-bottom { display: flex; justify-content: space-between; align-items: center; }
.lot-price { font-size: 26rpx; color: #2563eb; font-weight: 600; }
.lot-free { font-size: 24rpx; color: #dc2626; background: #fef2f2; padding: 4rpx 14rpx; border-radius: 8rpx; }
</style>
