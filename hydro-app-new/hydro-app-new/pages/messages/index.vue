<template>
  <view class="pg">

    <view class="row-bt px-16 mb-14" style="position:relative;z-index:1">
      <text class="page-title">消息中心</text>
      <text class="text-micro text-accent" style="font-weight:600" @tap="markAllRead" v-if="unread>0">全部已读</text>
    </view>

    <!-- 筛选 -->
    <view class="row g-20 px-16 mb-14" style="position:relative;z-index:1">
      <text v-for="f in filters" :key="f.key" class="text-aux" :style="{color:filter===f.key?'var(--accent-text)':'var(--text-tertiary)',fontWeight:filter===f.key?600:400}" @tap="filter=f.key">{{ f.label }}{{ f.key==='ALL'&&unread>0?' '+unread:'' }}</text>
    </view>

    <!-- 消息列表 -->
    <view v-if="filtered.length" style="position:relative;z-index:1">
      <!-- 第一条卡片突出 -->
      <view class="card" style="margin:0 16px 16px" @tap="openMsg(filtered[0])" @longpress="openMsg(filtered[0])" v-if="filtered[0]">
        <view class="row g-8 mb-6"><image :src="typeIcon(filtered[0].msgType)" mode="aspectFit" style="width:20px;height:20px;flex-shrink:0;opacity:0.7" /><text class="text-aux" style="font-weight:600">{{ filtered[0].title || '消息通知' }}</text></view>
        <text class="text-aux mb-8" style="display:block;line-height:1.6;word-break:break-all">{{ filtered[0].content || '' }}</text>
        <view class="row-bt"><view v-if="!filtered[0].isRead" style="width:6px;height:6px;border-radius:50%;background:var(--accent)"></view><text class="text-micro">{{ fmt(filtered[0].createTime) }}</text></view>
      </view>

      <!-- 其余行 -->
      <view v-for="m in filtered.slice(1)" :key="m.id" class="list-row" @tap="openMsg(m)" @longpress="openMsg(m)" :style="!m.isRead?'border-left:2px solid var(--accent);padding-left:14px':''">
        <view style="flex:1">
          <view class="row g-6 mb-4"><image :src="typeIcon(m.msgType)" mode="aspectFit" style="width:16px;height:16px;flex-shrink:0;opacity:0.5" /><text class="text-aux" style="font-weight:600">{{ m.title || '消息通知' }}</text></view>
          <text class="text-micro" style="display:block;line-height:1.5;word-break:break-all">{{ m.content || '' }}</text>
        </view>
        <view style="flex-shrink:0;margin-left:12px">
          <view v-if="!m.isRead" style="width:6px;height:6px;border-radius:50%;background:var(--accent);margin-bottom:4px"></view>
          <text class="text-micro">{{ fmt(m.createTime) }}</text>
        </view>
      </view>
    </view>

    <view v-else class="empty-state"><view class="empty-box"><text class="empty-icon">📬</text><text class="empty-text">暂无消息</text></view></view>

    <!-- Sheet -->
    <view class="sheet-mask" v-if="selected" @tap="selected=null">
      <view class="sheet" @tap.stop @touchmove.stop.prevent
        @touchstart="sheetTS=$event.touches[0].clientY"
        @touchend="sheetTE">
        <!-- 拖拽条 -->
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>

        <!-- 来源信息 -->
        <view class="row-bt mb-6">
          <view class="row g-8">
            <image :src="typeIcon(selected.msgType)" mode="aspectFit" style="width:20px;height:20px;flex-shrink:0;opacity:0.8" />
            <text class="text-aux" style="font-weight:600">{{ typeLabel(selected.msgType) }}</text>
          </view>
          <text class="text-micro">{{ fmt(selected.createTime) }}</text>
        </view>

        <!-- 内容卡片 -->
        <view style="background:rgba(255,255,255,0.04);border-radius:10px;padding:14px;margin-bottom:20px">
          <text class="section-title-sm" style="display:block;margin-bottom:8px">{{ selected.title || '消息通知' }}</text>
          <text class="text-aux" style="display:block;line-height:1.7;word-break:break-all">{{ selected.content || '' }}</text>
        </view>

        <!-- 操作按钮 -->
        <view v-if="!selected.isRead" class="btn-primary" style="height:46px;font-size:15px;margin-bottom:16px" @tap="markRead(selected)">标记已读</view>
        <view v-if="!selected.isRead" style="display:flex;justify-content:center;gap:32px;margin-bottom:4px">
          <text style="color:var(--text-tertiary);font-size:14px;padding:8px" @tap="selected=null">取消</text>
          <text style="color:var(--red);font-size:14px;padding:8px" @tap="delMsg(selected)">删除</text>
        </view>
        <view v-else style="display:flex;justify-content:center;gap:32px">
          <text style="color:var(--text-tertiary);font-size:14px;padding:8px" @tap="selected=null">关闭</text>
          <text style="color:var(--red);font-size:14px;padding:8px" @tap="delMsg(selected)">删除</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import request from '@/common/request.js'
