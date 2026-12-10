<template>
  <view class="page">
    <view class="tabs">
      <text :class="['tab', tab === 'available' ? 'active' : '']" @click="tab = 'available'">待领取</text>
      <text :class="['tab', tab === 'mine' ? 'active' : '']" @click="tab = 'mine'">已领取</text>
    </view>

    <view v-if="tab === 'available'">
      <view class="coupon-card" v-for="c in available" :key="c.id">
        <view class="left">
          <text class="val">{{ formatBadge(c.couponType, c.discountValue) }}</text>
          <text class="min">满{{ c.minAmount }}元可用</text>
        </view>
        <view class="right">
          <text class="name">{{ c.name }}</text>
          <text class="meta">剩余 {{ c.remainCount }} 张 · 有效期至 {{ c.validEnd }}</text>
          <button size="mini" type="primary" @click="claim(c.id)">立即领取</button>
        </view>
      </view>
    </view>

    <view v-else>
      <view class="coupon-card" v-for="uc in mine" :key="uc.id">
        <view class="left">
          <text class="val">{{ formatBadge(uc.couponType, uc.discountValue) }}</text>
          <text class="min">满{{ uc.minAmount }}元可用</text>
        </view>
        <view class="right">
          <text class="name">{{ uc.name }}</text>
          <text class="meta">状态：{{ uc.status === 'UNUSED' ? '未使用' : '已使用' }} · 至 {{ uc.validEnd }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const tab = ref<'available' | 'mine'>('available')
const available = ref<any[]>([])
const mine = ref<any[]>([])

function formatBadge(type: string, val: number) {
  if (type === 'FREE') return '免单'
  if (type === 'DISCOUNT') return `${Number((Number(val) * 10).toFixed(1))}折`
  return `¥${val}`
}

async function loadData() {
  available.value = (await request({ url: '/mp/coupons/available', method: 'GET' })) as any
  if (uni.getStorageSync('smartpark_mp_token')) {
    mine.value = (await request({ url: '/mp/coupons/mine', method: 'GET' })) as any
  }
}

async function claim(couponId: number) {
  await request({ url: `/mp/coupons/${couponId}/claim`, method: 'POST' })
  uni.showToast({ title: '领取成功', icon: 'success' })
  loadData()
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 24rpx; }
.tabs { display: flex; background: #fff; border-radius: 16rpx; padding: 8rpx; margin-bottom: 20rpx; }
.tab { flex: 1; text-align: center; padding: 14rpx 0; border-radius: 12rpx; font-size: 28rpx; color: #4b5563; }
.tab.active { background: #2563eb; color: #fff; font-weight: 700; }
.coupon-card { display: flex; background: #fff; border-radius: 18rpx; overflow: hidden; margin-bottom: 18rpx; }
.left { width: 190rpx; background: #1e3a8a; color: #fff; display: flex; flex-direction: column; justify-content: center; align-items: center; padding: 20rpx 12rpx; }
.val { font-size: 38rpx; font-weight: 700; }
.min { font-size: 20rpx; opacity: 0.85; margin-top: 6rpx; }
.right { flex: 1; padding: 20rpx 24rpx; }
.name { display: block; font-size: 28rpx; font-weight: 700; }
.meta { display: block; font-size: 22rpx; color: #6b7280; margin: 10rpx 0 14rpx; }
</style>
