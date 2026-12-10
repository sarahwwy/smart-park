<template>
  <view class="page">
    <view class="hero">
      <text class="hero-title">您好，欢迎使用 SmartPark</text>
      <text class="hero-sub">智慧停车 · 地图找位 · 无感离场</text>
      <view class="timer-card">
        <text class="timer-label">当前在停车辆：京A88729（演示）</text>
        <text class="timer-value">01:25:00</text>
      </view>
    </view>

    <view class="grid-actions">
      <view class="action-item" @click="go('/pages/order/index', true)">
        <text class="action-title">停车缴费</text>
      </view>
      <view class="action-item" @click="go('/pages/reserve/index')">
        <text class="action-title">车位预约</text>
      </view>
      <view class="action-item" @click="go('/pages/member/monthly-card')">
        <text class="action-title">月卡续费</text>
      </view>
      <view class="action-item" @click="go('/pages/member/coupon')">
        <text class="action-title">领取优惠券</text>
      </view>
    </view>

    <view class="section">
      <text class="section-title">附近停车场</text>
      <view class="lot-card" v-for="lot in lots" :key="lot.name">
        <view class="lot-top">
          <text class="lot-name">{{ lot.name }}</text>
          <text class="lot-free">剩余 {{ lot.free }} 位</text>
        </view>
        <text class="lot-meta">{{ lot.address }} · ¥{{ lot.price }}/小时</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
const lots = [
  { name: '国贸商城停车场', address: '北京市朝阳区建国门外大街1号', price: 12, free: 3 },
  { name: '京东总部大厦停车场', address: '北京市大兴区科创十一街18号', price: 5, free: 4 }
]

function go(url: string, isTab = false) {
  if (isTab) {
    uni.switchTab({ url })
  } else {
    uni.navigateTo({ url })
  }
}
</script>

<style scoped>
.page {
  padding-bottom: 40rpx;
}
.hero {
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #ffffff;
  padding: 40rpx 32rpx 48rpx;
  border-bottom-left-radius: 32rpx;
  border-bottom-right-radius: 32rpx;
}
.hero-title {
  display: block;
  font-size: 38rpx;
  font-weight: 700;
}
.hero-sub {
  display: block;
  font-size: 24rpx;
  opacity: 0.9;
  margin-top: 8rpx;
}
.timer-card {
  margin-top: 28rpx;
  background: rgba(255, 255, 255, 0.16);
  border-radius: 20rpx;
  padding: 24rpx;
}
.timer-label {
  display: block;
  font-size: 24rpx;
  opacity: 0.9;
}
.timer-value {
  display: block;
  font-size: 52rpx;
  font-weight: 700;
  margin-top: 8rpx;
}
.grid-actions {
  display: flex;
  justify-content: space-between;
  margin: -20rpx 24rpx 24rpx;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx 16rpx;
}
.action-item {
  flex: 1;
  text-align: center;
}
.action-title {
  font-size: 26rpx;
  color: #1f2937;
  font-weight: 500;
}
.section {
  padding: 0 24rpx;
}
.section-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  margin-bottom: 20rpx;
}
.lot-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}
.lot-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.lot-name {
  font-size: 30rpx;
  font-weight: 600;
}
.lot-free {
  font-size: 24rpx;
  color: #16a34a;
}
.lot-meta {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #6b7280;
}
</style>
