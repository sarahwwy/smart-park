<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-select v-model="status" placeholder="处理状态" clearable style="width: 140px" @change="loadData">
        <el-option label="待处理" value="PENDING" />
        <el-option label="已回复" value="REPLIED" />
      </el-select>
      <el-button type="primary" @click="loadData">查询</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="userId" label="用户ID" width="90" align="center" />
      <el-table-column prop="content" label="反馈内容" min-width="240" />
      <el-table-column prop="reply" label="管理员回复" min-width="220" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'REPLIED' ? 'success' : 'warning'">
            {{ row.status === 'REPLIED' ? '已回复' : '待处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openReply(row)">回复</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="回复用户反馈" width="460px">
      <el-input v-model="replyText" type="textarea" :rows="4" placeholder="请输入回复内容，提交后将自动站内通知用户" />
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReply">提交回复</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const status = ref('')
const list = ref<any[]>([])
const dialogVisible = ref(false)
const activeId = ref<number>(0)
const replyText = ref('')

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/admin/feedbacks', { params: { status: status.value } })) as any
  } finally {
    loading.value = false
  }
}

function openReply(row: any) {
  activeId.value = row.id
  replyText.value = row.reply || ''
  dialogVisible.value = true
}

async function submitReply() {
  await request.put(`/admin/feedbacks/${activeId.value}/reply`, { reply: replyText.value })
  ElMessage.success('回复成功并已通知用户')
  dialogVisible.value = false
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
