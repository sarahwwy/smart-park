<template>
  <el-card shadow="never">
    <div class="toolbar">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="搜索停车场名称/地址/电话" clearable style="width: 240px" />
        <el-select v-model="query.status" placeholder="营业状态" clearable style="width: 140px">
          <el-option label="正常营业" value="OPEN" />
          <el-option label="暂停营业" value="PAUSED" />
          <el-option label="维护中" value="MAINTENANCE" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
      </div>
      <el-button type="primary" @click="openDialog()">新增停车场</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="name" label="停车场名称" min-width="180" />
      <el-table-column prop="address" label="详细地址" min-width="220" />
      <el-table-column prop="totalSpaces" label="总车位" width="90" align="center" />
      <el-table-column prop="availableSpaces" label="可用车位" width="90" align="center" />
      <el-table-column prop="phone" label="联系电话" width="140" />
      <el-table-column prop="openHours" label="营业时间" width="120" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'OPEN' ? 'success' : row.status === 'PAUSED' ? 'warning' : 'danger'">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openDialog(row)">修改</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑停车场' : '新增停车场'" width="520px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="停车场名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="详细地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="经度(GCJ02)"><el-input-number v-model="form.longitude" :precision="6" :step="0.001" style="width: 100%" /></el-form-item>
        <el-form-item label="纬度(GCJ02)"><el-input-number v-model="form.latitude" :precision="6" :step="0.001" style="width: 100%" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="营业时间"><el-input v-model="form.openHours" placeholder="24小时" /></el-form-item>
        <el-form-item label="营业状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="正常营业" value="OPEN" />
            <el-option label="暂停营业" value="PAUSED" />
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
const list = ref<any[]>([])
const query = reactive({ keyword: '', status: '' })
const dialogVisible = ref(false)
const form = reactive<any>({
  id: null,
  name: '',
  address: '',
  longitude: 116.458564,
  latitude: 39.909652,
  phone: '',
  openHours: '24小时',
  status: 'OPEN'
})

function statusLabel(s: string) {
  return s === 'OPEN' ? '正常营业' : s === 'PAUSED' ? '暂停营业' : '维护中'
}

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/lots', { params: query })) as any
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
      name: '',
      address: '',
      longitude: 116.458564,
      latitude: 39.909652,
      phone: '',
      openHours: '24小时',
      status: 'OPEN'
    })
  }
  dialogVisible.value = true
}

async function handleSave() {
  if (form.id) {
    await request.put(`/admin/lots/${form.id}`, form)
  } else {
    await request.post('/admin/lots', form)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('删除停车场会同步删除关联车位与规则，确认继续？', '提示', { type: 'warning' })
  await request.delete(`/admin/lots/${id}`)
  ElMessage.success('已删除')
  loadData()
}

onMounted(loadData)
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
