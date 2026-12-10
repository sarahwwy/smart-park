<template>
  <view class="page">
    <view class="card">
      <text class="section-title">提交意见反馈</text>
      <textarea
        class="textarea"
        v-model="content"
        placeholder="请描述您在找车位、预约、识别或缴费中遇到的问题或建议..."
      />
      <button class="btn" :loading="submitting" @click="submit">提交反馈</button>
    </view>

    <view class="section-title" style="margin: 24rpx 0 14rpx">历史反馈记录</view>
    <view class="card" v-for="fb in list" :key="fb.id">
      <view class="row">
        <text class="status">{{ fb.status === 'REPLIED' ? '已回复' : '待处理' }}</text>
        <text class="time">{{ fb.createTime }}</text>
      </view>
      <text class="body">{{ fb.content }}</text>
      <view class="reply-box" v-if="fb.reply">
        <text class="reply-label">管理员回复：</text>
        <text class="reply-text">{{ fb.reply }}</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const content = ref('')
const submitting = ref(false)
const list = ref<any[]>([])

async function loadData() {
  if (!uni.getStorageSync('smartpark_mp_token')) return
  list.value = (await request({ url: '/mp/feedbacks', method: 'GET' })) as any
}

async function submit() {
  if (!content.value.trim()) {
    uni.showToast({ title: '请输入反馈内容', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await request({ url: '/mp/feedbacks', method: 'POST', data: { content: content.value } })
    content.value = ''
    uni.showToast({ title: '提交成功', icon: 'success' })
    loadData()
  } finally {
    submitting.value = false
  }
}

onShow(loadData)
</script>

<style scoped>
.page { padding: 24rpx; }
.card { background: #fff; border-radius: 18rpx; padding: 24rpx; margin-bottom: 16rpx; }
.section-title { display: block; font-size: 30rpx; font-weight: 700; margin-bottom: 14rpx; }
.textarea { width: 100%; height: 180rpx; background: #f3f4f6; border-radius: 12rpx; padding: 18rpx; box-sizing: border-box; font-size: 26rpx; margin-bottom: 18rpx; }
.btn { background: #2563eb; color: #fff; border-radius: 12rpx; font-size: 28rpx; }
.row { display: flex; justify-content: space-between; margin-bottom: 10rpx; font-size: 24rpx; }
.status { color: #2563eb; font-weight: 600; }
.time { color: #9ca3af; }
.body { display: block; font-size: 26rpx; color: #111827; }
.reply-box { margin-top: 14rpx; background: #ecfdf5; border-radius: 10rpx; padding: 14rpx; font-size: 24rpx; color: #065f46; }
.reply-label { font-weight: 700; }
</style>
