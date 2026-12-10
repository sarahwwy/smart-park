<template>
  <div v-loading="loading">
    <el-card shadow="never" class="filter-card">
      <div class="filters">
        <el-select v-model="lotId" placeholder="全部停车场" clearable style="width: 220px">
          <el-option v-for="l in lots" :key="l.id" :label="l.name" :value="l.id" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        />
        <el-button type="primary" @click="loadData">刷新数据</el-button>
      </div>
    </el-card>

    <el-row :gutter="12" class="kpi-row" v-if="data">
      <el-col :span="4"><el-card shadow="never"><div class="lbl">总订单数</div><div class="val">{{ data.kpis.totalOrders }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="lbl">待支付</div><div class="val">{{ data.kpis.unpaidOrders }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="lbl">已支付</div><div class="val">{{ data.kpis.paidOrders }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="lbl">总收入(元)</div><div class="val red">¥{{ data.kpis.totalRevenue }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="lbl">平均订单(元)</div><div class="val">¥{{ data.kpis.avgOrderAmount }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="lbl">今日收入(元)</div><div class="val">¥{{ data.kpis.todayIncome }}</div></el-card></el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="10">
        <el-card shadow="never" header="订单状态分布"><EChartBox :option="statusPie" height="270px" /></el-card>
      </el-col>
      <el-col :span="14">
        <el-card shadow="never" header="每日订单趋势"><EChartBox :option="orderLine" height="270px" /></el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never" header="每日收入趋势"><EChartBox :option="revenueBar" height="260px" /></el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" header="订单金额区间分布"><EChartBox :option="bucketBar" height="260px" /></el-card>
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
const lots = ref<any[]>([])
const lotId = ref<number | undefined>(undefined)
const dateRange = ref<string[]>([])
const data = ref<any>(null)

const statusPie = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item' },
  legend: { right: 10, top: 'center', orient: 'vertical' },
  series: [{ type: 'pie', radius: ['50%', '75%'], data: data.value?.statusDistribution || [] }]
}))

const orderLine = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0 },
  xAxis: { type: 'category', data: data.value?.dailyTrend?.dates || [] },
  yAxis: { type: 'value' },
  series: [
    { name: '总订单', type: 'line', smooth: true, data: data.value?.dailyTrend?.totalOrders || [] },
    { name: '已支付', type: 'line', smooth: true, data: data.value?.dailyTrend?.paidOrders || [] }
  ]
}))

const revenueBar = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: data.value?.dailyTrend?.dates || [] },
  yAxis: { type: 'value', name: '元' },
  series: [{ name: '收入', type: 'bar', data: data.value?.dailyTrend?.revenue || [] }]
}))

const bucketBar = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: data.value?.amountBuckets?.labels || [] },
  yAxis: { type: 'value', name: '单数' },
  series: [{ name: '订单数', type: 'bar', data: data.value?.amountBuckets?.counts || [] }]
}))

async function loadData() {
  loading.value = true
  try {
    const params: any = {}
    if (lotId.value) params.lotId = lotId.value
    if (dateRange.value?.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    data.value = await request.get('/admin/analytics/orders', { params })
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  lots.value = (await request.get('/admin/lots')) as any
  await loadData()
})
</script>

<style scoped>
.filter-card, .kpi-row, .chart-row { margin-bottom: 16px; }
.filters { display: flex; gap: 12px; align-items: center; }
.lbl { font-size: 12px; color: #6b7280; margin-bottom: 6px; }
.val { font-size: 22px; font-weight: 700; color: #111827; }
.val.red { color: #dc2626; }
</style>
