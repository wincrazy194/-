<template>
  <view class="page">
    <!-- Logo -->
    <view style="text-align:center;padding:32px 0 20px">
      <view style="width:72px;height:72px;border-radius:18px;background:linear-gradient(135deg,#6366f1,#06b6d4);display:inline-flex;align-items:center;justify-content:center">
        <image src="/static/logo.svg" mode="aspectFit" style="width:40px;height:40px" />
      </view>
      <text class="section-title-sm mt-16" style="display:block">氢储运管理平台</text>
      <text class="text-micro mt-6" style="display:block">版本 {{ version }}</text>
    </view>

    <!-- 信息列表 -->
    <view class="px-16 mb-16">
      <view class="card" style="padding:0">
        <view class="set-row">
          <text class="text-aux">应用名称</text>
          <text class="text-aux" style="color:var(--text-tertiary)">氢储运管理平台</text>
        </view>
        <view class="set-row">
          <text class="text-aux">版本号</text>
          <text class="text-aux" style="color:var(--text-tertiary)">V{{ version }}</text>
        </view>
        <view class="set-row">
          <text class="text-aux">技术框架</text>
          <text class="text-aux" style="color:var(--text-tertiary)">uni-app + Vue 3</text>
        </view>
        <view class="set-row">
          <text class="text-aux">后端版本</text>
          <text class="text-aux" style="color:var(--text-tertiary)">Spring Boot 3.2.5</text>
        </view>
      </view>
    </view>

    <!-- 版权 -->
    <view style="text-align:center;padding:24px 16px">
      <text class="text-micro" style="display:block;line-height:1.8">氢储运智能协同平台 V2.0</text>
      <text class="text-micro" style="display:block;color:var(--text-tertiary);margin-top:4px">数智驱动 · 全链条安全管控</text>
      <text class="text-micro" style="display:block;color:var(--text-tertiary);margin-top:16px">© 2026 氢储运管理平台</text>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    var v = '1.0.0'
    try {
      var info = uni.getSystemInfoSync()
      if (info.appVersion) v = info.appVersion
    } catch (e) {}
    return { version: v }
  }
}
</script>

<style scoped>
.mt-6 { margin-top: 6px; } .mt-16 { margin-top: 16px; } .mb-16 { margin-bottom: 16px; }
.set-row { display: flex; justify-content: space-between; align-items: center; padding: 14px 16px; border-bottom: 1px solid var(--divider); }
.set-row:last-child { border-bottom: none; }
</style>