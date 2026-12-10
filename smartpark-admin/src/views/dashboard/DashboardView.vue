<template>
  <div class="dashboard">
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6" v-for="item in kpis" :key="item.label">
        <el-card shadow="never">
          <div class="kpi-label">{{ item.label }}</div>
          <div class="kpi-value">{{ item.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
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
  </div>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import EChartBox from '@/components/EChartBox.vue'

const kpis = [
  { label: '今日收入 (元)', value: '¥402.50' },
  { label: '停车中车辆', value: '4' },
  { label: '月卡用户', value: '8' },
  { label: '车位使用率 (%)', value: '26.7%' }
]

const statusPieOption: EChartsOption = {
  tooltip: { trigger: 'item' },
  legend: { right: 10, top: 'center', orient: 'vertical' },
  series: [
    {
      type: 'pie',
      radius: ['50%', '75%'],
      data: [
        { value: 5, name: '正常营业' },
        { value: 1, name: '暂停营业' },
        { value: 0, name: '维护中' }
      ]
    }
  ]
}

const spaceBarOption: EChartsOption = {
  tooltip: { trigger: 'axis' },
  legend: { top: 0 },
  xAxis: { type: 'category', data: ['国贸商城', '京东总部', '五道口', '朝阳医院', '西单大悦城'] },
  yAxis: { type: 'value', name: '车位数' },
  series: [
    { name: '已用车位', type: 'bar', stack: 'total', data: [0, 0, 1, 0, 0] },
    { name: '空闲车位', type: 'bar', stack: 'total', data: [3, 4, 1, 2, 2] }
  ]
}
</script>

<style scoped>
.kpi-row {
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
