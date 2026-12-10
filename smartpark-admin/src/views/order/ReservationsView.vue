<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="query.plateNumber" placeholder="搜索车牌号" clearable style="width: 200px" />
      <el-select v-model="query.status" placeholder="预约状态" clearable style="width: 140px">
        <el-option label="已确认" value="CONFIRMED" />
        <el-option label="已使用" value="USED" />
        <el-option label="已取消" value="CANCELLED" />
        <el-option label="已过期" value="EXPIRED" />
      </el-select>
      <el-button type="primary" @click="loadData">查询</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="plateNumber" label="车牌号" width="120" />
      <el-table-column prop="lotId" label="场站ID" width="90" align="center" />
      <el-table-column prop="spaceId" label="车位ID" width="90" align="center" />
      <el-table-column prop="arriveTime" label="预计到达" min-width="160" />
      <el-table-column prop="expireTime" label="过期时间" min-width="160" />
      <el-table-column prop="status" label="状态" width="110" align="center" />
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'CONFIRMED'"
            size="small"
            type="danger"
            @click="handleCancel(row.id)"
          >取消释放</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const list = ref<any[]>([])
const query = reactive({ plateNumber: '', status: '' })

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/reservations', { params: query })) as any
  } finally {
    loading.value = false
  }
}

async function handleCancel(id: number) {
  await request.put(`/admin/reservations/${id}/cancel`)
  ElMessage.success('已取消预约并释放车位')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
