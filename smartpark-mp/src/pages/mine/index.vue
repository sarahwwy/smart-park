<template>
  <view class="page">
    <view class="card stats" v-if="profile">
      <view class="stat" @click="quickRecharge">
        <text class="num">¥{{ profile.user.balance }}</text>
        <text class="lbl">余额（点此充值¥100）</text>
      </view>
      <view class="stat" @click="go('/pages/member/coupon')">
        <text class="num">{{ profile.unusedCouponCount }}</text>
        <text class="lbl">优惠券</text>
      </view>
      <view class="stat" @click="go('/pages/order/index', true)">
        <text class="num">{{ profile.orderCount }}</text>
        <text class="lbl">停车订单</text>
      </view>
    </view>

    <view class="card" v-else>
      <button type="primary" @click="go('/pages/login/index')">立即登录 SmartPark</button>
    </view>

    <view class="card" v-if="profile">
      <view class="row">
        <text class="section-title">我的车辆</text>
        <text class="link" @click="addDemoVehicle">+ 绑定车辆</text>
      </view>
      <view class="vehicle-item" v-for="v in profile.vehicles" :key="v.id">
        <text class="plate">{{ v.plateNumber }}（{{ v.brandModel || '家用车' }}）</text>
        <text class="tag">{{ v.isDefault === 1 ? '默认' : '普通' }}</text>
      </view>
    </view>

    <view class="card menu-list">
      <view class="menu-item" @click="go('/pages/member/monthly-card')"><text>月卡管理</text><text>›</text></view>
      <view class="menu-item" @click="go('/pages/reserve/my-reservations')"><text>我的预约</text><text>›</text></view>
      <view class="menu-item" @click="go('/pages/member/coupon')"><text>优惠券中心</text><text>›</text></view>
      <view class="menu-item" @click="go('/pages/sharing/index')"><text>共享车位</text><text>›</text></view>
      <view class="menu-item" @click="go('/pages/parking/find-car')"><text>反向寻车</text><text>›</text></view>
      <view class="menu-item" @click="go('/pages/mine/notifications')"><text>消息通知</text><text>›</text></view>
      <view class="menu-item" @click="go('/pages/mine/feedback')"><text>意见反馈</text><text>›</text></view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const profile = ref<any>(null)

async function loadProfile() {
  if (!uni.getStorageSync('smartpark_mp_token')) {
    profile.value = null
    return
  }
  profile.value = await request({ url: '/mp/profile', method: 'GET' })
}

async function quickRecharge() {
  uni.showModal({
    title: '模拟微信充值',
    content: '确认向钱包充值 ¥100.00？',
    success: async (res) => {
      if (!res.confirm) return
      await request({
        url: '/mp/wallet/recharge',
        method: 'POST',
        data: { amount: 100, channel: 'WECHAT_SIMULATED' }
      })
      uni.showToast({ title: '充值成功', icon: 'success' })
      loadProfile()
    }
  })
}

async function addDemoVehicle() {
  const plate = '京B' + Math.floor(10000 + Math.random() * 89999)
  await request({
    url: '/mp/vehicles',
    method: 'POST',
    data: { plateNumber: plate, vehicleType: 'SMALL', brandModel: '新能源轿车' }
  })
  uni.showToast({ title: `已绑定 ${plate}`, icon: 'success' })
  loadProfile()
}

function go(url: string, isTab = false) {
  if (isTab) uni.switchTab({ url })
  else uni.navigateTo({ url })
}

onShow(loadProfile)
</script>

<style scoped>
.page { padding: 24rpx; }
.card { background: #fff; border-radius: 20rpx; padding: 24rpx; margin-bottom: 20rpx; }
.stats { display: flex; justify-content: space-around; text-align: center; }
.num { display: block; font-size: 36rpx; font-weight: 700; color: #111827; }
.lbl { font-size: 22rpx; color: #6b7280; }
.row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16rpx; }
.section-title { font-size: 30rpx; font-weight: 700; }
.link { font-size: 26rpx; color: #2563eb; }
.vehicle-item { display: flex; justify-content: space-between; padding: 14rpx 0; border-bottom: 1rpx solid #f1f5f9; }
.plate { font-size: 28rpx; font-weight: 600; }
.tag { font-size: 22rpx; color: #2563eb; background: #eff6ff; padding: 4rpx 14rpx; border-radius: 8rpx; }
.menu-item { display: flex; justify-content: space-between; padding: 22rpx 0; border-bottom: 1rpx solid #f1f5f9; font-size: 28rpx; }
</style>
