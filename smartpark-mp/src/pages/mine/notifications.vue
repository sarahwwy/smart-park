<template>
  <view class="page">
    <view class="top-bar">
      <text class="count">共 {{ list.length }} 条消息</text>
      <text class="read-all" @click="readAll">全部已读</text>
    </view>

    <view class="card" v-for="item in list" :key="item.id" @click="markOne(item)">
      <view class="row">
        <text class="title">{{ item.title }}</text>
        <text v-if="item.isRead === 0" class="unread-dot">未读</text>
      </view>
      <text class="content">{{ item.content }}</text>
      <text class="time">{{ item.createTime }}</text>
    </view>

    <view v-if="list.length === 0" class="empty">暂无消息通知</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const list = ref<any[]>([])

async function loadData() {
  if (!uni.getStorageSync('smartpark_mp_token')) return
  list.value = (await request({ url: '/mp/notifications', method: 'GET' })) as any
}

async function markOne(item: any) {
  if (item.isRead === 1) return
  await request({ url: `/mp/notifications/${item.id}/read`, method: 'PUT' })
  item.isRead = 1
}

async function readAll() {
  await request({ url: '/mp/notifications/read-all', method: 'PUT' })
  uni.showToast({ title: '已全部标为已读', icon: 'success' })
  loadData()
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 24rpx; }
.top-bar { display: flex; justify-content: space-between; margin-bottom: 18rpx; font-size: 26rpx; }
.count { color: #6b7280; }
.read-all { color: #2563eb; font-weight: 600; }
.card { background: #fff; border-radius: 18rpx; padding: 24rpx; margin-bottom: 16rpx; }
.row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8rpx; }
.title { font-size: 28rpx; font-weight: 700; }
.unread-dot { font-size: 20rpx; background: #fee2e2; color: #dc2626; padding: 4rpx 12rpx; border-radius: 999rpx; }
.content { display: block; font-size: 25rpx; color: #374151; line-height: 1.5; }
.time { display: block; font-size: 22rpx; color: #9ca3af; margin-top: 10rpx; }
.empty { text-align: center; color: #9ca3af; padding: 80rpx 0; }
</style>
