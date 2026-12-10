<template>
  <view class="page">
    <view class="card" v-if="car">
      <text class="title">{{ car.plateNumber }} · 反向寻车指引</text>
      <text class="meta">停车场：{{ car.lotName }}</text>
      <text class="meta highlight">所在位置：{{ car.floor }} 层 · {{ car.area }} 区 · {{ car.spaceNo }} 车位</text>
      <text class="meta">平面坐标：X={{ car.posX }}, Y={{ car.posY }}</text>

      <view class="map-box">
        <view class="lane">主行车道 →</view>
        <view
          v-for="(sp, idx) in car.floorSpaces"
          :key="sp.id"
          :class="['dot-space', sp.id === car.spaceId ? 'mine' : '']"
          :style="{
            left: `${sp.posX || 15 + (idx % 4) * 20}%`,
            top: `${sp.posY || (idx < 4 ? 22 : 68)}%`
          }"
        >
          <text class="dot-txt">{{ sp.spaceNo }}</text>
        </view>
      </view>
    </view>

    <view class="card empty" v-else>
      <text>当前没有在停车辆，入场后即可使用反向寻车定位爱车车位</text>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const car = ref<any>(null)

onShow(async () => {
  if (!uni.getStorageSync('smartpark_mp_token')) return
  car.value = await request({ url: '/mp/parking/find-car', method: 'GET' })
})
</script>

<style scoped>
.page { padding: 24rpx; }
.card { background: #fff; border-radius: 20rpx; padding: 28rpx; }
.title { display: block; font-size: 34rpx; font-weight: 700; margin-bottom: 12rpx; }
.meta { display: block; font-size: 26rpx; color: #4b5563; margin-top: 8rpx; }
.meta.highlight { color: #2563eb; font-weight: 700; }
.map-box { position: relative; height: 360rpx; margin-top: 24rpx; background: #f8fafc; border: 2rpx solid #cbd5e1; border-radius: 16rpx; overflow: hidden; }
.lane { position: absolute; left: 0; right: 0; top: 48%; border-top: 2rpx dashed #94a3b8; text-align: center; font-size: 22rpx; color: #64748b; }
.dot-space { position: absolute; transform: translate(-50%, -50%); padding: 8rpx 14rpx; border-radius: 10rpx; background: #e2e8f0; color: #334155; font-size: 22rpx; }
.dot-space.mine { background: #dc2626; color: #fff; font-weight: 700; box-shadow: 0 0 0 8rpx rgba(220, 38, 38, 0.25); }
.empty { text-align: center; color: #6b7280; padding: 80rpx 32rpx; }
</style>
