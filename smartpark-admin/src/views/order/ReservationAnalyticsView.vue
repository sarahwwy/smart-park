<template>
  <div v-loading="loading">
    <el-row :gutter="16" class="row" v-if="data">
      <el-col :span="6"><el-card shadow="never"><div class="lbl">近 7 天总预约</div><div class="val">{{ data.kpis.total }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="never"><div class="lbl">履约率</div><div class="val green">{{ data.kpis.fulfillRate }}%</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="never"><div class="lbl">取消率</div><div class="val">{{ data.kpis.cancelRate }}%</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="never"><div class="lbl">过期率</div><div class="val orange">{{ data.kpis.expireRate }}%</div></el-card></el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="10">
        <el-card shadow="never" header="预约状态分布"><EChartBox :option="statusPie" height="280px" /></el-card>
      </el-col>
      <el-col :span="14">
        <el-card shadow="never" header="每日预约量趋势"><EChartBox :option="trendLine" height="280px" /></el-card>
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

const statusPie = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item' },
  legend: { right: 10, top: 'center', orient: 'vertical' },
  series: [{ type: 'pie', radius: ['50%', '75%'], data: data.value?.statusDistribution || [] }]
}))

const trendLine = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: data.value?.dailyTrend?.dates || [] },
  yAxis: { type: 'value' },
  series: [{ name: '预约数', type: 'line', smooth: true, areaStyle: {}, data: data.value?.dailyTrend?.counts || [] }]
}))

onMounted(async () => {
  loading.value = true
  try {
    data.value = await request.get('/admin/analytics/reservations', { params: { days: 7 } })
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.row { margin-bottom: 16px; }
.lbl { font-size: 13px; color: #6b7280; margin-bottom: 6px; }
.val { font-size: 24px; font-weight: 700; }
.val.green { color: #16a34a; }
.val.orange { color: #d97706; }
</style>
