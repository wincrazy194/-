<template>
  <view class="page">
    <view class="px-16 mb-12" style="position:relative;z-index:1">
      <view class="row-bt mb-8">
        <text class="page-title">我的任务</text>
        <view class="row g-6"><view class="status-dot online"></view><text class="text-micro">在线</text></view>
      </view>

      <!-- 核心统计：脱离卡片 -->
      <view class="row-bt" style="align-items:flex-end">
        <view @tap="setFilter('ALL')">
          <text class="data-xl" :style="{color:filter==='ALL'?'var(--text-primary)':'#60a5fa'}">{{ tasks.length }}</text>
          <text class="text-aux mt-4" style="display:block" :style="{color:filter==='ALL'?'var(--text-secondary)':'#60a5fa'}">全部任务</text>
        </view>
        <view class="row g-8">
          <view @tap="setFilter('PENDING')" style="border-radius:8px;padding:6px 12px;text-align:center" :style="{background:filter==='PENDING'?'rgba(251,191,36,0.18)':'rgba(251,191,36,0.08)'}">
            <text class="data-md" style="color:var(--yellow);font-size:20px">{{ cnt.pending || 0 }}</text>
            <text class="text-micro" style="display:block;color:var(--yellow)">待执行</text>
          </view>
          <view @tap="setFilter('DOING')" style="border-radius:8px;padding:6px 12px;text-align:center" :style="{background:filter==='DOING'?'rgba(99,102,241,0.18)':'rgba(99,102,241,0.08)'}">
            <text class="data-md" style="color:var(--accent);font-size:20px">{{ cnt.doing || 0 }}</text>
            <text class="text-micro" style="display:block;color:var(--accent)">进行中</text>
          </view>
          <view @tap="setFilter('DONE')" style="border-radius:8px;padding:6px 12px;text-align:center" :style="{background:filter==='DONE'?'rgba(52,211,153,0.18)':'rgba(52,211,153,0.08)'}">
            <text class="data-md" style="color:var(--green);font-size:20px">{{ cnt.done || 0 }}</text>
            <text class="text-micro" style="display:block;color:var(--green)">已完成</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 焦点任务 -->
    <view v-if="focal" class="card" style="margin:0 16px 12px" @tap="openDetail(focal)">
      <view class="row-bt mb-8">
        <text class="section-title-sm" style="margin:0">{{ focal.displayNo || focal.orderNo }}</text>
        <view class="tag" :class="tagCls(focal.stateMachine)">{{ st(focal.stateMachine) }}</view>
      </view>
      <text class="text-aux mb-12" style="display:block">{{ focal.cargoDesc || focal.goodsType }}</text>

      <view style="background:rgba(255,255,255,0.03);border-radius:8px;padding:12px;margin-bottom:12px">
        <view class="row g-8 mb-6"><view style="width:8px;height:8px;border-radius:50%;background:var(--green);flex-shrink:0"></view><text class="text-aux">{{ focal.startAddress }}</text></view>
        <view class="prog" style="margin:4px 0"><view class="prog-fill" :style="{ width: owPct(focal)+'%' }"></view></view>
        <view class="row g-8 mt-6"><view style="width:8px;height:8px;border-radius:50%;background:var(--red);flex-shrink:0"></view><text class="text-aux">{{ focal.endAddress }}</text></view>
      </view>
      <view v-if="focal.stateMachine === 'ON_WAY'" class="row-bt mb-8">
        <text class="text-micro">{{ owPct(focal) }}% · {{ city(focal) }}</text>
        <text class="text-micro text-accent" style="font-weight:600">{{ eta(focal) }}</text>
      </view>
      <view class="row-bt mb-12">
        <text class="text-micro" v-if="focal.plateNo">🚛 {{ focal.plateNo }}</text>
        <text class="text-micro">{{ fmt(focal.updateTime) }}</text>
      </view>
      <view v-if="actions(focal).length" style="display:flex;gap:8px">
        <view v-for="a in actions(focal)" :key="a.label" :class="a.cls" style="flex:1;height:44px;font-size:14px" @tap.stop="a.cb"><text>{{ a.label }}</text></view>
      </view>
    </view>

    <!-- 间隙 -->
    <view v-if="focal && rest.length" style="height:4px"></view>

    <!-- 其他任务 -->
    <view v-if="rest.length" style="position:relative;z-index:1">
      <text class="text-micro px-16 mb-8" style="display:block">其他任务</text>
      <view v-for="t in rest" :key="t.id" class="list-row tappable" @tap="openDetail(t)">
        <view class="row g-8" style="flex:1">
          <view :style="{width:'6px',height:'6px',borderRadius:'50%',background:t.stateMachine==='DISPATCHED'?'var(--yellow)':t.stateMachine==='FINISHED'?'var(--green)':'var(--accent)'}"></view>
          <text class="text-aux">{{ t.displayNo || t.orderNo }}</text>
          <text class="text-micro">{{ t.cargoDesc || t.goodsType }}</text>
        </view>
        <view class="row g-6">
          <view class="tag" :class="tagCls(t.stateMachine)" style="font-size:10px;padding:2px 8px">{{ st(t.stateMachine) }}</view>
          <text style="color:var(--text-tertiary);font-size:16px">›</text>
        </view>
      </view>
    </view>

    <view class="offline-bar" v-if="offlineList.length" @tap="flushOffline" style="position:relative;z-index:1">
      <text class="text-micro" style="color:var(--yellow)">📡 {{ offlineList.length }} 项离线暂存，点击同步</text>
    </view>

    <view v-if="!tasks.length" class="empty-state"><view class="empty-box"><text class="empty-icon">📦</text><text class="empty-text">暂无任务</text></view></view>

    <CustomTabBar />
  </view>
