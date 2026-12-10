<template>
  <div class="viz-page">
    <el-card shadow="never" class="lot-tabs-card">
      <div class="top-bar">
        <el-tabs v-model="activeLotId" @tab-change="loadMap" style="flex: 1">
          <el-tab-pane v-for="lot in lots" :key="lot.id" :label="lot.name" :name="String(lot.id)" />
        </el-tabs>
        <el-radio-group v-model="viewMode" size="small">
          <el-radio-button value="grid">矩阵视图</el-radio-button>
          <el-radio-button value="svg">SVG 平面图点位</el-radio-button>
        </el-radio-group>
      </div>

      <el-row :gutter="16" class="summary-row" v-if="mapData">
        <el-col :span="6"><div class="stat-box"><span>总车位</span><strong>{{ mapData.summary.total }}</strong></div></el-col>
        <el-col :span="6"><div class="stat-box free"><span>空闲</span><strong>{{ mapData.summary.free }}</strong></div></el-col>
        <el-col :span="6"><div class="stat-box occupied"><span>占用</span><strong>{{ mapData.summary.occupied }}</strong></div></el-col>
        <el-col :span="6"><div class="stat-box reserved"><span>预约中</span><strong>{{ mapData.summary.reserved }}</strong></div></el-col>
      </el-row>

      <div v-if="mapData && viewMode === 'grid'" class="floors-wrap">
        <div v-for="(spaces, floor) in mapData.floors" :key="floor" class="floor-block">
          <div class="floor-header">
            <span class="floor-title">{{ floor }} 层</span>
            <el-tag size="small" type="info">{{ spaces.length }} 个车位</el-tag>
          </div>
          <div class="space-grid">
            <div v-for="s in spaces" :key="s.id" class="space-card" :class="s.status.toLowerCase()">
              <div class="space-no">{{ s.spaceNo }}</div>
              <div class="space-area">{{ s.area }} · {{ s.spaceType === 'CHARGING' ? '⚡充电' : s.spaceType }}</div>
              <div class="space-status">{{ statusLabel(s.status) }}</div>
            </div>
          </div>
        </div>
      </div>

      <div v-else-if="mapData && viewMode === 'svg'" class="floors-wrap">
        <div v-for="(spaces, floor) in mapData.floors" :key="floor" class="floor-block">
          <div class="floor-header">
            <span class="floor-title">{{ floor }} 层平面点位图</span>
          </div>
          <svg viewBox="0 0 100 60" class="floor-svg">
            <rect x="1" y="1" width="98" height="58" rx="2" fill="#f8fafc" stroke="#cbd5e1" stroke-width="0.5" />
            <line x1="5" y1="30" x2="95" y2="30" stroke="#94a3b8" stroke-dasharray="2,2" stroke-width="0.6" />
            <text x="8" y="28" font-size="3" fill="#64748b">主行车道 →</text>
            <g v-for="(s, idx) in spaces" :key="s.id">
              <rect
                :x="coordX(s, idx) - 6"
                :y="coordY(s, idx) - 5"
                width="12"
                height="10"
                rx="1.5"
                :fill="svgColor(s.status)"
                stroke="#1e293b"
                stroke-width="0.3"
              />
              <text :x="coordX(s, idx)" :y="coordY(s, idx) + 1" font-size="2.6" text-anchor="middle" fill="#fff">
                {{ s.spaceNo }}
              </text>
            </g>
          </svg>
        </div>
      </div>

      <div class="legend">
        <span>图例：</span>
        <span class="dot free"></span>空闲
        <span class="dot occupied"></span>占用
        <span class="dot reserved"></span>预约中
        <span class="dot maintenance"></span>维护中
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'

const lots = ref<any[]>([])
const activeLotId = ref<string>('')
const viewMode = ref<'grid' | 'svg'>('grid')
const mapData = ref<any>(null)

function statusLabel(s: string) {
  return ({ FREE: '空闲', OCCUPIED: '占用', RESERVED: '预约中', MAINTENANCE: '维护中' } as any)[s] || s
}

function svgColor(s: string) {
  return ({ FREE: '#16a34a', OCCUPIED: '#dc2626', RESERVED: '#d97706', MAINTENANCE: '#64748b' } as any)[s] || '#64748b'
}

function coordX(s: any, idx: number) {
  return s.posX && s.posX > 0 ? Math.min(90, s.posX) : 15 + (idx % 5) * 18
}

function coordY(s: any, idx: number) {
  return s.posY && s.posY > 0 ? Math.min(50, s.posY) : (idx < 5 ? 14 : 44)
}

async function loadMap() {
  if (!activeLotId.value) return
  mapData.value = await request.get(`/admin/lots/${activeLotId.value}/spaces/map`)
}

onMounted(async () => {
  lots.value = (await request.get('/admin/lots')) as any
  if (lots.value.length > 0) {
    activeLotId.value = String(lots.value[0].id)
    await loadMap()
  }
})
</script>

<style scoped>
.top-bar { display: flex; align-items: center; gap: 16px; }
.summary-row { margin: 16px 0 24px; }
.stat-box { background: #f8fafc; border-radius: 10px; padding: 16px; text-align: center; }
.stat-box span { display: block; font-size: 13px; color: #64748b; }
.stat-box strong { font-size: 26px; color: #111827; }
.stat-box.free strong { color: #16a34a; }
.stat-box.occupied strong { color: #dc2626; }
.stat-box.reserved strong { color: #d97706; }
.floor-block { margin-bottom: 24px; }
.floor-header { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.floor-title { font-size: 15px; font-weight: 700; }
.space-grid { display: flex; flex-wrap: wrap; gap: 12px; }
.space-card { width: 112px; border-radius: 10px; padding: 12px 10px; text-align: center; border: 1.5px solid #cbd5e1; }
.space-card.free { background: #ecfdf5; border-color: #22c55e; color: #15803d; }
.space-card.occupied { background: #fef2f2; border-color: #ef4444; color: #b91c1c; }
.space-card.reserved { background: #fffbeb; border-color: #f59e0b; color: #b45309; }
.space-card.maintenance { background: #f1f5f9; border-color: #94a3b8; color: #475569; }
.space-no { font-size: 15px; font-weight: 700; }
.space-area { font-size: 12px; margin: 4px 0; opacity: 0.85; }
.space-status { font-size: 12px; }
.floor-svg { width: 100%; max-height: 280px; border-radius: 8px; }
.legend { margin-top: 20px; padding-top: 12px; border-top: 1px solid #e5e7eb; display: flex; align-items: center; gap: 12px; font-size: 13px; color: #4b5563; }
.dot { width: 12px; height: 12px; border-radius: 3px; display: inline-block; }
.dot.free { background: #22c55e; }
.dot.occupied { background: #ef4444; }
.dot.reserved { background: #f59e0b; }
.dot.maintenance { background: #94a3b8; }
</style>
