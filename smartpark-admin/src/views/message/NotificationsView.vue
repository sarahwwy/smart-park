<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-button type="primary" @click="dialogVisible = true">发送系统通知 / 广播</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="userId" label="接收用户ID" width="110" align="center" />
      <el-table-column prop="title" label="标题" width="200" />
      <el-table-column prop="content" label="内容" min-width="260" />
      <el-table-column prop="msgType" label="类型" width="130" align="center" />
      <el-table-column label="已读" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.isRead === 1 ? 'info' : 'danger'">{{ row.isRead === 1 ? '已读' : '未读' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="发送时间" width="170" />
    </el-table>

    <el-dialog v-model="dialogVisible" title="发送站内通知" width="480px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="目标用户ID">
          <el-input v-model="form.userId" placeholder="留空表示群发给所有车主" clearable />
        </el-form-item>
        <el-form-item label="通知标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="通知内容"><el-input v-model="form.content" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSend">确认发送</el-button>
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
const form = reactive({ userId: '', title: '', content: '' })

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/notifications')) as any
  } finally {
    loading.value = false
  }
}

async function handleSend() {
  const payload: any = { title: form.title, content: form.content }
  if (form.userId.trim()) payload.userId = Number(form.userId)
  const res: any = await request.post('/admin/notifications/send', payload)
  ElMessage.success(`发送成功（触达 ${res.sentCount} 位用户）`)
  dialogVisible.value = false
  form.title = ''
  form.content = ''
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { margin-bottom: 16px; }
</style>
