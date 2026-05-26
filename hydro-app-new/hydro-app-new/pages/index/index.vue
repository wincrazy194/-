<template>
  <view class="splash">
    <view style="width:72px;height:72px;border-radius:18px;background:linear-gradient(135deg,#6366f1,#06b6d4);display:inline-flex;align-items:center;justify-content:center">
      <image src="/static/logo.svg" mode="aspectFit" style="width:40px;height:40px" />
    </view>
    <text class="splash-text">氢储运管理平台</text>
    <text class="splash-loading">加载中...</text>
  </view>
</template>

<script>
import { getHomePath } from '@/common/role.js'

export default {
  onLoad() {
    const token = uni.getStorageSync('token')
    if (token) {
      uni.reLaunch({ url: getHomePath() })
    } else {
      setTimeout(() => {
        uni.redirectTo({ url: '/pages/login/index' })
      }, 500)
    }
  }
}
</script>

<style>
.splash {
  min-height: 100vh; display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  background: var(--bg); gap: 16px;
}
.splash-icon {
  width: 72px; height: 72px; border-radius: 16px;
  background: linear-gradient(135deg, #6366f1, #06b6d4);
  color: #fff; font-size: 32px; font-weight: 800;
  display: flex; align-items: center; justify-content: center;
}
.splash-text { font-size: 16px; color: var(--text-secondary); }
.splash-loading { font-size: 12px; color: var(--text-tertiary); }
</style>
