import { createRouter, createWebHistory } from 'vue-router'
import AdminLayout from '@/layout/AdminLayout.vue'
import DashboardView from '@/views/dashboard/DashboardView.vue'
import ModulePlaceholderView from '@/views/common/ModulePlaceholderView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: AdminLayout,
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', component: DashboardView, meta: { title: '数据统计' } },
        { path: 'system/accounts', component: ModulePlaceholderView, meta: { title: '账号管理' } },
        { path: 'parking/lots', component: ModulePlaceholderView, meta: { title: '停车场列表' } },
        { path: 'parking/spaces', component: ModulePlaceholderView, meta: { title: '车位管理' } },
        { path: 'parking/visualization', component: ModulePlaceholderView, meta: { title: '车位可视化' } },
        { path: 'parking/charge-rules', component: ModulePlaceholderView, meta: { title: '计费规则' } },
        { path: 'vehicle/list', component: ModulePlaceholderView, meta: { title: '车辆列表' } },
        { path: 'vehicle/gate-ocr', component: ModulePlaceholderView, meta: { title: '停车场进出识别' } },
        { path: 'order/records', component: ModulePlaceholderView, meta: { title: '停车记录' } },
        { path: 'order/record-analytics', component: ModulePlaceholderView, meta: { title: '停车记录分析' } },
        { path: 'order/list', component: ModulePlaceholderView, meta: { title: '停车订单' } },
        { path: 'order/analytics', component: ModulePlaceholderView, meta: { title: '订单数据分析' } },
        { path: 'order/payments', component: ModulePlaceholderView, meta: { title: '支付记录' } },
        { path: 'order/reservations', component: ModulePlaceholderView, meta: { title: '车位预约' } },
        { path: 'order/reservation-analytics', component: ModulePlaceholderView, meta: { title: '预约数据分析' } },
        { path: 'member/monthly-cards', component: ModulePlaceholderView, meta: { title: '月卡管理' } },
        { path: 'member/coupons', component: ModulePlaceholderView, meta: { title: '优惠券管理' } },
        { path: 'message/notifications', component: ModulePlaceholderView, meta: { title: '通知管理' } },
        { path: 'message/feedback', component: ModulePlaceholderView, meta: { title: '意见反馈' } }
      ]
    }
  ]
})

export default router