import { getUserId } from '@/common/role.js'
import { createPoller } from '@/common/poller.js'
import { mockMessages } from '@/common/mock.js'

var TYPE_ICONS = { ORDER: '/static/icons/icon-msg-order.svg', ALARM: '/static/icons/icon-msg-alarm.svg', SYSTEM: '/static/icons/icon-msg-system.svg', DEMAND: '/static/icons/icon-msg-demand.svg', CERTIFICATE: '/static/icons/icon-msg-certificate.svg' }

export default {
  data() { return { msgs: [], filter: 'ALL', unread: 0, selected: null, sheetTS: 0 } },
  computed: {
    filters() { return [{ key: 'ALL', label: '全部' }, { key: 'ORDER', label: '订单' }, { key: 'ALARM', label: '告警' }, { key: 'SYSTEM', label: '系统' }] },
    filtered() { return this.filter === 'ALL' ? this.msgs : this.msgs.filter(function(m) { return m.msgType === this.filter }.bind(this)) }
  },
  created() { this._poller = createPoller(this.fetch, 30) },
  onShow() { this.fetch(); this._poller.start() },
  onHide() { this._poller.stop() },
  beforeDestroy() { this._poller.stop() },
  onPullDownRefresh() { this.fetch().finally(function() { uni.stopPullDownRefresh() }) },
  methods: {
    typeIcon(t) { return TYPE_ICONS[t] || '' },
    typeLabel(t) { var m = { ORDER: '订单消息', ALARM: '告警消息', SYSTEM: '系统通知', DEMAND: '需求消息', CERTIFICATE: '证书提醒' }; return m[t] || '消息通知' },
    fmt(t) { if (!t) return ''; var d = new Date(t), now = Date.now(), diff = now - d.getTime(); if (diff < 60000) return '刚刚'; if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'; if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'; return (d.getMonth()+1)+'/'+d.getDate() },
    sheetTE() { var dy = (arguments[0] && arguments[0].changedTouches ? arguments[0].changedTouches[0].clientY : 0) - this.sheetTS; if (dy > 80) this.selected = null },
    openMsg(m) { this.selected = m },
    async fetch() {
      try {
        var uid = getUserId()
        var r = await request.get('/notification/in-app', { params: { userId: uid } })
        var d = r.data
        this.msgs = (d && d.records) ? d.records : (Array.isArray(d) ? d : [])
        this.msgs.forEach(function(m) { if (m.read !== undefined && m.isRead === undefined) m.isRead = m.read })
        if (!this.msgs.length) this.msgs = mockMessages.map(function(m) { return { ...m } })
      } catch {
        this.msgs = mockMessages.map(function(m) { return { ...m } })
      }
      try {
        var ur = await request.get('/notification/in-app/unread-count', { params: { userId: getUserId() } })
        this.unread = ur.data || this.msgs.filter(function(m) { return !m.isRead }).length
      } catch {
        this.unread = this.msgs.filter(function(m) { return !m.isRead }).length
      }
    },
    async markRead(m) { try { await request.post('/notification/in-app/read', null, { params: { userId: getUserId(), messageId: m.id || m.msgId } }) } catch {}; m.isRead = true; this.unread = Math.max(0, this.unread - 1) },
    async markAllRead() { try { await request.post('/notification/in-app/read-all') } catch {}; this.msgs.forEach(function(m) { m.isRead = true }); this.unread = 0; uni.showToast({ title: '已全部已读', icon: 'success' }) },
    async delMsg(m) { try { await request.delete('/notification/in-app/' + (m.id || m.msgId)) } catch {}; this.msgs = this.msgs.filter(function(x) { return x !== m }); this.selected = null; if (!m.isRead) this.unread = Math.max(0, this.unread - 1) }
  }
}
</script>

<style scoped>
.row { display: flex; align-items: center; } .row-bt { display: flex; justify-content: space-between; align-items: center; }
.g-6 { gap: 6px; } .g-8 { gap: 8px; } .g-20 { gap: 20px; }
.mb-4 { margin-bottom: 4px; } .mb-12 { margin-bottom: 12px; } .mb-14 { margin-bottom: 14px; } .mb-16 { margin-bottom: 16px; }
.sheet-mask { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.6); z-index: 1000; display: flex; align-items: flex-end; justify-content: center; }
.sheet { width: 100%; background: var(--surface); border-radius: 16px 16px 0 0; padding: 24px 20px 40px; }
</style>