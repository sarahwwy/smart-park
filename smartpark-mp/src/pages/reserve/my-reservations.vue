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

    <view class="card" v-for="item in list" :key="item.id">
      <view class="row">
        <text class="plate">{{ item.plateNumber }} · 场站 #{{ item.lotId }}</text>
        <text class="status">{{ item.status }}</text>
      </view>
      <text class="meta">预计到达：{{ item.arriveTime }}</text>
      <text class="meta warn">过期时间：{{ item.expireTime }}</text>
      <view class="actions" v-if="item.status === 'CONFIRMED'">
        <button class="btn ghost" size="mini" @click="handleCancel(item.id)">取消预约</button>
      </view>
    </view>

    <view v-if="list.length === 0" class="empty">暂无预约记录</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const tabs = [
  { label: '全部', value: 'ALL' },
  { label: '已确认', value: 'CONFIRMED' },
  { label: '已使用', value: 'USED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已过期', value: 'EXPIRED' }
]
const activeTab = ref('ALL')
const list = ref<any[]>([])

async function loadData() {
  list.value = (await request({
    url: `/mp/reservations?status=${activeTab.value}`,
    method: 'GET'
  })) as any
}

function selectTab(val: string) {
  activeTab.value = val
  loadData()
}

async function handleCancel(id: number) {
  await request({ url: `/mp/reservations/${id}/cancel`, method: 'PUT' })
  uni.showToast({ title: '已取消并释放车位', icon: 'success' })
  loadData()
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 20rpx 24rpx; }
.tabs { display: flex; gap: 12rpx; margin-bottom: 20rpx; overflow-x: auto; }
.tab { padding: 10rpx 22rpx; background: #fff; border-radius: 999rpx; font-size: 24rpx; color: #4b5563; }
.tab.active { background: #2563eb; color: #fff; }
.card { background: #fff; border-radius: 20rpx; padding: 24rpx; margin-bottom: 18rpx; }
.row { display: flex; justify-content: space-between; margin-bottom: 10rpx; }
.plate { font-size: 30rpx; font-weight: 700; }
.status { font-size: 24rpx; color: #2563eb; }
.meta { display: block; font-size: 24rpx; color: #6b7280; margin-top: 6rpx; }
.meta.warn { color: #d97706; }
.actions { margin-top: 16rpx; text-align: right; }
.empty { text-align: center; color: #9ca3af; padding: 80rpx 0; }
</style>
