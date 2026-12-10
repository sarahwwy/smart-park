<template>
  <el-card shadow="never">
    <div class="toolbar">
      <div class="filters">
        <el-input v-model="query.plateNumber" placeholder="搜索车牌号" clearable style="width: 200px" />
        <el-select v-model="query.status" placeholder="订单状态" clearable style="width: 140px">
          <el-option label="待支付" value="UNPAID" />
          <el-option label="已支付" value="PAID" />
          <el-option label="已取消" value="CANCELLED" />
          <el-option label="已退款" value="REFUNDED" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
      </div>
      <el-button @click="openAudits">退款审计流水</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="plateNumber" label="车牌号" width="120" />
      <el-table-column prop="durationMinutes" label="时长(分)" width="90" align="center" />
      <el-table-column prop="originalAmount" label="原价(元)" width="95" align="right" />
      <el-table-column prop="discountAmount" label="优惠(元)" width="95" align="right" />
      <el-table-column prop="payAmount" label="实付(元)" width="95" align="right" />
      <el-table-column label="月卡免单" width="85" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.isMonthlyFree === 1" type="success">是</el-tag>
          <span v-else>否</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'PAID' ? 'success' : row.status === 'UNPAID' ? 'warning' : row.status === 'REFUNDED' ? 'danger' : 'info'">
            {{ row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'PAID' && Number(row.payAmount) > 0"
            size="small"
            type="danger"
            @click="handleRefund(row)"
          >退款</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-drawer v-model="auditVisible" title="订单退款与撤销审计流水" size="50%">
      <el-table :data="audits" border stripe size="small">
        <el-table-column prop="orderNo" label="订单号" min-width="160" />
        <el-table-column prop="refundAmount" label="退款金额(元)" width="110" align="right" />
        <el-table-column prop="refundChannel" label="退回渠道" width="130" align="center" />
        <el-table-column prop="reason" label="退款原因" min-width="160" />
        <el-table-column prop="createTime" label="操作时间" width="160" />
      </el-table>
    </el-drawer>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const list = ref<any[]>([])
const query = reactive({ plateNumber: '', status: '' })
const auditVisible = ref(false)
const audits = ref<any[]>([])

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/orders', { params: query })) as any
  } finally {
    loading.value = false
  }
}

async function handleRefund(row: any) {
  const { value } = await ElMessageBox.prompt(`确认对订单 ${row.orderNo} 退款 ¥${row.payAmount}？请输入原因：`, '订单退款', {
    inputValue: '重复扣费/异常计费退费',
    confirmButtonText: '确认退款',
    cancelButtonText: '取消'
  })
  await request.post(`/admin/orders/${row.id}/refund`, { reason: value })
  ElMessage.success('退款成功，已写入审计流水')
  loadData()
}

async function openAudits() {
  audits.value = (await request.get('/admin/orders/refund-audits')) as any
  auditVisible.value = true
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
</style>
