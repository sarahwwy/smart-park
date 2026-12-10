<template>
  <view class="page">
    <view class="tabs">
      <text :class="['tab', tab === 'available' ? 'active' : '']" @click="tab = 'available'">可约共享车位</text>
      <text :class="['tab', tab === 'publish' ? 'active' : '']" @click="tab = 'publish'">发布我的车位</text>
    </view>

    <view v-if="tab === 'available'">
      <view class="card" v-for="item in available" :key="item.id">
        <view class="row">
          <text class="title">场站 #{{ item.lotId }} · 车位 #{{ item.spaceId }}</text>
          <text class="price">¥{{ item.hourlyPrice }}/小时</text>
        </view>
        <text class="meta">共享时段：{{ item.shareStart }} ~ {{ item.shareEnd }}</text>
        <button size="mini" type="primary" style="margin-top: 14rpx" @click="goReserve(item.lotId)">去预约</button>
      </view>
      <view v-if="available.length === 0" class="empty">暂无已上架的共享车位</view>
    </view>

    <view v-else>
      <view class="card">
        <text class="section-title">出租闲置私家车位（享 70% 分成）</text>
        <input class="input" v-model="form.lotId" type="number" placeholder="停车场ID（如 1）" />
        <input class="input" v-model="form.spaceId" type="number" placeholder="车位ID（如 1）" />
        <input class="input" v-model="form.hourlyPrice" type="digit" placeholder="小时单价（如 4.00）" />
        <button type="primary" @click="publish">提交共享审核</button>
      </view>

      <view class="card" v-for="m in mine" :key="m.id">
        <view class="row">
          <text class="title">车位 #{{ m.spaceId }}（¥{{ m.hourlyPrice }}/时）</text>
          <text class="status">{{ m.auditStatus }}</text>
        </view>
        <text class="meta">分成比例：{{ Number(m.ownerRatio) * 100 }}%</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const tab = ref<'available' | 'publish'>('available')
const available = ref<any[]>([])
const mine = ref<any[]>([])
const form = reactive({ lotId: '1', spaceId: '1', hourlyPrice: '4.00' })

async function loadData() {
  available.value = (await request({ url: '/mp/sharing/available', method: 'GET' })) as any
  if (uni.getStorageSync('smartpark_mp_token')) {
    mine.value = (await request({ url: '/mp/sharing/mine', method: 'GET' })) as any
  }
}

async function publish() {
  await request({
    url: '/mp/sharing/publish',
    method: 'POST',
    data: {
      lotId: Number(form.lotId),
      spaceId: Number(form.spaceId),
      hourlyPrice: Number(form.hourlyPrice)
    }
  })
  uni.showToast({ title: '已提交管理员审核', icon: 'success' })
  loadData()
}

function goReserve(lotId: number) {
  uni.navigateTo({ url: `/pages/reserve/index?lotId=${lotId}` })
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 24rpx; }
.tabs { display: flex; background: #fff; border-radius: 16rpx; padding: 8rpx; margin-bottom: 20rpx; }
.tab { flex: 1; text-align: center; padding: 14rpx 0; border-radius: 12rpx; font-size: 28rpx; color: #4b5563; }
.tab.active { background: #2563eb; color: #fff; font-weight: 700; }
.card { background: #fff; border-radius: 18rpx; padding: 24rpx; margin-bottom: 16rpx; }
.row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8rpx; }
.title { font-size: 28rpx; font-weight: 700; }
.price { color: #dc2626; font-weight: 700; }
.status { color: #2563eb; font-size: 24rpx; }
.meta { display: block; font-size: 24rpx; color: #6b7280; }
.section-title { display: block; font-size: 28rpx; font-weight: 700; margin-bottom: 16rpx; }
.input { background: #f3f4f6; border-radius: 12rpx; padding: 16rpx 20rpx; margin-bottom: 16rpx; }
.empty { text-align: center; color: #9ca3af; padding: 60rpx 0; }
</style>
