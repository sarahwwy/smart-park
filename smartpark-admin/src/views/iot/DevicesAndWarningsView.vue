<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 16px">
      <template #header>
        <div class="head">
          <span>IoT 智能硬件设备台账（道闸相机 / 地磁传感器 / 充电桩）</span>
          <el-button type="primary" size="small" @click="dialogVisible = true">注册设备</el-button>
        </div>
      </template>

      <el-table :data="devices" border stripe size="small">
        <el-table-column prop="deviceCode" label="设备编码" width="140" />
        <el-table-column prop="deviceName" label="设备名称" min-width="160" />
        <el-table-column prop="deviceType" label="类型" width="130" align="center" />
        <el-table-column prop="lotId" label="场站ID" width="80" align="center" />
        <el-table-column prop="spaceId" label="绑定车位ID" width="100" align="center" />
        <el-table-column label="在线状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.onlineStatus === 'ONLINE' ? 'success' : 'danger'">{{ row.onlineStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="模拟物联网上报" width="270">
          <template #default="{ row }">
            <el-button size="small" @click="simulate(row.deviceCode, 'OCCUPIED')">上报占用</el-button>
            <el-button size="small" type="success" @click="simulate(row.deviceCode, 'FREE')">上报空闲</el-button>
            <el-button size="small" type="danger" @click="simulate(row.deviceCode, 'FAULT')">模拟故障</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" header="设备异常告警与运维工单">
      <el-table :data="warnings" border stripe size="small">
        <el-table-column prop="id" label="工单ID" width="80" />
        <el-table-column prop="deviceId" label="设备ID" width="80" />
        <el-table-column prop="warningType" label="告警类型" width="130" />
        <el-table-column prop="warningMsg" label="告警描述" min-width="220" />
        <el-table-column prop="status" label="状态" width="100" align="center" />
        <el-table-column prop="handleRemark" label="处理备注" min-width="160" />
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button v-if="row.status === 'OPEN'" size="small" type="primary" @click="resolve(row.id)">
              处理恢复
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="注册 IoT 设备" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="停车场ID"><el-input-number v-model="form.lotId" :min="1" /></el-form-item>
        <el-form-item label="绑定车位ID"><el-input-number v-model="form.spaceId" :min="1" /></el-form-item>
        <el-form-item label="设备编码"><el-input v-model="form.deviceCode" placeholder="GEO-001" /></el-form-item>
        <el-form-item label="设备名称"><el-input v-model="form.deviceName" placeholder="B1层A01地磁传感器" /></el-form-item>
        <el-form-item label="设备类型">
          <el-select v-model="form.deviceType" style="width: 100%">
            <el-option label="地磁传感器 (GEOMAGNETIC)" value="GEOMAGNETIC" />
            <el-option label="道闸相机 (GATE_CAMERA)" value="GATE_CAMERA" />
            <el-option label="充电桩 (CHARGER)" value="CHARGER" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createDevice">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const devices = ref<any[]>([])
const warnings = ref<any[]>([])
const dialogVisible = ref(false)
const form = reactive({ lotId: 1, spaceId: 1, deviceCode: '', deviceName: '', deviceType: 'GEOMAGNETIC' })

async function loadAll() {
  devices.value = (await request.get('/admin/iot/devices')) as any
  warnings.value = (await request.get('/admin/iot/warnings')) as any
}

async function createDevice() {
  await request.post('/admin/iot/devices', form)
  ElMessage.success('设备已注册')
  dialogVisible.value = false
  loadAll()
}

async function simulate(deviceCode: string, eventType: string) {
  await request.post('/admin/iot/sensor-event', { deviceCode, eventType })
  ElMessage.success(`已模拟上报 ${eventType}`)
  loadAll()
}

async function resolve(id: number) {
  const { value } = await ElMessageBox.prompt('请输入运维处理备注：', '恢复告警工单', {
    inputValue: '已重启设备恢复在线'
  })
  await request.put(`/admin/iot/warnings/${id}/resolve`, { remark: value })
  ElMessage.success('告警已关闭')
  loadAll()
}

onMounted(loadAll)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
</style>
