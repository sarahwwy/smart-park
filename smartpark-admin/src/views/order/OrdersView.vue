<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="query.plateNumber" placeholder="搜索车牌号" clearable style="width: 200px" />
      <el-select v-model="query.status" placeholder="订单状态" clearable style="width: 140px">
        <el-option label="待支付" value="UNPAID" />
        <el-option label="已支付" value="PAID" />
        <el-option label="已取消" value="CANCELLED" />
        <el-option label="已退款" value="REFUNDED" />
      </el-select>
      <el-button type="primary" @click="loadData">查询</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="plateNumber" label="车牌号" width="120" />
      <el-table-column prop="durationMinutes" label="时长(分)" width="90" align="center" />
      <el-table-column prop="originalAmount" label="原价(元)" width="100" align="right" />
      <el-table-column prop="discountAmount" label="优惠(元)" width="100" align="right" />
      <el-table-column prop="payAmount" label="实付(元)" width="100" align="right" />
      <el-table-column label="月卡免单" width="90" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.isMonthlyFree === 1" type="success">是</el-tag>
          <span v-else>否</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'PAID' ? 'success' : row.status === 'UNPAID' ? 'warning' : 'info'">
            {{ row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="payTime" label="支付时间" min-width="160" />
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import request from '@/utils/request'

const loading = ref(false)
const list = ref<any[]>([])
const query = reactive({ plateNumber: '', status: '' })

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/orders', { params: query })) as any
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
