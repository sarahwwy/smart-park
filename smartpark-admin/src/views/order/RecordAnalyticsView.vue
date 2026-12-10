<template>
  <div v-loading="loading">
    <el-row :gutter="16" class="row">
      <el-col :span="12">
        <el-card shadow="never" header="近 7 天进出场车次趋势">
          <EChartBox :option="trafficOption" height="280px" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" header="停车时长分布">
          <EChartBox :option="durationOption" height="280px" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" header="24 小时入场高峰时段分布">
      <EChartBox :option="peakOption" height="260px" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import EChartBox from '@/components/EChartBox.vue'
import request from '@/utils/request'

const loading = ref(false)
const data = ref<any>(null)

const trafficOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0 },
  xAxis: { type: 'category', data: data.value?.dailyTraffic?.dates || [] },
  yAxis: { type: 'value' },
  series: [
    { name: '入场车次', type: 'line', smooth: true, data: data.value?.dailyTraffic?.entries || [] },
    { name: '离场车次', type: 'line', smooth: true, data: data.value?.dailyTraffic?.exits || [] }
  ]
}))

const durationOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: data.value?.durationBuckets?.labels || [] },
  yAxis: { type: 'value' },
  series: [{ name: '车次', type: 'bar', data: data.value?.durationBuckets?.counts || [] }]
}))

const peakOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: data.value?.hourlyPeak?.hours || [] },
  yAxis: { type: 'value' },
  series: [{ name: '入场数', type: 'bar', data: data.value?.hourlyPeak?.counts || [] }]
}))

onMounted(async () => {
  loading.value = true
  try {
    data.value = await request.get('/admin/analytics/records', { params: { days: 7 } })
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.row { margin-bottom: 16px; }
</style>
