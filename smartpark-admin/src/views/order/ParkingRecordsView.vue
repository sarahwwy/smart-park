<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="query.plateNumber" placeholder="搜索车牌号" clearable style="width: 200px" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 140px">
        <el-option label="在场停车中" value="PARKING" />
        <el-option label="已离场" value="LEFT" />
      </el-select>
      <el-button type="primary" @click="loadData">查询</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="plateNumber" label="车牌号" width="130" />
      <el-table-column prop="lotId" label="场站ID" width="90" align="center" />
      <el-table-column prop="spaceId" label="车位ID" width="90" align="center" />
      <el-table-column prop="entryTime" label="入场时间" min-width="170" />
      <el-table-column prop="exitTime" label="离场时间" min-width="170" />
      <el-table-column prop="durationMinutes" label="时长(分)" width="100" align="center" />
      <el-table-column label="状态" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'PARKING' ? 'warning' : 'success'">
            {{ row.status === 'PARKING' ? '在场中' : '已离场' }}
          </el-tag>
        </template>
      </el-table-column>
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
    list.value = (await request.get('/admin/records', { params: query })) as any
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
