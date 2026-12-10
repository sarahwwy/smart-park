<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-select v-model="auditStatus" placeholder="审核状态" clearable style="width: 140px" @change="loadData">
        <el-option label="待审核" value="PENDING" />
        <el-option label="已通过" value="APPROVED" />
        <el-option label="已驳回" value="REJECTED" />
      </el-select>
      <el-button type="primary" @click="loadData">刷新</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="ownerUserId" label="业主ID" width="90" align="center" />
      <el-table-column prop="lotId" label="场站ID" width="90" align="center" />
      <el-table-column prop="spaceId" label="车位ID" width="90" align="center" />
      <el-table-column prop="hourlyPrice" label="单价(元/时)" width="110" align="right" />
      <el-table-column prop="ownerRatio" label="业主分成" width="100" align="center" />
      <el-table-column prop="shareStart" label="开始时间" min-width="160" />
      <el-table-column prop="shareEnd" label="结束时间" min-width="160" />
      <el-table-column prop="auditStatus" label="审核状态" width="110" align="center" />
      <el-table-column label="操作" width="170">
        <template #default="{ row }">
          <template v-if="row.auditStatus === 'PENDING'">
            <el-button size="small" type="success" @click="doAudit(row.id, true)">通过</el-button>
            <el-button size="small" type="danger" @click="doAudit(row.id, false)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const auditStatus = ref('')
const list = ref<any[]>([])

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/sharing/list', { params: { auditStatus: auditStatus.value } })) as any
  } finally {
    loading.value = false
  }
}

async function doAudit(id: number, approved: boolean) {
  await request.put(`/admin/sharing/${id}/audit`, { approved })
  ElMessage.success(approved ? '已审核通过并上架' : '已驳回')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
