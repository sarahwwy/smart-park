<template>
  <div class="dashboard" v-loading="loading">
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6" v-for="item in kpis" :key="item.label">
        <el-card shadow="never">
          <div class="kpi-label">{{ item.label }}</div>
          <div class="kpi-value">{{ item.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="10">
        <el-card shadow="never" header="停车场状态分布">
          <EChartBox :option="statusPieOption" height="280px" />
        </el-card>
      </el-col>
      <el-col :span="14">
        <el-card shadow="never" header="各停车场车位使用率">
          <EChartBox :option="spaceBarOption" height="280px" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never" header="近 7 天收入趋势">
          <EChartBox :option="incomeTrendOption" height="260px" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" header="近 7 天订单趋势">
          <EChartBox :option="orderTrendOption" height="260px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import EChartBox from '@/components/EChartBox.vue'
import request from '@/utils/request'

const loading = ref(false)
const data = ref<any>(null)

const kpis = computed(() => {
  const k = data.value?.kpis || {}
  return [
    { label: '今日收入 (元)', value: `¥${k.todayIncome ?? '0.00'}` },
    { label: '停车中车辆', value: String(k.parkingVehicles ?? 0) },
    { label: '有效月卡用户', value: String(k.monthlyCardUsers ?? 0) },
    { label: '车位使用率 (%)', value: `${k.spaceUsageRate ?? 0}%` }
  ]
})

const statusPieOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item' },
  legend: { right: 10, top: 'center', orient: 'vertical' },
  series: [
    {
      type: 'pie',
      radius: ['50%', '75%'],
      data: data.value?.lotStatusDistribution || []
    }
  ]
}))

const spaceBarOption = computed<EChartsOption>(() => {
  const list = data.value?.lotUsage || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    xAxis: { type: 'category', data: list.map((i: any) => i.name) },
    yAxis: { type: 'value', name: '车位数' },
    series: [
      { name: '已用车位', type: 'bar', stack: 'total', data: list.map((i: any) => i.used) },
      { name: '空闲车位', type: 'bar', stack: 'total', data: list.map((i: any) => i.free) }
    ]
  }
})

const incomeTrendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: data.value?.trend7d?.dates || [] },
  yAxis: { type: 'value', name: '金额(元)' },
  series: [{ name: '收入', type: 'line', smooth: true, areaStyle: {}, data: data.value?.trend7d?.income || [] }]
}))

const orderTrendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0 },
  xAxis: { type: 'category', data: data.value?.trend7d?.dates || [] },
  yAxis: { type: 'value', name: '订单数' },
  series: [
    { name: '总订单', type: 'line', smooth: true, data: data.value?.trend7d?.totalOrders || [] },
    { name: '已完成', type: 'line', smooth: true, data: data.value?.trend7d?.paidOrders || [] }
  ]
}))

onMounted(async () => {
  loading.value = true
  try {
    data.value = await request.get('/admin/analytics/overview')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.kpi-row,
.chart-row {
  margin-bottom: 16px;
}
.kpi-label {
  font-size: 13px;
  color: #6b7280;
  margin-bottom: 8px;
}
.kpi-value {
  font-size: 26px;
  font-weight: 700;
  color: #111827;
}
</style>
