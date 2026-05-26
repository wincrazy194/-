<template>
  <view class="pg">
    <view class="row-bt px-16 mb-16" style="position:relative;z-index:1">
      <text class="page-title">预警消息</text>
      <view class="row g-6 tappable" @tap="goMessages"><image src="/static/icons/icon-inbox.svg" mode="aspectFit" style="width:22px;height:22px" /><text class="text-aux text-accent">消息</text><view v-if="unreadMsgCount" style="min-width:18px;height:18px;border-radius:9px;background:var(--red);display:flex;align-items:center;justify-content:center;padding:0 5px"><text style="font-size:10px;color:#fff;font-weight:700">{{ unreadMsgCount > 99 ? '99+' : unreadMsgCount }}</text></view></view>
    </view>

    <!-- 时间线 -->
    <view class="timeline px-16" v-if="alarms.length" style="position:relative;z-index:1">
      <!-- 今天 -->
      <view v-if="todayAlarms.length">
        <view class="tl-day">今天</view>
        <view v-for="a in todayAlarms" :key="a.id" class="tl-item tappable" @tap="goDetail(a)">
          <view class="tl-dot" :class="a.alarmLevel>=2?'red':a.alarmLevel===1?'yellow':'blue'"></view>
          <text class="text-aux" style="font-weight:600;color:var(--text-primary);display:block">{{ a.alarmContent }}</text>
          <view class="row-bt mt-6">
            <text class="text-micro">{{ fmt(a.createTime) }}<text v-if="a.location"> · 📍 {{ a.location }}</text></text>
            <text class="text-micro" :style="{color:a.status===0?'var(--yellow)':'var(--text-tertiary)',fontWeight:600}">{{ a.status===0?'待处理':a.status===1?'已处理':'已忽略' }}</text>
          </view>
        </view>
      </view>

      <!-- 更早 -->
      <view v-if="olderAlarms.length" class="mt-20">
        <view class="tl-day">更早</view>
        <view v-for="a in olderAlarms" :key="a.id" class="tl-item tappable" @tap="goDetail(a)">
          <view class="tl-dot" :class="a.alarmLevel>=2?'red':a.alarmLevel===1?'yellow':'blue'"></view>
          <text class="text-aux" style="display:block">{{ a.alarmContent }}</text>
          <view class="row-bt mt-4">
            <text class="text-micro">{{ fmt(a.createTime) }}</text>
            <text class="text-micro" style="color:var(--text-tertiary)">{{ a.status===0?'待处理':a.status===1?'已处理':'已忽略' }}</text>
          </view>
        </view>
      </view>
    </view>

    <view v-else class="empty-state"><view class="empty-box"><text class="empty-icon">🔔</text><text class="empty-text">暂无预警</text></view></view>

    <CustomTabBar />
  </view>
</template>

<script>
import request from '@/common/request.js'
import { mockAlarms } from '@/common/mock.js'
import { getUserId } from '@/common/role.js'
import { createPoller } from '@/common/poller.js'
import CustomTabBar from '@/components/CustomTabBar.vue'

export default {
  components: { CustomTabBar },
  data() { return { alarms: [], unreadMsgCount: 0 } },
  computed: {
    todayAlarms() {
      var today = new Date(); today.setHours(0, 0, 0, 0)
      return this.alarms.filter(function(a) { return new Date(a.createTime) >= today })
    },
    olderAlarms() {
      var today = new Date(); today.setHours(0, 0, 0, 0)
      return this.alarms.filter(function(a) { return new Date(a.createTime) < today })
    }
  },
  created() { this._poller = createPoller(this.fetch, 30) },
  onShow() { this.fetch(); this.fetchUnreadCount(); this._poller.start() },
  onHide() { this._poller.stop() },
  beforeDestroy() { this._poller.stop() },
  onPullDownRefresh() { this.fetch().finally(function() { uni.stopPullDownRefresh() }) },
  methods: {
    fmt(t) { if (!t) return ''; var d = new Date(t); return (d.getMonth()+1)+'/'+d.getDate()+' '+String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0') },
    goMessages() { uni.navigateTo({ url: '/pages/messages/index' }) },
    goDetail(a) { getApp().globalData._alarmCache = a; uni.navigateTo({ url: '/pages/alarm-detail/index?id=' + a.id }) },
    async fetch() { try { var r = await request.get('/alarm/list', { params: { page: 1, size: 30 } }); var d = r.data; this.alarms = (d && d.records) ? d.records : (Array.isArray(d) ? d : []) } catch { this.alarms = [] }; if (!this.alarms.length) this.alarms = mockAlarms },
    async fetchUnreadCount() { try { var r = await request.get('/notification/in-app/unread-count', { params: { userId: getUserId() } }); this.unreadMsgCount = r.data || 0 } catch {} }
  }
}
</script>

<style>
.row-bt { display: flex; justify-content: space-between; align-items: center; }
.mt-4 { margin-top: 4px; } .mt-6 { margin-top: 6px; } .mt-20 { margin-top: 20px; } .mb-16 { margin-bottom: 16px; }
</style>
