<template>
  <view class="page">
    <view class="card" v-for="card in cards" :key="card.id">
      <view class="row">
        <text class="type-tag">{{ cardTypeLabel(card.cardType) }}</text>
        <text class="status">{{ card.status === 'ACTIVE' ? '正常' : card.status }}</text>
      </view>
      <text class="meta">车牌号：{{ card.plateNumber }} · 停车场 #{{ card.lotId }}</text>
      <text class="meta">有效期：{{ card.startDate }} 至 {{ card.endDate }}</text>
      <view class="footer">
        <text class="price">¥{{ card.price }}</text>
        <button size="mini" type="primary" @click="renew(card.id)">续费（月卡¥200）</button>
      </view>
    </view>

    <view class="card">
      <text class="section-title">办理新月卡 / 季卡 / 年卡</text>
      <input class="input" v-model="newForm.plateNumber" placeholder="绑定车牌号（如 京A88729）" />
      <view class="pkg-row">
        <text
          v-for="pkg in packages"
          :key="pkg.type"
          :class="['pkg', newForm.cardType === pkg.type ? 'active' : '']"
          @click="newForm.cardType = pkg.type"
        >{{ pkg.label }}</text>
      </view>
      <view class="btn-row">
        <button class="btn primary" @click="buy('BALANCE')">余额办理</button>
        <button class="btn wx" @click="buy('WECHAT_SIMULATED')">模拟微信办理</button>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const cards = ref<any[]>([])
const packages = [
  { type: 'MONTH', label: '月卡 ¥200' },
  { type: 'QUARTER', label: '季卡 ¥550' },
  { type: 'YEAR', label: '年卡 ¥2000' }
]
const newForm = reactive({ lotId: 1, plateNumber: '京A88729', cardType: 'MONTH' })

function cardTypeLabel(t: string) {
  return ({ MONTH: '月卡', QUARTER: '季卡', YEAR: '年卡' } as any)[t] || t
}

async function loadData() {
  if (!uni.getStorageSync('smartpark_mp_token')) return
  cards.value = (await request({ url: '/mp/monthly-cards', method: 'GET' })) as any
}

async function buy(payChannel: string) {
  await request({
    url: '/mp/monthly-cards/buy',
    method: 'POST',
    data: { ...newForm, payChannel }
  })
  uni.showToast({ title: '办理成功', icon: 'success' })
  loadData()
}

async function renew(cardId: number) {
  await request({
    url: `/mp/monthly-cards/${cardId}/renew`,
    method: 'POST',
    data: { cardType: 'MONTH', payChannel: 'WECHAT_SIMULATED' }
  })
  uni.showToast({ title: '续费成功', icon: 'success' })
  loadData()
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 24rpx; }
.card { background: #fff; border-radius: 20rpx; padding: 24rpx; margin-bottom: 20rpx; }
.row { display: flex; justify-content: space-between; margin-bottom: 12rpx; }
.type-tag { background: #2563eb; color: #fff; padding: 4rpx 16rpx; border-radius: 8rpx; font-size: 24rpx; }
.status { color: #16a34a; font-size: 24rpx; }
.meta { display: block; font-size: 24rpx; color: #6b7280; margin-top: 6rpx; }
.footer { display: flex; justify-content: space-between; align-items: center; margin-top: 16rpx; }
.price { font-size: 32rpx; font-weight: 700; color: #dc2626; }
.section-title { display: block; font-size: 30rpx; font-weight: 700; margin-bottom: 16rpx; }
.input { background: #f3f4f6; border-radius: 12rpx; padding: 18rpx 20rpx; margin-bottom: 16rpx; }
.pkg-row { display: flex; gap: 12rpx; margin-bottom: 20rpx; }
.pkg { flex: 1; text-align: center; padding: 16rpx 8rpx; border-radius: 12rpx; background: #f1f5f9; font-size: 24rpx; }
.pkg.active { background: #eff6ff; color: #2563eb; border: 2rpx solid #2563eb; font-weight: 700; }
.btn-row { display: flex; gap: 16rpx; }
.btn { flex: 1; border-radius: 12rpx; font-size: 26rpx; color: #fff; }
.btn.primary { background: #2563eb; }
.btn.wx { background: #07c160; }
</style>
