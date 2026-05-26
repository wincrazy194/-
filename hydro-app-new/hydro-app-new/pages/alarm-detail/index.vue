<template>
  <view class="page">
    <view v-if="alarm" class="px-16">
      <!-- 告警级别 + 状态 -->
      <view class="row-bt mb-16">
        <view class="row g-8">
          <view style="width:14px;height:14px;border-radius:50%;flex-shrink:0" :style="{background:alarm.alarmLevel>=2?'var(--red)':alarm.alarmLevel===1?'var(--yellow)':'var(--accent)'}"></view>
          <text class="section-title-sm">{{ levelLabel(alarm.alarmLevel) }}</text>
        </view>
        <view class="tag" :class="alarm.status===0?'tag-yellow':alarm.status===1?'tag-green':'tag-default'">{{ alarm.status===0?'待处理':alarm.status===1?'已处理':'已忽略' }}</view>
      </view>

      <!-- 告警内容 -->
      <view class="card mb-16">
        <text class="text-aux" style="line-height:1.7;display:block">{{ alarm.alarmContent }}</text>
      </view>

      <!-- 告警数值对比 -->
      <view class="card mb-16" v-if="alarm.alarmValue != null && alarm.thresholdValue != null">
        <text class="text-micro mb-10" style="display:block">告警数值</text>
        <view class="row-bt mb-6">
          <text class="text-micro">当前值</text>
          <text class="data-md" :style="{color:alarm.alarmValue>alarm.thresholdValue?'var(--red)':'var(--green)'}">{{ alarm.alarmValue }}</text>
        </view>
        <view class="row-bt">
          <text class="text-micro">阈值</text>
          <text class="text-aux">{{ alarm.thresholdValue }}</text>
        </view>
        <view class="prog mt-10"><view class="prog-fill" :style="{width:pct+'%',background:alarm.alarmValue>alarm.thresholdValue?'var(--red)':'var(--green)'}"></view></view>
      </view>

      <!-- 详细信息 -->
      <view class="card mb-16">
        <view class="row-bt mb-10"><text class="text-micro">告警类型</text><text class="text-aux">{{ typeLabel(alarm.alarmType) }}</text></view>
        <view class="row-bt mb-10"><text class="text-micro">发生时间</text><view class="row g-4"><image src="/static/icons/icon-clock.svg" mode="aspectFit" style="width:13px;height:13px;opacity:0.5" /><text class="text-aux">{{ fmt(alarm.createTime) }}</text></view></view>
        <view class="row-bt mb-10" v-if="alarm.location"><text class="text-micro">位置</text><view class="row g-4"><image src="/static/icons/icon-location.svg" mode="aspectFit" style="width:14px;height:14px;opacity:0.5" /><text class="text-aux">{{ alarm.location }}</text></view></view>
        <view class="row-bt"><text class="text-micro">处理状态</text><text class="text-aux" :style="{color:alarm.status===0?'var(--yellow)':alarm.status===1?'var(--green)':'var(--text-tertiary)'}">{{ alarm.status===0?'待处理':alarm.status===1?'已处理':'已忽略' }}</text></view>
      </view>

      <!-- 处理记录 — 已处理/已忽略时展示 -->
      <view class="card mb-16" v-if="alarm.status!==0 && (alarm.handleTime || alarm.handlerRemark)">
        <text class="text-micro mb-10" style="display:block">处理记录</text>
        <view class="row-bt mb-6" v-if="alarm.handleTime"><text class="text-micro">处理时间</text><text class="text-aux">{{ fmt(alarm.handleTime) }}</text></view>
        <view v-if="alarm.handlerRemark"><text class="text-micro mb-4" style="display:block">备注</text><text class="text-aux">{{ alarm.handlerRemark }}</text></view>
      </view>

      <!-- 备注输入 -->
      <view class="card mb-16" v-if="alarm.status===0">
        <text class="text-micro mb-8" style="display:block">处理备注（选填）</text>
        <textarea v-model="remark" class="remark-input" placeholder="输入处理说明..." placeholder-style="color:#475569" :maxlength="200" />
      </view>

      <!-- 操作按钮 — 仅待处理状态显示 -->
      <view v-if="alarm.status===0" style="display:flex;gap:12px">
        <view class="btn-primary" style="flex:1" @tap="doHandle"><text>{{ submitting ? '处理中...' : '确认处理' }}</text></view>
        <view class="btn-ghost" style="flex:1;height:48px;font-size:15px" @tap="doIgnore"><text>{{ ignoring ? '忽略中...' : '忽略' }}</text></view>
      </view>
    </view>

    <view v-else class="empty-state"><text class="empty-text">加载中...</text></view>
  </view>
