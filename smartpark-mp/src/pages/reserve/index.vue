<template>
  <view class="reserve-page">
    <view class="steps">
      <text :class="['step', step === 1 ? 'active' : '']">1. 选择停车场</text>
      <text class="divider">→</text>
      <text :class="['step', step === 2 ? 'active' : '']">2. 选择车位</text>
    </view>

    <view v-if="step === 1">
      <view
        v-for="lot in lots"
        :key="lot.id"
        :class="['lot-item', selectedLot?.id === lot.id ? 'selected' : '']"
        @click="selectedLot = lot"
      >
        <view class="lot-top">
          <text class="lot-name">{{ lot.name }}</text>
          <text class="lot-free">剩余 {{ lot.availableSpaces }} 位</text>
        </view>
        <text class="lot-meta">{{ lot.address }} · ¥{{ lot.hourlyPrice }}/小时</text>
      </view>
      <button class="btn primary" :disabled="!selectedLot" @click="goStep2">下一步：选择车位</button>
    </view>

    <view v-else>
      <view class="card">
        <view class="lot-top">
          <text class="lot-name">{{ selectedLot?.name }}</text>
          <text class="change-link" @click="step = 1">更换</text>
        </view>

        <view class="floor-tabs">
          <text
            v-for="fl in floors"
            :key="fl"
            :class="['floor-tab', activeFloor === fl ? 'active' : '']"
            @click="activeFloor = fl"
          >{{ fl }}</text>
        </view>

        <view class="space-grid">
          <view
            v-for="sp in currentFloorSpaces"
            :key="sp.id"
            :class="['space-box', sp.status.toLowerCase(), selectedSpace?.id === sp.id ? 'picked' : '']"
            @click="pickSpace(sp)"
          >
            <text class="space-no">{{ sp.spaceNo }}</text>
            <text class="space-st">{{ selectedSpace?.id === sp.id ? '已选' : statusText(sp.status) }}</text>
          </view>
        </view>

        <view class="legend">
          <text>绿:空闲 · 红:占用 · 黄:预约中 · 蓝:已选</text>
        </view>
      </view>

      <view class="card">
        <text class="label">预约车牌号</text>
        <input class="input" v-model="plateNumber" placeholder="如 京A88729" />
      </view>

      <view class="btn-row">
        <button class="btn ghost" @click="step = 1">上一步</button>
        <button class="btn primary" :loading="submitting" @click="confirmReserve">确认预约</button>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '@/utils/request'

const step = ref(1)
const lots = ref<any[]>([])
const selectedLot = ref<any>(null)
const spaceMap = ref<any>(null)
const activeFloor = ref('')
const selectedSpace = ref<any>(null)
const plateNumber = ref('京A88729')
const submitting = ref(false)

const floors = computed(() => Object.keys(spaceMap.value?.floors || {}))
const currentFloorSpaces = computed(() => spaceMap.value?.floors?.[activeFloor.value] || [])

function statusText(s: string) {
  return ({ FREE: '空闲', OCCUPIED: '占用', RESERVED: '预约中', MAINTENANCE: '维护中' } as any)[s] || s
}

onLoad(async (query: any) => {
  lots.value = (await request({ url: '/mp/lots/nearby', method: 'GET' })) as any
  try {
    const vehicles: any = await request({ url: '/mp/vehicles', method: 'GET' })
    if (Array.isArray(vehicles) && vehicles.length > 0) {
      plateNumber.value = vehicles[0].plateNumber
    }
  } catch {
    // ignore if not logged in yet
  }
  if (query?.lotId) {
    const found = lots.value.find((l) => String(l.id) === String(query.lotId))
    if (found) {
      selectedLot.value = found
      await goStep2()
    }
  }
})

async function goStep2() {
  if (!selectedLot.value) return
  spaceMap.value = await request({ url: `/mp/lots/${selectedLot.value.id}/spaces/map`, method: 'GET' })
  const keys = Object.keys(spaceMap.value?.floors || {})
  activeFloor.value = keys[0] || ''
  selectedSpace.value = null
  step.value = 2
}

function pickSpace(sp: any) {
  if (sp.status !== 'FREE') {
    uni.showToast({ title: '仅可选择空闲车位', icon: 'none' })
    return
  }
  selectedSpace.value = sp
}

async function confirmReserve() {
  if (!selectedSpace.value) {
    uni.showToast({ title: '请先选择一个空闲车位', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await request({
      url: '/mp/reservations',
      method: 'POST',
      data: {
        lotId: selectedLot.value.id,
        spaceId: selectedSpace.value.id,
        plateNumber: plateNumber.value
      }
    })
    uni.showToast({ title: '预约成功', icon: 'success' })
    uni.navigateTo({ url: '/pages/reserve/my-reservations' })
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.reserve-page { padding: 24rpx; }
.steps { display: flex; justify-content: center; gap: 16rpx; margin-bottom: 24rpx; font-size: 26rpx; color: #64748b; }
.step.active { color: #2563eb; font-weight: 700; }
.lot-item, .card { background: #fff; border-radius: 20rpx; padding: 24rpx; margin-bottom: 20rpx; border: 2rpx solid transparent; }
.lot-item.selected { border-color: #2563eb; background: #eff6ff; }
.lot-top { display: flex; justify-content: space-between; align-items: center; }
.lot-name { font-size: 30rpx; font-weight: 700; }
.lot-free { font-size: 24rpx; color: #16a34a; }
.lot-meta { display: block; font-size: 24rpx; color: #6b7280; margin-top: 10rpx; }
.change-link { color: #2563eb; font-size: 26rpx; }
.floor-tabs { display: flex; gap: 16rpx; margin: 20rpx 0; }
.floor-tab { padding: 10rpx 26rpx; border-radius: 12rpx; background: #f1f5f9; font-size: 26rpx; }
.floor-tab.active { background: #2563eb; color: #fff; }
.space-grid { display: flex; flex-wrap: wrap; gap: 16rpx; }
.space-box { width: 150rpx; padding: 20rpx 12rpx; border-radius: 14rpx; text-align: center; border: 2rpx solid #cbd5e1; }
.space-box.free { background: #ecfdf5; border-color: #22c55e; color: #15803d; }
.space-box.occupied { background: #fef2f2; border-color: #ef4444; color: #b91c1c; }
.space-box.reserved { background: #fffbeb; border-color: #f59e0b; color: #b45309; }
.space-box.picked { background: #2563eb; border-color: #2563eb; color: #fff; }
.space-no { display: block; font-size: 28rpx; font-weight: 700; }
.space-st { font-size: 22rpx; }
.legend { margin-top: 20rpx; font-size: 22rpx; color: #6b7280; text-align: center; }
.label { display: block; font-size: 26rpx; font-weight: 600; margin-bottom: 12rpx; }
.input { background: #f3f4f6; border-radius: 12rpx; padding: 18rpx 20rpx; font-size: 28rpx; }
.btn-row { display: flex; gap: 20rpx; }
.btn { flex: 1; border-radius: 14rpx; font-size: 28rpx; }
.btn.primary { background: #2563eb; color: #fff; }
.btn.ghost { background: #fff; color: #374151; }
</style>
