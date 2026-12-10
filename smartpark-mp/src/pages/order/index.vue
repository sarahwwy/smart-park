<template>
  <view class="container">
    <view class="card">
      <text class="title">停车订单</text>
      <text class="desc">支持查看全部 / 待支付 / 已支付 / 已取消 / 已退款订单，支持钱包余额与模拟微信支付确认。</text>
    </view>
  </view>
</template>

<style scoped>
.container {
  padding: 24rpx;
}
.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 32rpx;
}
.title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  margin-bottom: 12rpx;
}
.desc {
  font-size: 26rpx;
  color: #6b7280;
}
</style>
