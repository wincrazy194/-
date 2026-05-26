<template>
  <view class="pg">

    <!-- 状态统计 -->
    <view class="px-16 mb-12" style="position:relative;z-index:1" v-if="stats.length">
      <view style="display:flex;gap:8px">
        <view v-for="s in stats" :key="s.label" class="tag" :class="s.cls" style="font-size:12px;padding:5px 10px" :style="{opacity:statusFilter&&statusFilter!==s.label?0.35:1}" @tap="toggleFilter(s.label)">
          {{ s.label }} {{ s.count }}
        </view>
      </view>
    </view>

    <!-- 搜索 -->
    <view class="px-16 mb-12" style="position:relative;z-index:1" v-if="orders.length">
      <view class="input-wrap" style="margin-bottom:0"><input v-model="keyword" class="inp" placeholder="搜索订单号 / 车牌号" placeholder-style="color:#475569" @input="onSearch" /></view>
    </view>

    <!-- 焦点订单 -->
    <view v-if="focal" class="card" style="margin:0 16px 12px" @tap="goDetail(focal)">
      <view class="row-bt mb-8"><text class="section-title-sm" style="margin:0">{{ focal.displayNo || focal.orderNo }}</text><view class="tag" :class="tagCls(focal.nodeStatus)">{{ focal.nodeStatus }}</view></view>
      <text class="text-aux mb-12" style="display:block">{{ focal.goodsType }} · {{ focal.cargoWeight }}kg</text>
      <view style="background:rgba(255,255,255,0.03);border-radius:8px;padding:12px;margin-bottom:12px">
        <view class="row g-8 mb-4"><view style="width:7px;height:7px;border-radius:50%;background:var(--green);flex-shrink:0"></view><text class="text-aux">{{ focal.startAddress }}</text></view>
        <view class="row g-8"><view style="width:7px;height:7px;border-radius:50%;background:var(--red);flex-shrink:0"></view><text class="text-aux">{{ focal.endAddress }}</text></view>
      </view>
      <view class="row-bt mb-12"><text class="text-micro">{{ focal.plateNo }} · {{ focal.driverName }}</text><text class="text-micro">{{ wait(focal.updateTime) }}</text></view>
      <view v-if="canAct(focal)" style="display:flex;gap:8px">
        <view class="btn-ghost" style="flex:0.85;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;gap:6px;padding:0 8px" @tap.stop="doScan(focal)" :style="{borderColor:focal._scanned?'var(--green)':'var(--border)'}"><image src="/static/icons/icon-scan.svg" mode="aspectFit" style="width:14px;height:14px;opacity:0.7;flex-shrink:0" /><text>{{ focal._scanned?'已验证':'扫码' }}</text></view>
        <view class="btn-ghost" style="flex:0.85;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;gap:6px;padding:0 8px" @tap.stop="takePhoto(focal)" :style="{borderColor:focal._photo?'var(--green)':'var(--border)'}"><image src="/static/icons/icon-photo.svg" mode="aspectFit" style="width:14px;height:14px;opacity:0.7;flex-shrink:0" /><text>{{ focal._photo?'已拍照':'拍照' }}</text></view>
        <view class="btn-primary" style="flex:1.3;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center" @tap.stop="doConfirm(focal)"><text>{{ focal.nodeStatus==='待装货'?'装货完成':'确认签收' }}</text></view>
      </view>
    </view>

    <!-- 分组队列 -->
    <view v-if="Object.keys(groups).length" style="position:relative;z-index:1">
      <view v-for="(list, grp) in groups" :key="grp">
        <text class="text-micro px-16 mb-8" style="display:block">{{ grp }} ({{ list.length }})</text>
        <view v-for="o in list" :key="o.id" class="list-row" @tap="goDetail(o)">
          <view class="row g-8">
            <view style="width:6px;height:6px;border-radius:50%" :style="{background:grp==='待装货'?'var(--yellow)':grp==='装货中'?'var(--accent)':grp==='运输中'?'#06b6d4':'var(--green)'}"></view>
            <text class="text-aux">{{ o.displayNo || o.orderNo }}</text>
            <text class="text-micro">{{ o.goodsType }} · {{ o.cargoWeight }}kg</text>
          </view>
          <text class="text-micro">{{ wait(o.updateTime) }}</text>
        </view>
      </view>
    </view>

    <view class="offline-bar" v-if="offlineList.length" @tap="flushOffline" style="position:relative;z-index:1">
      <view class="row g-6"><image src="/static/icons/icon-exception.svg" mode="aspectFit" style="width:14px;height:14px;opacity:0.7" /><text class="text-micro" style="color:var(--yellow)">{{ offlineList.length }} 项离线暂存，点击同步</text></view>
    </view>

    <view v-if="!orders.length" class="empty-state"><view class="empty-box"><image src="/static/icons/icon-empty-box.svg" mode="aspectFit" style="width:40px;height:40px;opacity:0.2" /><text class="empty-text">暂无待办</text></view></view>

    <!-- 操作选择弹窗 -->
    <view class="sheet-mask" v-if="actSheet.show" @tap="actSheet.show=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">{{ actSheet.title }}</text>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="actSheet.cb1">{{ actSheet.label1 }}<text v-if="actSheet.done1" style="margin-left:6px;color:var(--green)"> ✓</text></view>
        <view class="btn-ghost" style="height:44px;font-size:14px;margin-bottom:10px;display:flex;align-items:center;justify-content:center" @tap="actSheet.cb2">{{ actSheet.label2 }}</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="actSheet.show=false">取消</text>
      </view>
    </view>

    <!-- 手动输入弹窗 -->
    <view class="sheet-mask" v-if="manInput.show" @tap="manInput.show=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:16px">{{ manInput.title }}</text>
        <view class="remark-box mb-16"><textarea v-model="manInput.val" class="remark-input" :placeholder="manInput.ph" placeholder-style="color:#475569" :maxlength="50" /></view>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="doManInput">确定</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="manInput.show=false">取消</text>
      </view>
    </view>

    <!-- 确认弹窗 -->
    <view class="sheet-mask" v-if="cft.show" @tap="cft.show=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:6px">{{ cft.title }}</text>
        <text class="text-aux mb-16" style="display:block;text-align:center;line-height:1.6">{{ cft.info }}</text>
        <view class="row g-16 mb-12" style="justify-content:center">
          <view class="row g-6" style="font-size:12px" :style="{color:(cft.o&&cft.o._scanned)?'var(--green)':'var(--text-tertiary)'}"><view style="width:6px;height:6px;border-radius:50%" :style="{background:(cft.o&&cft.o._scanned)?'var(--green)':'var(--text-tertiary)'}"></view><text>扫码验证</text></view>
          <view class="row g-6" style="font-size:12px" :style="{color:(cft.o&&cft.o._photo)?'var(--green)':'var(--text-tertiary)'}"><view style="width:6px;height:6px;border-radius:50%" :style="{background:(cft.o&&cft.o._photo)?'var(--green)':'var(--text-tertiary)'}"></view><text>拍照存证</text></view>
        </view>
        <view v-if="cft.gps" class="card mb-16" style="background:rgba(255,255,255,0.04)">
          <view class="row g-8 mb-6" v-if="cft.gps.distance"><text class="text-micro">📍 距目标</text><text class="text-aux" :style="{color:cft.gps.warn?'var(--red)':'var(--green)'}">{{ cft.gps.distance }}m</text></view>
          <text class="text-micro" style="display:block" v-if="cft.gps.warn">⚠️ 超出正常范围，请确认位置</text>
        </view>
        <view class="remark-box mb-16"><textarea v-model="cft.remark" class="remark-input" placeholder="备注（选填）" placeholder-style="color:#475569" :maxlength="100" /></view>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="doCftConfirm" :style="{opacity:cftLoading?0.5:1}">{{ cftLoading?'处理中...':cft.title }}</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="cft.show=false">取消</text>
      </view>
    </view>

    <CustomTabBar />
  </view>
