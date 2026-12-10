<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-select v-model="status" placeholder="复核状态" clearable style="width: 140px" @change="loadData">
        <el-option label="待复核" value="PENDING" />
        <el-option label="已放行" value="APPROVED" />
      </el-select>
      <el-button type="primary" @click="loadData">刷新</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="lotId" label="场站ID" width="80" align="center" />
      <el-table-column prop="rawPlate" label="OCR原车牌" width="130" />
      <el-table-column prop="correctedPlate" label="修正车牌" width="130" />
      <el-table-column prop="confidence" label="置信度" width="90" align="center" />
      <el-table-column prop="direction" label="方向" width="90" align="center" />
      <el-table-column prop="reason" label="异常原因" min-width="200" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'PENDING' ? 'warning' : 'success'">
            {{ row.status === 'PENDING' ? '待复核' : '已放行' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="handleApprove(row)">
            纠偏放行
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const status = ref('PENDING')
const list = ref<any[]>([])

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/gate/audits', { params: { status: status.value } })) as any
  } finally {
    loading.value = false
  }
}

async function handleApprove(row: any) {
  const { value } = await ElMessageBox.prompt('请确认或修正车牌号后放行：', '人工识别复核', {
    inputValue: row.rawPlate || '',
    confirmButtonText: '确认放行',
    cancelButtonText: '取消'
  })
  const res: any = await request.post(`/admin/gate/audits/${row.id}/approve`, { correctedPlate: value })
  ElMessage.success(res.message || '已人工放行')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