</template>

<script>
import request from '@/common/request.js'

var TYPE_MAP = { PRESSURE: '压力异常', TEMP: '温度异常', GPS_DEVIATION: '偏航', SPEED: '超速', BOG: 'BOG蒸发率超标', OTHER: '其他' }

export default {
  data() { return { alarm: null, remark: '', submitting: false, ignoring: false } },
  computed: {
    pct() {
      if (!this.alarm || this.alarm.alarmValue == null || this.alarm.thresholdValue == null || this.alarm.thresholdValue === 0) return 50
      return Math.min(100, this.alarm.alarmValue / this.alarm.thresholdValue * 100)
    }
  },
  onLoad(o) {
    var cached = getApp().globalData._alarmCache
    if (cached && cached.id == o.id) { this.alarm = cached; return }
    this.fetchAlarm(o.id)
  },
  methods: {
    levelLabel(l) { return l >= 2 ? '高级告警' : l === 1 ? '中级告警' : '低级告警' },
    typeLabel(t) { return TYPE_MAP[t] || t || '-' },
    fmt(t) { if (!t) return ''; var d = new Date(t); return (d.getMonth()+1)+'月'+d.getDate()+'日 '+String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0') },
    async fetchAlarm(id) {
      try {
        var r = await request.get('/alarm/list', { params: { page: 1, size: 100 } })
        var records = (r.data && r.data.records) || (Array.isArray(r.data) ? r.data : [])
        this.alarm = records.find(function(a) { return a.id == id }) || null
      } catch {
        uni.showToast({ title: '加载失败', icon: 'none' })
      }
    },
    async doHandle() {
      this.submitting = true
      try {
        await request.post('/alarm/handle/' + this.alarm.id, null, { params: { remark: this.remark || 'App端确认处理' } })
        uni.showToast({ title: '已处理', icon: 'success' })
        var self = this
        setTimeout(function() { uni.navigateBack() }, 800)
      } catch {
        uni.showToast({ title: '操作失败', icon: 'none' })
        this.submitting = false
      }
    },
    async doIgnore() {
      this.ignoring = true
      try {
        await request.post('/alarm/ignore/' + this.alarm.id, null, { params: { remark: this.remark || 'App端忽略' } })
        uni.showToast({ title: '已忽略', icon: 'success' })
        var self = this
        setTimeout(function() { uni.navigateBack() }, 800)
      } catch {
        uni.showToast({ title: '操作失败', icon: 'none' })
        this.ignoring = false
      }
    }
  }
}
</script>

<style scoped>
.row-bt { display: flex; justify-content: space-between; align-items: center; }
.row { display: flex; align-items: center; }
.g-4 { gap: 4px; } .g-8 { gap: 8px; }
.mt-10 { margin-top: 10px; }
.mb-4 { margin-bottom: 4px; } .mb-6 { margin-bottom: 6px; } .mb-8 { margin-bottom: 8px; } .mb-10 { margin-bottom: 10px; } .mb-16 { margin-bottom: 16px; }
.remark-input { width:100%;height:80px;background:var(--surface);border:1px solid var(--border);border-radius:10px;padding:10px 12px;font-size:14px;color:var(--text-primary);box-sizing:border-box; }
</style>