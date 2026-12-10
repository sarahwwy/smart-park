<template>
  <view class="detail-page" v-if="detail">
    <view class="card">
      <view class="header-row">
        <text class="lot-name">{{ detail.lot.name }}</text>
        <text class="status-tag">{{ detail.lot.status === 'OPEN' ? '营业中' : '暂停营业' }}</text>
      </view>
      <text class="meta">地址：{{ detail.lot.address }}</text>
      <text class="meta">电话：{{ detail.lot.phone || '暂无' }} · {{ detail.lot.openHours }}</text>
    </view>

    <view class="card">
      <text class="section-title">车位概览</text>
      <view class="stats">
        <view class="stat"><text class="num blue">{{ detail.lot.totalSpaces }}</text><text class="lbl">总车位</text></view>
        <view class="stat"><text class="num green">{{ detail.lot.availableSpaces }}</text><text class="lbl">空闲车位</text></view>
        <view class="stat"><text class="num orange">{{ detail.occupiedSpaces }}</text><text class="lbl">已占用</text></view>
      </view>
    </view>

    <view class="card" v-if="detail.chargeRule">
      <text class="section-title">计费规则（{{ detail.chargeRule.ruleName }}）</text>
      <view class="rule-row"><text>首小时费用</text><text class="price">¥{{ detail.chargeRule.firstHourFee }}/小时</text></view>
      <view class="rule-row"><text>超时续费</text><text>¥{{ detail.chargeRule.extraHourFee }}/小时</text></view>
      <view class="rule-row"><text>免费时长</text><text>{{ detail.chargeRule.freeMinutes }} 分钟</text></view>
      <view class="rule-row"><text>单日封顶</text><text>¥{{ detail.chargeRule.dailyCap }}</text></view>
    </view>

    <view class="footer-bar">
      <button class="btn ghost" @click="goReserve">预约车位</button>
      <button class="btn primary" @click="openNav">导航前往</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const detail = ref<any>(null)
const lotId = ref<number>(0)

onLoad(async (query: any) => {
  lotId.value = Number(query?.id || 1)
  detail.value = await request({ url: `/mp/lots/${lotId.value}`, method: 'GET' })
})

function openNav() {
  if (!detail.value?.lot) return
  uni.openLocation({
    latitude: Number(detail.value.lot.latitude),
    longitude: Number(detail.value.lot.longitude),
    name: detail.value.lot.name,
    address: detail.value.lot.address,
    scale: 18
  })
}

function goReserve() {
  uni.navigateTo({ url: `/pages/reserve/index?lotId=${lotId.value}` })
}
</script>

<style scoped>
.detail-page { padding: 24rpx 24rpx 140rpx; }
.card { background: #fff; border-radius: 20rpx; padding: 28rpx; margin-bottom: 20rpx; }
.header-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12rpx; }
.lot-name { font-size: 34rpx; font-weight: 700; }
.status-tag { font-size: 22rpx; color: #16a34a; background: #dcfce7; padding: 6rpx 16rpx; border-radius: 999rpx; }
.meta { display: block; font-size: 24rpx; color: #6b7280; margin-top: 8rpx; }
.section-title { display: block; font-size: 30rpx; font-weight: 700; margin-bottom: 20rpx; }
.stats { display: flex; justify-content: space-around; text-align: center; }
.num { display: block; font-size: 40rpx; font-weight: 700; }
.num.blue { color: #2563eb; }
.num.green { color: #16a34a; }
.num.orange { color: #d97706; }
.lbl { font-size: 24rpx; color: #6b7280; }
.rule-row { display: flex; justify-content: space-between; padding: 14rpx 0; border-bottom: 1rpx solid #f1f5f9; font-size: 26rpx; }
.price { color: #dc2626; font-weight: 700; }
.footer-bar { position: fixed; left: 0; right: 0; bottom: 0; background: #fff; padding: 20rpx 24rpx; display: flex; gap: 20rpx; box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.05); }
.btn { flex: 1; border-radius: 999rpx; font-size: 28rpx; }
.btn.primary { background: #2563eb; color: #fff; }
.btn.ghost { background: #eff6ff; color: #2563eb; }
</style>
