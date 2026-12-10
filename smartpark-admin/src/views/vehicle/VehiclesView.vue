<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="plateNumber" placeholder="搜索车牌号" clearable style="width: 220px" />
      <el-button type="primary" @click="loadData">查询</el-button>
    </div>
    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="plateNumber" label="车牌号" width="140" />
      <el-table-column prop="vehicleType" label="车型" width="100" align="center" />
      <el-table-column prop="brandModel" label="品牌型号" min-width="160" />
      <el-table-column prop="plateColor" label="车牌颜色" width="100" align="center" />
      <el-table-column prop="userId" label="车主ID" width="100" align="center" />
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'

const loading = ref(false)
const plateNumber = ref('')
const list = ref<any[]>([])

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/vehicles', { params: { plateNumber: plateNumber.value } })) as any
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