</template>

<script>
import request from '@/common/request.js'
import { haversine, validateRange, fmtDistance } from '@/common/gps.js'
import { uploadPhoto } from '@/common/upload.js'
import { enqueue, getPending, remove as removeOfflineItem, flush } from '@/common/offline-queue.js'
import { mockWarehouseOrders } from '@/common/mock.js'
import { createPoller } from '@/common/poller.js'
import CustomTabBar from '@/components/CustomTabBar.vue'

export default {
  components: { CustomTabBar },
  data() { return { orders: [], _all: [], userRole: '', offlineList: [], _focalId: null, keyword: '', statusFilter: '', actSheet:{show:false}, manInput:{show:false}, cft:{show:false,title:'',info:'',photo:false,gps:null,remark:'',o:null}, cftLoading:false } },
  computed: {
    stats() {
      var m = { '待装货': 0, '待卸货': 0, '装货中': 0, '运输中': 0 }
      this._all.forEach(function(o) { if (m[o.nodeStatus] !== undefined) m[o.nodeStatus]++ })
      return [
        { label: '待装货', count: m['待装货'], cls: 'tag-yellow' },
        { label: '装货中', count: m['装货中'], cls: 'tag-blue' },
        { label: '运输中', count: m['运输中'], cls: 'tag-cyan' },
        { label: '待卸货', count: m['待卸货'], cls: 'tag-green' }
      ]
    },
    focal() {
      var self = this
      if (this._focalId) { var f = this.orders.find(function(o) { return o.id === self._focalId }); if (f) return f }
      return this.orders.find(function(o) { return o.nodeStatus === '待装货' || o.nodeStatus === '待卸货' }) || (this.orders.length ? this.orders[0] : null)
    },
    groups() {
      var self = this
      var rest = this.focal ? this.orders.filter(function(o) { return o.id !== self.focal.id }) : this.orders
      var g = {}
      rest.forEach(function(o) {
        var s = o.nodeStatus || '其他'
        if (!g[s]) g[s] = []
        g[s].push(o)
      })
      return g
    }
  },
  created() { this._poller = createPoller(this.fetch, 30) },
  onShow() { try { this.userRole = JSON.parse(uni.getStorageSync('userInfo') || '{}').roleCode || '' } catch {}; this.fetch(); this._poller.start(); this.offlineList = getPending() },
  onHide() { this._poller.stop() },
  beforeDestroy() { this._poller.stop() },
  onPullDownRefresh() { this.fetch().finally(function() { uni.stopPullDownRefresh() }) },
  methods: {
    tagCls(s) { return s === '待装货' ? 'tag-yellow' : s === '装货中' ? 'tag-blue' : s === '运输中' ? 'tag-cyan' : s === '待卸货' ? 'tag-green' : 'tag-default' },
    canAct(o) { var r = this.userRole; return (r === 'ADMIN' || r === 'STORAGE_ADMIN' || r === 'REFUELING_STATION') && (o.nodeStatus === '待装货' || o.nodeStatus === '待卸货') },
    wait(t) { if (!t) return ''; var m = Math.floor((Date.now() - new Date(t).getTime()) / 60000); return m < 1 ? '刚刚' : m < 60 ? m + '分钟' : Math.floor(m / 60) + 'h' },
    openFocal(o) { this._focalId = o.id; uni.pageScrollTo({ scrollTop: 0, duration: 200 }) },
    goDetail(o) { uni.navigateTo({ url: '/pages/task-detail/index?id=' + o.id }) },
    onSearch() { var kw = (this.keyword || '').trim().toUpperCase(); if (!kw) { this.applyFilters(); return }; this.applyFilters() },
    toggleFilter(label) { if (this.statusFilter === label) this.statusFilter = ''; else this.statusFilter = label; this._focalId = null; this.applyFilters() },
    applyFilters() { var list = this._all; if (this.statusFilter) list = list.filter(function(o) { return o.nodeStatus === this.statusFilter }.bind(this)); if (this.keyword) { var kw = this.keyword.trim().toUpperCase(); list = list.filter(function(o) { return (o.orderNo || '').toUpperCase().indexOf(kw) >= 0 || (o.plateNo || '').toUpperCase().indexOf(kw) >= 0 }) }; this.orders = list },
    async fetch() { try { var r = await request.get('/order/warehouse/pending', { params: { page: 1, size: 50 } }); var d = r.data; this._all = ((d && d.records) ? d.records : (Array.isArray(d) ? d : [])).map(this.mapNode); this.applyFilters() } catch { this._all = []; this.orders = [] }; if (!this.orders.length) { this._all = mockWarehouseOrders.map(this.mapNode); this.applyFilters() } },
    mapNode(o) { if (o.stateMachine === 'DISPATCHED') o.nodeStatus = '待装货'; else if (o.stateMachine === 'LOADING') o.nodeStatus = '装货中'; else if (o.stateMachine === 'ON_WAY') o.nodeStatus = '运输中'; else if (o.stateMachine === 'UNLOADING') o.nodeStatus = '待卸货'; else o.nodeStatus = o.nodeStatus || o.stateMachine || '-'; return o },
    doScan(o) { var self = this; this.actSheet = { show: true, title: '车辆验证', label1: '扫码验证', label2: '手动输入', done1: !!o._scanned, cb1: function() { self.actSheet.show = false; uni.scanCode({ success: function(sr) { if (sr.result && sr.result.includes(o.orderNo)) { o._scanned = true; uni.showToast({ title: '扫码验证通过', icon: 'success' }) } else { uni.showToast({ title: '不匹配', icon: 'none' }) } }, fail: function() { uni.showToast({ title: '扫码取消', icon: 'none' }) } }) }, cb2: function() { self.actSheet.show = false; self._manualInput('输入订单号', '输入内部订单号后4位', function(val) { var ref = (o.orderNo || '').slice(-4); if (val && ref === val) { o._scanned = true; o._scanManual = val; uni.showToast({ title: '验证通过', icon: 'success', duration: 500 }); setTimeout(function(){ self.actSheet.show = false }, 600) } else { uni.showToast({ title: '验证失败', icon: 'none' }) } }) } } },
    takePhoto(o) { var self = this; this.actSheet = { show: true, title: '现场拍照', label1: '拍照', label2: '手动备注', done1: !!o._photo, cb1: function() { self.actSheet.show = false; uni.chooseImage({ count: 1, sizeType: ['compressed'], sourceType: ['camera', 'album'], success: function(res) { o._photo = res.tempFilePaths[0]; uni.showToast({ title: '拍照完成', icon: 'success' }) }, fail: function() { uni.showToast({ title: '拍照取消', icon: 'none' }) } }) }, cb2: function() { self.actSheet.show = false; self._manualInput('手动备注', '输入无法拍照的原因', function(val) { if (val) { o._photo = '__manual__'; o._photoNote = val; uni.showToast({ title: '已记录备注', icon: 'success' }) } }) } } },
    _manualInput(title, ph, cb) { this.manInput = { show: true, title: title, ph: ph, val: '', cb: cb } },
    doManInput() { var v = (this.manInput.val || '').trim(); if (!v) { uni.showToast({ title: '请输入内容', icon: 'none' }); return }; this.manInput.show = false; if (this.manInput.cb) this.manInput.cb(v) },
    getTargetCoords(o) { if (o.nodeStatus === '待装货') { return { lat: parseFloat(o.startLat) || 0, lng: parseFloat(o.startLng) || 0, addr: o.startAddress || '装货地' } }; return { lat: parseFloat(o.endLat) || 0, lng: parseFloat(o.endLng) || 0, addr: o.endAddress || '卸货地' } },
    doConfirm(o) { var tip = o.nodeStatus === '待装货' ? '请确认货物已装载完毕' : '请确认货物已卸货完成并签收'; uni.showLoading({ title: '定位校验中...' }); var self = this; uni.getLocation({ type: 'gcj02', success: function(g) { uni.hideLoading(); self._show(o, g) }, fail: function() { uni.hideLoading(); self._show(o, null) } }) },
    _show(o, curGps) {
      var label = o.nodeStatus === '待装货' ? '确认装货完成' : '确认签收'
      var tip = o.nodeStatus === '待装货' ? '请确认货物已装载完毕' : '请确认货物已卸货完成并签收'
      var gpsInfo = null
      var target = this.getTargetCoords(o)
      if (curGps && target.lat && target.lng) {
        var dist = haversine(curGps.latitude, curGps.longitude, target.lat, target.lng)
        var check = validateRange(dist)
        gpsInfo = { lng: curGps.longitude, lat: curGps.latitude, distance: Math.round(dist), warn: check.level !== 'ok' }
        if (check.level === 'far') tip += '\n距目标 ' + fmtDistance(dist) + '，超出正常范围'
      } else if (!curGps) { tip += '\nGPS 不可用' }
      this.cft = { show: true, title: label, info: tip, photo: !!o._photo, gps: gpsInfo, remark: '', o: o }
    },
    async doCftConfirm() {
      var o = this.cft.o; if (!o) return
      if (!o._scanned) { uni.showToast({ title: '请先扫码验证车辆', icon: 'none' }); return }
      if (!o._photo) { uni.showToast({ title: '请先拍照存证', icon: 'none' }); return }
      var label = this.cft.title
      this.cftLoading = true
      try {
        var sm = o.stateMachine
        var url = sm === 'DISPATCHED' ? '/order/loading/confirm' : '/order/sign'
        var photoUrl = ''
        if (o._photo && o._photo !== '__manual__') { var upRes = await uploadPhoto(o._photo); photoUrl = upRes.url || o._photo }
        var gps = this.cft.gps
        var loc = (gps && gps.lat) ? gps.lng.toFixed(4) + ',' + gps.lat.toFixed(4) : '仓库现场'
        var params = { orderId: o.id, location: loc }
        if (url.includes('sign') && !o._photoNote) params.signatureUrl = photoUrl || ''
        if (photoUrl) params.photoUrl = photoUrl
        if (gps && gps.distance) params.gpsDistance = gps.distance
        var rm = this.cft.remark
        if (o._photoNote) rm = rm ? rm + ' | ' + o._photoNote : o._photoNote
        if (rm) params.remark = rm
        await request.post(url, null, { params: params })
        this.cft.show = false; uni.showToast({ title: '操作成功', icon: 'success' })
        o._photo = null; this.fetch()
      } catch {
        enqueue({ url: url, params: params, label: label, orderNo: o.orderNo || '' })
        this.offlineList = getPending()
        this.cft.show = false; uni.showToast({ title: '网络异常，已离线暂存', icon: 'none' })
      }
      this.cftLoading = false
    },
    async flushOffline() { uni.showLoading({ title: '同步中...' }); await flush(); uni.hideLoading(); this.offlineList = getPending(); this.fetch(); if (!this.offlineList.length) uni.showToast({ title: '全部同步成功', icon: 'success' }) }
  }
}
</script>

<style scoped>
.row { display: flex; align-items: center; } .row-bt { display: flex; justify-content: space-between; align-items: center; }
.g-6 { gap: 6px; } .g-8 { gap: 8px; }
.mb-4 { margin-bottom: 4px; } .mb-6 { margin-bottom: 6px; } .mb-8 { margin-bottom: 8px; } .mb-10 { margin-bottom: 10px; } .mb-12 { margin-bottom: 12px; } .mb-16 { margin-bottom: 16px; }
.sheet-mask { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.6); z-index: 1000; display: flex; align-items: flex-end; justify-content: center; }
.sheet { width: 100%; background: var(--surface); border-radius: 16px 16px 0 0; padding: 24px 20px 40px; }
.remark-box { background: var(--surface); border: 1px solid var(--border); border-radius: 10px; padding: 10px 12px; }
.remark-input { width: 100%; height: 60px; font-size: 14px; color: var(--text-primary); background: transparent; border: none; outline: none; }
</style>