</template>

<script>
import request from '@/common/request.js'
import { mockDriverTasks } from '@/common/mock.js'
import { getPending, flush } from '@/common/offline-queue.js'
import { createPoller } from '@/common/poller.js'
import CustomTabBar from '@/components/CustomTabBar.vue'

var SM = { DISPATCHED: '待执行', LOADING: '装货中', ON_WAY: '运输中', UNLOADING: '卸货中', FINISHED: '已完成', CANCELLED: '已取消' }
var SC = { DISPATCHED: 'pending', LOADING: 'doing', ON_WAY: 'doing', UNLOADING: 'doing', FINISHED: 'done' }

export default {
  components: { CustomTabBar },
  data() { return { tasks: [], offlineList: [], filter: 'ALL' } },
  computed: {
    // 焦点任务：第一个执行中的
    focal() {
      var doing = this.tasks.filter(function(t) { return ['LOADING','ON_WAY','UNLOADING'].includes(t.stateMachine) })
      if (doing.length) return doing[0]
      var pending = this.tasks.filter(function(t) { return t.stateMachine === 'DISPATCHED' })
      if (pending.length) return pending[0]
      return null
    },
    // 其余任务（按筛选条件过滤）
    rest() {
      var self = this
      var list = this.tasks.filter(function(t) { return !self.focal || t.id !== self.focal.id })
      if (this.filter === 'PENDING') list = list.filter(function(t) { return t.stateMachine === 'DISPATCHED' })
      if (this.filter === 'DOING') list = list.filter(function(t) { return ['LOADING','ON_WAY','UNLOADING'].includes(t.stateMachine) })
      if (this.filter === 'DONE') list = list.filter(function(t) { return t.stateMachine === 'FINISHED' })
      return list
    },
    cnt() {
      var t = this.tasks
      return {
        total: t.length,
        pending: t.filter(function(x) { return x.stateMachine === 'DISPATCHED' }).length,
        doing: t.filter(function(x) { return ['LOADING','ON_WAY','UNLOADING'].includes(x.stateMachine) }).length,
        done: t.filter(function(x) { return x.stateMachine === 'FINISHED' }).length
      }
    }
  },
  created() { this._poller = createPoller(this.fetch, 30) },
  onShow() { this.fetch(); this._poller.start(); this.offlineList = getPending() },
  onHide() { this._poller.stop() },
  beforeDestroy() { this._poller.stop() },
  onPullDownRefresh() { this.fetch().finally(function() { uni.stopPullDownRefresh() }) },
  methods: {
    st(s) { return SM[s] || s },
    tagCls(s) { return 'tag-' + (SC[s] || 'default') },
    setFilter(f) { this.filter = this.filter === f ? 'ALL' : f },
    fmt(t) { if (!t) return ''; var d = new Date(t); return (d.getMonth()+1)+'/'+d.getDate()+' '+String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0') },
    owPct(t) { return t.updateTime ? Math.min(99, Math.round((Date.now() - new Date(t.updateTime).getTime()) / 14400000 * 100)) : 50 },
    eta(t) { var h = Math.max(0, 4 - (Date.now() - new Date(t.updateTime).getTime()) / 3600000); return h <= 0 ? '即将到达' : ('约' + Math.round(h) + 'h') },
    city(t) { var s = (t.startAddress || '').slice(0,2), e = (t.endAddress || '').slice(0,2), m = { '杭州': '嘉兴', '北京': '廊坊', '南京': '滁州', '成都': '内江', '上海': '昆山', '广州': '东莞' }; for (var k in m) { if (s.includes(k) && e !== k) return m[k] } return '运输中' },
    actions(t) {
      var a = []
      if (t.stateMachine === 'DISPATCHED' || t.stateMachine === 'UNLOADING') {
        a.push({ label: '出示二维码', cls: 'btn-primary', cb: function() { this.openDetail(t) }.bind(this) })
        a.push({ label: '一键导航', cls: 'btn-ghost', cb: function() { this.openDetail(t) }.bind(this) })
      }
      if (t.stateMachine === 'LOADING' || t.stateMachine === 'ON_WAY') {
        a.push({ label: '扫码', cls: 'btn-primary', cb: function() { this.goScan(t) }.bind(this) })
        a.push({ label: '一键导航', cls: 'btn-ghost', cb: function() { this.openDetail(t) }.bind(this) })
      }
      return a
    },
    openDetail(t) { uni.navigateTo({ url: '/pages/task-detail/index?id=' + t.id }) },
    goScan(t) { uni.navigateTo({ url: '/pages/scan/index?orderId=' + t.id + '&orderNo=' + t.orderNo + '&displayNo=' + (t.displayNo || '') }) },
    async fetch() {
      try { var r = await request.get('/order/my-tasks', { params: { page: 1, size: 30 } }); this.tasks = (r.data && r.data.records) || (Array.isArray(r.data) ? r.data : []) }
      catch { this.tasks = [] }
      if (!this.tasks.length) this.tasks = mockDriverTasks
    },
    async flushOffline() { uni.showLoading({ title: '同步中...' }); await flush(); uni.hideLoading(); this.offlineList = getPending(); this.fetch(); if (!this.offlineList.length) uni.showToast({ title: '全部同步成功', icon: 'success' }) }
  }
}
</script>

<style scoped>
</style>
