<template>
  <view class="pg">

    <!-- Hero -->
    <view style="padding:60px 16px 36px;position:relative;z-index:1;text-align:center">
      <view style="width:80px;height:80px;border-radius:20px;background:linear-gradient(135deg,#6366f1,#06b6d4);display:inline-flex;align-items:center;justify-content:center">
        <image src="/static/logo.svg" mode="aspectFit" style="width:44px;height:44px" />
      </view>
      <text class="page-title mt-16" style="display:block;text-align:center">氢储运管理平台</text>
      <text class="text-aux mt-6" style="display:block;text-align:center">数智驱动 · 全链条安全管控</text>
    </view>

    <!-- 登录表单 -->
    <view class="card" style="margin:0 16px;background:#1a2332">
      <text class="section-title-sm mb-6" style="display:block;text-align:center">登录</text>
      <text class="text-micro mb-16" style="display:block;text-align:center">请输入凭据以访问控制中心</text>

      <text class="text-micro mb-6" style="display:block">手机号/工号</text>
      <view class="input-wrap"><image src="/static/icon-user.svg" mode="aspectFit" style="width:20px;height:20px;flex-shrink:0;opacity:0.4" /><input v-model="form.username" class="inp" placeholder="请输入手机号/工号" placeholder-style="color:#475569" /></view>

      <text class="text-micro mb-6" style="display:block">登录密码</text>
      <view class="input-wrap"><image src="/static/icon-lock.svg" mode="aspectFit" style="width:20px;height:20px;flex-shrink:0;opacity:0.4" /><input v-model="form.password" class="inp" type="password" placeholder="请输入登录密码" placeholder-style="color:#475569" /></view>

      <view class="btn-primary mt-16" @tap="handleLogin" :style="{opacity:loading?0.5:1}"><text>{{ loading?'验证中...':'进入系统' }}</text></view>
      <text class="text-micro mt-12" style="display:block;text-align:center;color:#334155" @tap="showServerInput = !showServerInput">服务器设置 {{ showServerInput ? '▲' : '▼' }}</text>
      <view v-if="showServerInput" class="input-wrap" style="margin-top:8px"><input v-model="serverIp" class="inp" placeholder="如 192.168.1.100:8080" placeholder-style="color:#475569" @blur="saveServer" /></view>
      <text class="text-micro mt-12" style="display:block;text-align:center;color:#334155">© 2026 氢储运管理平台</text>
    </view>
  </view>
</template>

<script>
import request from '@/common/request.js'
import { getHomePath, getWorkspace } from '@/common/role.js'
import { saveUserInfo } from '@/common/jwt.js'

async function syncProfile(userId) {
  if (!userId) return
  try {
    var r = await request.get('/user/' + userId + '/detail')
    var u = (r.data && r.data.user) || {}
    var stored = {}
    try { stored = JSON.parse(uni.getStorageSync('userInfo') || '{}') } catch (e) {}
    if (u.avatar) stored.avatar = u.avatar
    if (u.phone) stored.phone = u.phone
    if (u.realName) stored.realName = u.realName
    uni.setStorageSync('userInfo', JSON.stringify(stored))
  } catch (e) {}
}

export default {
  data() { return { form: { username: '', password: '' }, loading: false, showServerInput: false, serverIp: '' } },
  onLoad() {
    var saved = uni.getStorageSync('api_base') || ''
    if (saved) this.serverIp = saved.replace('http://','').replace('/api','').replace(':8080','')
  },
  onLoad() { if (uni.getStorageSync('token')) uni.reLaunch({ url: getHomePath() }) },
  methods: {
    async handleLogin() {
      if (!this.form.username) { uni.showToast({ title: '请输入手机号', icon: 'none' }); return }
      if (!this.form.password) { uni.showToast({ title: '请输入密码', icon: 'none' }); return }
      this.loading = true
      try {
        var r = await request.post('/auth/login', null, { params: this.form })
        uni.setStorageSync('token', r.data)
        var info = saveUserInfo(r.data)
        var roleCode = info ? info.roleCode : 'DRIVER'
        var app = getApp(); app.globalData.roleCode = roleCode; app.globalData.workspace = getWorkspace()
        syncProfile(info.id)  // 不await, 先跳转
        uni.reLaunch({ url: getHomePath() })
      } catch {} finally { this.loading = false }
    },
    saveServer() {
      var ip = (this.serverIp || '').trim()
      if (!ip) return
      if (!ip.startsWith('http')) ip = 'http://' + ip
      if (!ip.includes('/api')) ip = ip + '/api'
      uni.setStorageSync('api_base', ip)
    }
  }
}
</script>

<style>
.pg { padding-bottom: 16px; position: fixed; top: 0; left: 0; right: 0; bottom: 0; overflow: hidden; }
</style>
