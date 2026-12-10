<template>
  <el-card shadow="never">
    <div class="toolbar">
      <div class="filters">
        <el-select v-model="query.lotId" placeholder="选择停车场" clearable style="width: 220px" @change="loadData">
          <el-option v-for="lot in lots" :key="lot.id" :label="lot.name" :value="lot.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="车位状态" clearable style="width: 140px" @change="loadData">
          <el-option label="空闲" value="FREE" />
          <el-option label="占用" value="OCCUPIED" />
          <el-option label="预约中" value="RESERVED" />
          <el-option label="维护中" value="MAINTENANCE" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
      </div>
      <el-button type="primary" @click="openDialog()">新增车位</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column label="所属停车场" min-width="180">
        <template #default="{ row }">{{ lotName(row.lotId) }}</template>
      </el-table-column>
      <el-table-column prop="floor" label="楼层" width="90" align="center" />
      <el-table-column prop="area" label="区域" width="90" align="center" />
      <el-table-column prop="spaceNo" label="车位编号" width="120" />
      <el-table-column prop="spaceType" label="类型" width="110" align="center" />
      <el-table-column label="状态" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openDialog(row)">修改</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑车位' : '新增车位'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="停车场">
          <el-select v-model="form.lotId" style="width: 100%">
            <el-option v-for="lot in lots" :key="lot.id" :label="lot.name" :value="lot.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="楼层"><el-input v-model="form.floor" placeholder="如 B1 / 1F / 2F" /></el-form-item>
        <el-form-item label="区域"><el-input v-model="form.area" placeholder="如 VIP / A / B" /></el-form-item>
        <el-form-item label="车位编号"><el-input v-model="form.spaceNo" placeholder="如 P2-A01" /></el-form-item>
        <el-form-item label="车位类型">
          <el-select v-model="form.spaceType" style="width: 100%">
            <el-option label="普通车位" value="NORMAL" />
            <el-option label="VIP车位" value="VIP" />
            <el-option label="充电车位" value="CHARGING" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="空闲" value="FREE" />
            <el-option label="占用" value="OCCUPIED" />
            <el-option label="预约中" value="RESERVED" />
            <el-option label="维护中" value="MAINTENANCE" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const lots = ref<any[]>([])
const list = ref<any[]>([])
const query = reactive<{ lotId?: number; status?: string }>({})
const dialogVisible = ref(false)
const form = reactive<any>({ id: null, lotId: null, floor: '1F', area: 'A', spaceNo: '', spaceType: 'NORMAL', status: 'FREE' })

function lotName(id: number) {
  return lots.value.find((l) => l.id === id)?.name || `#${id}`
}
function statusText(s: string) {
  return ({ FREE: '空闲', OCCUPIED: '占用', RESERVED: '预约中', MAINTENANCE: '维护中' } as any)[s] || s
}
function statusTag(s: string) {
  return ({ FREE: 'success', OCCUPIED: 'danger', RESERVED: 'warning', MAINTENANCE: 'info' } as any)[s] || 'info'
}

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/spaces', { params: query })) as any
  } finally {
    loading.value = false
  }
}

function openDialog(row?: any) {
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, {
      id: null,
      lotId: query.lotId || lots.value[0]?.id || null,
      floor: '1F',
      area: 'A',
      spaceNo: '',
      spaceType: 'NORMAL',
      status: 'FREE'
    })
  }
  dialogVisible.value = true
}

async function handleSave() {
  if (form.id) {
    await request.put(`/admin/spaces/${form.id}`, form)
  } else {
    await request.post('/admin/spaces', form)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该车位？', '提示', { type: 'warning' })
  await request.delete(`/admin/spaces/${id}`)
  ElMessage.success('已删除')
  loadData()
}

onMounted(async () => {
  lots.value = (await request.get('/admin/lots')) as any
  await loadData()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}
.filters {
  display: flex;
  gap: 10px;
}
</style>
