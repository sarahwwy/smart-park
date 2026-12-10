<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="orderNo" placeholder="搜索订单号" clearable style="width: 240px" />
      <el-button type="primary" @click="loadData">查询</el-button>
    </div>
    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="transactionNo" label="支付流水号" min-width="190" />
      <el-table-column prop="payChannel" label="支付渠道" width="160" align="center" />
      <el-table-column prop="amount" label="金额(元)" width="110" align="right" />
      <el-table-column prop="status" label="状态" width="100" align="center" />
      <el-table-column prop="payTime" label="支付时间" min-width="160" />
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'

const loading = ref(false)
const orderNo = ref('')
const list = ref<any[]>([])

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/payments', { params: { orderNo: orderNo.value } })) as any
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
