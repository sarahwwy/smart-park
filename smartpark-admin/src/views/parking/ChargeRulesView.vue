<template>
  <el-card shadow="never">
    <div class="toolbar">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="搜索规则名称" clearable style="width: 200px" />
        <el-select v-model="query.lotId" placeholder="选择停车场" clearable style="width: 200px">
          <el-option v-for="lot in lots" :key="lot.id" :label="lot.name" :value="lot.id" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
      </div>
      <el-button type="primary" @click="openDialog()">新增计费规则</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column label="停车场" min-width="160">
        <template #default="{ row }">{{ lotName(row.lotId) }}</template>
      </el-table-column>
      <el-table-column prop="ruleName" label="规则名称" min-width="170" />
      <el-table-column prop="vehicleType" label="车辆类型" width="100" align="center" />
      <el-table-column prop="freeMinutes" label="免费时长(分)" width="110" align="center" />
      <el-table-column prop="firstHourFee" label="首小时(元)" width="100" align="center" />
      <el-table-column prop="extraHourFee" label="超时/小时(元)" width="120" align="center" />
      <el-table-column prop="dailyCap" label="日封顶(元)" width="100" align="center" />
      <el-table-column label="启用" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="warning" @click="openPeriods(row)">分时段</el-button>
          <el-button size="small" type="primary" @click="openDialog(row)">修改</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑计费规则' : '新增计费规则'" width="500px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="停车场">
          <el-select v-model="form.lotId" style="width: 100%">
            <el-option v-for="lot in lots" :key="lot.id" :label="lot.name" :value="lot.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="规则名称"><el-input v-model="form.ruleName" /></el-form-item>
        <el-form-item label="车辆类型">
          <el-select v-model="form.vehicleType" style="width: 100%">
            <el-option label="小型车 (SMALL)" value="SMALL" />
            <el-option label="中型车 (MEDIUM)" value="MEDIUM" />
            <el-option label="大型车 (LARGE)" value="LARGE" />
          </el-select>
        </el-form-item>
        <el-form-item label="免费时长(分)"><el-input-number v-model="form.freeMinutes" :min="0" /></el-form-item>
        <el-form-item label="首小时(元)"><el-input-number v-model="form.firstHourFee" :precision="2" :min="0" /></el-form-item>
        <el-form-item label="超时/小时(元)"><el-input-number v-model="form.extraHourFee" :precision="2" :min="0" /></el-form-item>
        <el-form-item label="日封顶(元)"><el-input-number v-model="form.dailyCap" :precision="2" :min="0" /></el-form-item>
        <el-form-item label="是否启用"><el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="periodVisible" :title="`分时段峰谷费率 - ${activeRuleName}`" width="660px">
      <div style="margin-bottom: 12px">
        <el-button size="small" type="primary" @click="addPeriodRow">+ 添加时段</el-button>
      </div>
      <el-table :data="periods" border size="small">
        <el-table-column label="时段名称">
          <template #default="{ row }"><el-input v-model="row.periodName" placeholder="日间高峰" /></template>
        </el-table-column>
        <el-table-column label="开始(HH:mm:ss)">
          <template #default="{ row }"><el-input v-model="row.startTime" placeholder="08:00:00" /></template>
        </el-table-column>
        <el-table-column label="结束(HH:mm:ss)">
          <template #default="{ row }"><el-input v-model="row.endTime" placeholder="20:00:00" /></template>
        </el-table-column>
        <el-table-column label="单价(元/时)">
          <template #default="{ row }"><el-input-number v-model="row.hourlyFee" :precision="2" :min="0" size="small" /></template>
        </el-table-column>
        <el-table-column label="操作" width="75">
          <template #default="{ $index }"><el-button size="small" type="danger" @click="periods.splice($index, 1)">删</el-button></template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="periodVisible = false">取消</el-button>
        <el-button type="primary" @click="savePeriods">保存时段</el-button>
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
const query = reactive<{ keyword: string; lotId?: number }>({ keyword: '' })
const dialogVisible = ref(false)
const periodVisible = ref(false)
const activeRuleId = ref(0)
const activeRuleName = ref('')
const periods = ref<any[]>([])
const form = reactive<any>({
  id: null,
  lotId: null,
  ruleName: '',
  vehicleType: 'SMALL',
  freeMinutes: 15,
  firstHourFee: 6,
  extraHourFee: 3,
  dailyCap: 50,
  enabled: 1
})

function lotName(id: number) {
  return lots.value.find((l) => l.id === id)?.name || `#${id}`
}

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/charge-rules', { params: query })) as any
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
      lotId: lots.value[0]?.id || null,
      ruleName: '',
      vehicleType: 'SMALL',
      freeMinutes: 15,
      firstHourFee: 6,
      extraHourFee: 3,
      dailyCap: 50,
      enabled: 1
    })
  }
  dialogVisible.value = true
}

async function openPeriods(row: any) {
  activeRuleId.value = row.id
  activeRuleName.value = row.ruleName
  periods.value = (await request.get(`/admin/charge-rules/${row.id}/periods`)) as any
  periodVisible.value = true
}

function addPeriodRow() {
  periods.value.push({ periodName: '日间高峰', startTime: '08:00:00', endTime: '20:00:00', hourlyFee: 8 })
}

async function savePeriods() {
  await request.put(`/admin/charge-rules/${activeRuleId.value}/periods`, periods.value)
  ElMessage.success('分时段费率已保存')
  periodVisible.value = false
}

async function handleSave() {
  if (form.id) {
    await request.put(`/admin/charge-rules/${form.id}`, form)
  } else {
    await request.post('/admin/charge-rules', form)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该计费规则？', '提示', { type: 'warning' })
  await request.delete(`/admin/charge-rules/${id}`)
  ElMessage.success('已删除')
  loadData()
}

onMounted(async () => {
  lots.value = (await request.get('/admin/lots')) as any
  await loadData()
})
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
</style>
