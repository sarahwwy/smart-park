<template>
  <el-card shadow="never">
    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="plateNumber" label="车牌号" width="130" />
      <el-table-column prop="lotId" label="场站ID" width="90" align="center" />
      <el-table-column prop="cardType" label="卡类型" width="100" align="center" />
      <el-table-column prop="price" label="价格(元)" width="100" align="right" />
      <el-table-column prop="startDate" label="生效日期" width="130" />
      <el-table-column prop="endDate" label="到期日期" width="130" />
      <el-table-column prop="status" label="状态" width="100" align="center" />
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'

const loading = ref(false)
const list = ref<any[]>([])

onMounted(async () => {
  loading.value = true
  try {
    list.value = (await request.get('/admin/monthly-cards')) as any
  } finally {
    loading.value = false
  }
})
</script>
