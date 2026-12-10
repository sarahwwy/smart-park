import { createRouter, createWebHistory } from 'vue-router'
import AdminLayout from '@/layout/AdminLayout.vue'
import LoginView from '@/views/login/LoginView.vue'
import DashboardView from '@/views/dashboard/DashboardView.vue'
import ParkingLotsView from '@/views/parking/ParkingLotsView.vue'
import ParkingSpacesView from '@/views/parking/ParkingSpacesView.vue'
import SpaceVisualizationView from '@/views/parking/SpaceVisualizationView.vue'
import ChargeRulesView from '@/views/parking/ChargeRulesView.vue'
import AccountsView from '@/views/system/AccountsView.vue'
import VehiclesView from '@/views/vehicle/VehiclesView.vue'
import GateOcrView from '@/views/vehicle/GateOcrView.vue'
import PlateAuditView from '@/views/vehicle/PlateAuditView.vue'
import DevicesAndWarningsView from '@/views/iot/DevicesAndWarningsView.vue'
import ParkingRecordsView from '@/views/order/ParkingRecordsView.vue'
import RecordAnalyticsView from '@/views/order/RecordAnalyticsView.vue'
import OrdersView from '@/views/order/OrdersView.vue'
import OrderAnalyticsView from '@/views/order/OrderAnalyticsView.vue'
import PaymentsView from '@/views/order/PaymentsView.vue'
import ReservationsView from '@/views/order/ReservationsView.vue'
import ReservationAnalyticsView from '@/views/order/ReservationAnalyticsView.vue'
import MonthlyCardsView from '@/views/member/MonthlyCardsView.vue'
import CouponsView from '@/views/member/CouponsView.vue'
import SharedSpacesView from '@/views/member/SharedSpacesView.vue'
import NotificationsView from '@/views/message/NotificationsView.vue'
import FeedbackView from '@/views/message/FeedbackView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: LoginView, meta: { public: true, title: '管理员登录' } },
    {
      path: '/',
      component: AdminLayout,
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', component: DashboardView, meta: { title: '数据统计' } },
        { path: 'system/accounts', component: AccountsView, meta: { title: '账号管理' } },
        { path: 'parking/lots', component: ParkingLotsView, meta: { title: '停车场列表' } },
        { path: 'parking/spaces', component: ParkingSpacesView, meta: { title: '车位管理' } },
        { path: 'parking/visualization', component: SpaceVisualizationView, meta: { title: '车位可视化' } },
        { path: 'parking/charge-rules', component: ChargeRulesView, meta: { title: '计费规则' } },
        { path: 'vehicle/list', component: VehiclesView, meta: { title: '车辆列表' } },
        { path: 'vehicle/gate-ocr', component: GateOcrView, meta: { title: '停车场进出识别' } },
        { path: 'vehicle/plate-audit', component: PlateAuditView, meta: { title: '识别复核' } },
        { path: 'iot/devices', component: DevicesAndWarningsView, meta: { title: 'IoT 设备与告警' } },
        { path: 'order/records', component: ParkingRecordsView, meta: { title: '停车记录' } },
        { path: 'order/record-analytics', component: RecordAnalyticsView, meta: { title: '停车记录分析' } },
        { path: 'order/list', component: OrdersView, meta: { title: '停车订单' } },
        { path: 'order/analytics', component: OrderAnalyticsView, meta: { title: '订单数据分析' } },
        { path: 'order/payments', component: PaymentsView, meta: { title: '支付记录' } },
        { path: 'order/reservations', component: ReservationsView, meta: { title: '车位预约' } },
        { path: 'order/reservation-analytics', component: ReservationAnalyticsView, meta: { title: '预约数据分析' } },
        { path: 'member/monthly-cards', component: MonthlyCardsView, meta: { title: '月卡管理' } },
        { path: 'member/coupons', component: CouponsView, meta: { title: '优惠券管理' } },
        { path: 'member/shared-spaces', component: SharedSpacesView, meta: { title: '共享车位审核' } },
        { path: 'message/notifications', component: NotificationsView, meta: { title: '通知管理' } },
        { path: 'message/feedback', component: FeedbackView, meta: { title: '意见反馈' } }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('smartpark_admin_token')
  if (!to.meta.public && !token) {
    return '/login'
  }
  return true
})

export default router
