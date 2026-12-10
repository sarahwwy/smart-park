<template>
  <div class="gate-page">
    <el-card shadow="never" class="top-card">
      <div class="section-title">停车场进出识别</div>
      <el-tabs v-model="activeLotId" @tab-change="loadLotInfo">
        <el-tab-pane v-for="lot in lots" :key="lot.id" :label="lot.name" :name="String(lot.id)" />
      </el-tabs>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span>图片采集</span>
              <el-radio-group v-model="mode" size="small" @change="onModeChange">
                <el-radio-button value="camera">摄像头拍照</el-radio-button>
                <el-radio-button value="upload">手动上传</el-radio-button>
              </el-radio-group>
            </div>
          </template>

          <div v-if="mode === 'upload'">
            <el-upload
              drag
              :auto-upload="false"
              :show-file-list="false"
              accept="image/jpeg,image/png"
              :on-change="handleFileChange"
            >
              <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
              <div class="el-upload__text">将车辆图片拖到此处，或 <em>点击上传</em></div>
              <template #tip>
                <div class="el-upload__tip">支持 jpg/png 格式；Mock 模式下文件名含车牌号（如 京A88729.jpg）可精准模拟</div>
              </template>
            </el-upload>
          </div>

          <div v-else class="camera-box">
            <video ref="videoRef" autoplay playsinline class="camera-video"></video>
            <canvas ref="canvasRef" style="display: none"></canvas>
            <div class="camera-actions">
              <el-button type="primary" :loading="submitting" @click="captureAndRecognize">拍照并识别进出</el-button>
            </div>
          </div>

          <div class="manual-row">
            <el-input v-model="manualPlate" placeholder="可选：演示手动指定/校正车牌（如 京A88729）" clearable />
            <el-button type="primary" :loading="submitting" @click="submitManualOrFile">立即识别并处理</el-button>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never" header="识别结果与道闸状态" class="result-card">
          <div v-if="result" class="result-body">
            <el-alert
              :title="result.message"
              :type="result.gateOpen ? 'success' : 'warning'"
              show-icon
              :closable="false"
            />
            <el-descriptions :column="2" border class="desc">
              <el-descriptions-item label="识别车牌">
                <el-tag size="large" type="primary">{{ result.ocr?.plateNumber }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="进出动作">
                <el-tag :type="result.action === 'ENTRY' ? 'success' : 'warning'">
                  {{ result.action === 'ENTRY' ? '车辆入场' : '车辆离场' }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="识别引擎">{{ result.ocr?.provider }}</el-descriptions-item>
              <el-descriptions-item label="车牌颜色">{{ result.ocr?.plateColor }}</el-descriptions-item>
              <el-descriptions-item v-if="result.spaceNo" label="分配车位">{{ result.spaceNo }}</el-descriptions-item>
              <el-descriptions-item v-if="result.order" label="订单号">{{ result.order.orderNo }}</el-descriptions-item>
              <el-descriptions-item v-if="result.order" label="停车时长">{{ result.order.durationMinutes }} 分钟</el-descriptions-item>
              <el-descriptions-item v-if="result.order" label="实付金额">
                <strong style="color: #dc2626">¥{{ result.order.payAmount }}</strong>
                <el-tag v-if="result.monthlyFree" size="small" type="success" style="margin-left: 8px">月卡免单</el-tag>
              </el-descriptions-item>
            </el-descriptions>
          </div>
          <el-empty v-else description="暂无识别结果，请先拍照或上传图片进行识别" />
        </el-card>

        <el-card shadow="never" header="当前停车场信息" style="margin-top: 16px" v-if="currentLot">
          <el-descriptions :column="2" size="small">
            <el-descriptions-item label="停车场名称">{{ currentLot.name }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag type="success">{{ currentLot.status === 'OPEN' ? '正常营业' : currentLot.status }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="总车位">{{ currentLot.totalSpaces }}</el-descriptions-item>
            <el-descriptions-item label="剩余空位">{{ currentLot.availableSpaces }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const lots = ref<any[]>([])
const activeLotId = ref<string>('')
const mode = ref<'upload' | 'camera'>('upload')
const selectedFile = ref<File | null>(null)
const manualPlate = ref('')
const submitting = ref(false)
const result = ref<any>(null)

const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let mediaStream: MediaStream | null = null

const currentLot = computed(() => lots.value.find((l) => String(l.id) === activeLotId.value))

async function loadLots() {
  lots.value = (await request.get('/admin/lots')) as any
  if (!activeLotId.value && lots.value.length > 0) {
    activeLotId.value = String(lots.value[0].id)
  }
}

async function loadLotInfo() {
  await loadLots()
}

function handleFileChange(uploadFile: any) {
  selectedFile.value = uploadFile.raw
  submitRecognition(uploadFile.raw)
}

async function onModeChange(next: any) {
  if (next === 'camera') {
    try {
      mediaStream = await navigator.mediaDevices.getUserMedia({ video: true })
      if (videoRef.value) {
        videoRef.value.srcObject = mediaStream
      }
    } catch {
      ElMessage.warning('无法打开浏览器摄像头，已切回手动上传模式')
      mode.value = 'upload'
    }
  } else {
    stopCamera()
  }
}

function stopCamera() {
  mediaStream?.getTracks().forEach((t) => t.stop())
  mediaStream = null
}

function captureAndRecognize() {
  if (!videoRef.value || !canvasRef.value) return
  const canvas = canvasRef.value
  canvas.width = videoRef.value.videoWidth || 640
  canvas.height = videoRef.value.videoHeight || 480
  const ctx = canvas.getContext('2d')
  ctx?.drawImage(videoRef.value, 0, 0, canvas.width, canvas.height)
  canvas.toBlob((blob) => {
    if (blob) {
      const file = new File([blob], `camera_${Date.now()}.jpg`, { type: 'image/jpeg' })
      submitRecognition(file)
    }
  }, 'image/jpeg')
}

function submitManualOrFile() {
  submitRecognition(selectedFile.value)
}

async function submitRecognition(file: File | null) {
  if (!activeLotId.value) {
    ElMessage.warning('请先选择停车场')
    return
  }
  const fd = new FormData()
  fd.append('lotId', activeLotId.value)
  if (file) fd.append('file', file)
  if (manualPlate.value.trim()) fd.append('manualPlate', manualPlate.value.trim())

  submitting.value = true
  try {
    result.value = await request.post('/admin/gate/recognize-and-process', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    ElMessage.success(result.value.message || '处理完成')
    await loadLots()
  } finally {
    submitting.value = false
  }
}

onMounted(loadLots)
onBeforeUnmount(stopCamera)
</script>

<style scoped>
.top-card { margin-bottom: 16px; }
.section-title { font-size: 16px; font-weight: 700; margin-bottom: 8px; }
.card-head { display: flex; justify-content: space-between; align-items: center; }
.camera-video { width: 100%; height: 240px; object-fit: cover; border-radius: 8px; background: #0f172a; }
.camera-actions { margin-top: 12px; text-align: center; }
.manual-row { display: flex; gap: 10px; margin-top: 16px; }
.desc { margin-top: 16px; }
</style>
