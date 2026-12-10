<template>
  <el-container class="admin-shell">
    <el-aside width="220px" class="admin-aside">
      <div class="brand">
        <span class="brand-badge">P</span>
        <span class="brand-title">SmartPark</span>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#111827"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据统计</span>
        </el-menu-item>

        <el-sub-menu index="system">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </template>
          <el-menu-item index="/system/accounts">账号管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="parking">
          <template #title>
            <el-icon><OfficeBuilding /></el-icon>
            <span>停车场管理</span>
          </template>
          <el-menu-item index="/parking/lots">停车场列表</el-menu-item>
          <el-menu-item index="/parking/spaces">车位管理</el-menu-item>
          <el-menu-item index="/parking/visualization">车位可视化</el-menu-item>
          <el-menu-item index="/parking/charge-rules">计费规则</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="vehicle">
          <template #title>
            <el-icon><Van /></el-icon>
            <span>车辆管理</span>
          </template>
          <el-menu-item index="/vehicle/list">车辆列表</el-menu-item>
          <el-menu-item index="/vehicle/gate-ocr">进出识别</el-menu-item>
          <el-menu-item index="/vehicle/plate-audit">识别复核</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="iot">
          <template #title>
            <el-icon><Cpu /></el-icon>
            <span>设备与告警</span>
          </template>
          <el-menu-item index="/iot/devices">IoT 设备与工单</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="order">
          <template #title>
            <el-icon><Document /></el-icon>
            <span>订单管理</span>
          </template>
          <el-menu-item index="/order/records">停车记录</el-menu-item>
          <el-menu-item index="/order/record-analytics">停车记录分析</el-menu-item>
          <el-menu-item index="/order/list">停车订单</el-menu-item>
          <el-menu-item index="/order/analytics">订单数据分析</el-menu-item>
          <el-menu-item index="/order/payments">支付记录</el-menu-item>
          <el-menu-item index="/order/reservations">车位预约</el-menu-item>
          <el-menu-item index="/order/reservation-analytics">预约数据分析</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="member">
          <template #title>
            <el-icon><Ticket /></el-icon>
            <span>会员服务</span>
          </template>
          <el-menu-item index="/member/monthly-cards">月卡管理</el-menu-item>
          <el-menu-item index="/member/coupons">优惠券管理</el-menu-item>
          <el-menu-item index="/member/shared-spaces">共享车位审核</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="message">
          <template #title>
            <el-icon><Bell /></el-icon>
            <span>消息中心</span>
          </template>
          <el-menu-item index="/message/notifications">通知管理</el-menu-item>
          <el-menu-item index="/message/feedback">意见反馈</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="breadcrumb">控制台 / {{ $route.meta.title || '数据统计' }}</div>
        <div class="admin-user">
          <span>{{ authStore.user?.nickname || 'admin' }}（管理员）</span>
          <el-button link type="danger" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

function handleLogout() {
  authStore.logout()
  router.replace('/login')
}
</script>

<style scoped>
.admin-shell {
  height: 100vh;
}
.admin-aside {
  background-color: #111827;
  color: #fff;
  overflow-y: auto;
}
.brand {
  height: 60px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  font-size: 18px;
  font-weight: 700;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.brand-badge {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: #2563eb;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.admin-header {
  background: #ffffff;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.breadcrumb {
  font-size: 14px;
  color: #4b5563;
}
.admin-user {
  font-size: 14px;
  color: #111827;
  font-weight: 500;
}
.admin-main {
  background: #f4f6f9;
  padding: 20px;
}
</style>
