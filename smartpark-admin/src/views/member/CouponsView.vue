<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-button type="primary" @click="dialogVisible = true">投放优惠券</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="name" label="名称" min-width="180" />
      <el-table-column prop="couponType" label="类型" width="110" align="center" />
      <el-table-column prop="discountValue" label="面值/折扣" width="110" align="center" />
      <el-table-column prop="minAmount" label="满额门槛(元)" width="120" align="center" />
      <el-table-column prop="remainCount" label="剩余数量" width="100" align="center" />
      <el-table-column prop="validEnd" label="有效期至" width="130" />
    </el-table>

    <el-dialog v-model="dialogVisible" title="新增优惠券模板" width="460px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="券名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="券类型">
          <el-select v-model="form.couponType" style="width: 100%">
            <el-option label="折扣券 (DISCOUNT)" value="DISCOUNT" />
            <el-option label="满减券 (DEDUCT)" value="DEDUCT" />
            <el-option label="免费停车券 (FREE)" value="FREE" />
          </el-select>
        </el-form-item>
        <el-form-item label="面值/折扣"><el-input-number v-model="form.discountValue" :precision="2" :step="0.05" /></el-form-item>
        <el-form-item label="门槛金额"><el-input-number v-model="form.minAmount" :precision="2" /></el-form-item>
        <el-form-item label="发行总量"><el-input-number v-model="form.totalCount" :min="1" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">确定投放</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const list = ref<any[]>([])
const dialogVisible = ref(false)
const form = reactive({ name: '', couponType: 'DISCOUNT', discountValue: 0.85, minAmount: 10, totalCount: 100 })

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/coupons')) as any
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  await request.post('/admin/coupons', form)
  ElMessage.success('投放成功')
  dialogVisible.value = false
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { margin-bottom: 16px; }
</style>
