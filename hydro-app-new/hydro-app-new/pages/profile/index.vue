<template>
  <view class="pg">

    <!-- 名片区 — 点击进入个人资料 -->
    <view class="card" style="display:flex;align-items:center;gap:16px;margin:0 16px 16px" @tap="goDetail">
      <view v-if="u.avatar" style="width:72px;height:72px;border-radius:50%;overflow:hidden;flex-shrink:0"><image :src="u.avatar" mode="aspectFill" style="width:72px;height:72px" /></view>
      <view v-else style="width:72px;height:72px;border-radius:50%;background:linear-gradient(135deg,#6366f1,#06b6d4);display:flex;align-items:center;justify-content:center;flex-shrink:0">
        <text style="font-size:30px;font-weight:800;color:#fff">{{ (u.realName || u.username || '?')[0] }}</text>
      </view>
      <view style="flex:1">
        <text class="section-title-sm" style="display:block">{{ u.realName || u.username }}</text>
        <text class="text-aux mt-4" style="display:block">{{ role }}</text>
        <view class="row g-6 mt-4">
          <text class="text-micro" :style="{color:u.phone?'var(--text-secondary)':'var(--yellow)'}">{{ u.phone || '未绑定手机' }}</text>
        </view>
      </view>
      <text style="font-size:20px;color:var(--text-tertiary)">›</text>
    </view>

    <!-- 快捷入口 -->
    <view class="px-16 mb-16" style="position:relative;z-index:1">
      <text class="text-micro mb-8" style="display:block">功能</text>
      <view style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
        <view v-for="m in menus" :key="m.path" class="card" style="padding:16px 10px;text-align:center" @tap="onNav(m)">
          <image :src="iconPath(m.icon)" mode="aspectFit" style="width:24px;height:24px;display:block;margin:0 auto 6px" />
          <text class="text-micro">{{ m.label }}</text>
        </view>
      </view>
    </view>

    <!-- 退出 -->
    <view style="text-align:center;padding:16px 0" @tap="confirmLogout">
      <text style="color:var(--red);font-size:14px">退出登录</text>
    </view>

    <CustomTabBar />
  </view>
</template>

<script>
import { ROLES, getWorkspace } from '@/common/role.js'
import { icon } from '@/common/icons.js'
import CustomTabBar from '@/components/CustomTabBar.vue'

var MENUS = {
  driver: [
    {icon:'task',label:'我的任务',path:'/pages/tasks/index',isTab:true},
    {icon:'vehicle',label:'车辆状态',path:'/pages/vehicle/index',isTab:true},
    {icon:'alert',label:'预警消息',path:'/pages/alerts/index',isTab:true},
    {icon:'message',label:'消息中心',path:'/pages/messages/index'},
    {icon:'scan',label:'扫码交接',path:'/pages/scan/index'},
    {icon:'exception',label:'异常上报',path:'/pages/exception/index'}
  ],
  warehouse: [
    {icon:'warehouse',label:'仓管待办',path:'/pages/warehouse/index',isTab:true},
    {icon:'facility',label:'设施监控',path:'/pages/facility/index',isTab:true},
    {icon:'alert',label:'预警消息',path:'/pages/alerts/index',isTab:true},
    {icon:'message',label:'消息中心',path:'/pages/messages/index'},
    {icon:'scan',label:'扫码交接',path:'/pages/scan/index'}
  ],
  dispatcher: [
    {icon:'alert',label:'预警监控',path:'/pages/alerts/index',isTab:true},
    {icon:'vehicle',label:'车辆状态',path:'/pages/vehicle/index',isTab:true},
    {icon:'message',label:'消息中心',path:'/pages/messages/index'},
    {icon:'exception',label:'异常上报',path:'/pages/exception/index'}
  ]
}

export default {
  components: { CustomTabBar },
  data() { return { u: {}, menus: [] } },
  computed: { role() { var rc = this.u.roleCode, r = ROLES[rc]; return r ? r.label : (rc || '驾驶员') } },
  onShow() { try { this.u = JSON.parse(uni.getStorageSync('userInfo') || '{}') } catch { this.u = {} }; this.menus = MENUS[getWorkspace()] || MENUS.driver },
  methods: {
    iconPath(name) { return icon(name) },
    goDetail() { uni.navigateTo({ url: '/pages/profile-detail/index' }) },
    onNav(m) { if (m.isTab) uni.reLaunch({ url: m.path }); else uni.navigateTo({ url: m.path }) },
    confirmLogout() {
      var self = this
      uni.showModal({ title: '退出登录', content: '确定要退出当前账号吗？', confirmText: '退出', confirmColor: '#f43f5e', success: function(res) { if (res.confirm) self.logout() } })
    },
    logout() { uni.removeStorageSync('token'); uni.removeStorageSync('userInfo'); uni.reLaunch({ url: '/pages/login/index' }) }
  }
}
</script>

<style scoped>
.row { display: flex; align-items: center; }
.g-6 { gap: 6px; }
.mt-4 { margin-top: 4px; } .mb-16 { margin-bottom: 16px; }
</style>