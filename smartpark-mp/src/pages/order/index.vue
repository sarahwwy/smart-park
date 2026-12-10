<template>
  <view class="page">
    <view class="tabs">
      <text
        v-for="t in tabs"
        :key="t.value"
        :class="['tab', activeTab === t.value ? 'active' : '']"
        @click="selectTab(t.value)"
      >{{ t.label }}</text>
    </view>

    <view class="card" v-for="order in orders" :key="order.id">
      <view class="row">
        <text class="plate">{{ order.plateNumber }}</text>
        <text :class="['badge', order.status.toLowerCase()]">{{ statusLabel(order.status) }}</text>
      </view>
      <text class="meta">订单号：{{ order.orderNo }}</text>
      <text class="meta">停放时长：{{ order.durationMinutes }} 分钟</text>
      <view class="footer-row">
        <text class="amount">实付 ¥{{ order.payAmount }}</text>
        <view class="pay-btns" v-if="order.status === 'UNPAID'">
          <button size="mini" type="primary" @click="payOrder(order, 'BALANCE')">余额支付</button>
          <button size="mini" class="wx-btn" @click="payOrder(order, 'WECHAT_SIMULATED')">模拟微信支付</button>
        </view>
      </view>
    </view>

    <view v-if="orders.length === 0" class="empty">暂无停车订单</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const tabs = [
  { label: '全部', value: 'ALL' },
  { label: '待支付', value: 'UNPAID' },
  { label: '已支付', value: 'PAID' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已退款', value: 'REFUNDED' }
]
const activeTab = ref('ALL')
const orders = ref<any[]>([])
const unusedCoupons = ref<any[]>([])

function statusLabel(s: string) {
  return ({ UNPAID: '待支付', PAID: '已支付', CANCELLED: '已取消', REFUNDED: '已退款' } as any)[s] || s
}

async function loadData() {
  if (!uni.getStorageSync('smartpark_mp_token')) return
  orders.value = (await request({ url: `/mp/orders?status=${activeTab.value}`, method: 'GET' })) as any
  unusedCoupons.value = (await request({ url: '/mp/coupons/mine?status=UNUSED', method: 'GET' })) as any
}

function selectTab(val: string) {
  activeTab.value = val
  loadData()
}

function payOrder(order: any, channel: 'BALANCE' | 'WECHAT_SIMULATED') {
  const usable = unusedCoupons.value.find((c) => Number(order.originalAmount) >= Number(c.minAmount || 0))
  const channelText = channel === 'BALANCE' ? '钱包余额支付' : '模拟微信支付确认'
  const couponTip = usable ? `\n自动匹配可用优惠券：${usable.name}` : ''

  uni.showModal({
    title: channelText,
    content: `订单 ${order.orderNo}\n原价：¥${order.originalAmount}${couponTip}\n确认立即完成支付？`,
    success: async (res) => {
      if (!res.confirm) return
      await request({
        url: `/mp/orders/${order.id}/pay`,
        method: 'POST',
        data: { channel, userCouponId: usable ? usable.id : null }
      })
      uni.showToast({ title: '支付成功', icon: 'success' })
      loadData()
    }
  })
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 20rpx 24rpx; }
.tabs { display: flex; gap: 12rpx; margin-bottom: 20rpx; overflow-x: auto; }
.tab { padding: 10rpx 22rpx; background: #fff; border-radius: 999rpx; font-size: 24rpx; color: #4b5563; }
.tab.active { background: #2563eb; color: #fff; }
.card { background: #fff; border-radius: 20rpx; padding: 24rpx; margin-bottom: 18rpx; }
.row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10rpx; }
.plate { font-size: 30rpx; font-weight: 700; }
.badge { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: 8rpx; }
.badge.paid { background: #dcfce7; color: #16a34a; }
.badge.unpaid { background: #fef3c7; color: #d97706; }
.meta { display: block; font-size: 24rpx; color: #6b7280; margin-top: 6rpx; }
.footer-row { display: flex; justify-content: space-between; align-items: center; margin-top: 18rpx; padding-top: 14rpx; border-top: 1rpx solid #f1f5f9; }
.amount { font-size: 32rpx; font-weight: 700; color: #dc2626; }
.pay-btns { display: flex; gap: 12rpx; }
.wx-btn { background: #07c160; color: #fff; }
.empty { text-align: center; color: #9ca3af; padding: 80rpx 0; }
</style>
