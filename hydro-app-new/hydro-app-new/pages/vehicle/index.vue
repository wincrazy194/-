<template>
  <view class="page">

    <!-- Header -->
    <view class="mb-12" style="position:relative;z-index:1">
      <view style="display:flex;align-items:center;justify-content:space-between;padding:0 8px;margin-bottom:6px">
        <view class="tappable" @tap="prevVehicle" v-if="list.length>1" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center"><text style="font-size:22px;color:var(--text-tertiary)">‹</text></view>
        <view v-else style="width:36px"></view>
        <view style="text-align:center">
          <view style="display:flex;align-items:center;justify-content:center;gap:8px">
            <text class="page-title">{{ v ? v.plateNo : '车辆状态' }}</text>
            <view class="status-dot" :class="v&&v.status===1?'online':'offline'"></view>
          </view>
          <text v-if="list.length>1" class="text-micro" style="display:block;margin-top:2px;color:var(--text-tertiary)">{{ idx+1 }}/{{ list.length }}</text>
        </view>
        <view class="tappable" @tap="nextVehicle" v-if="list.length>1" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center"><text style="font-size:22px;color:var(--text-tertiary)">›</text></view>
        <view v-else style="width:36px"></view>
      </view>
      <text v-if="v" class="text-aux" style="display:block;text-align:center;padding:0 16px">{{ v.vehicleType }} · {{ v.tankNo || '未绑定' }}</text>
    </view>

    <!-- 翻页容器 -->
    <view v-if="v" style="position:relative;z-index:1;overflow:hidden" @touchstart="onTouchStart" @touchend="onTouchEnd">
      <view :style="{display:'flex',width:'200%',transform:'translateX('+_slidePct+'%)',transition:_anim?'transform 0.35s ease-out':'none'}">
        <!-- 面板 A -->
        <view style="width:50%;flex-shrink:0">
          <view v-if="panelA" style="width:100%">
            <view class="px-16 mb-12" style="text-align:center">
              <text class="text-micro" style="display:block;margin-bottom:4px">压力</text>
              <text :style="{color:panelA.pColor,fontSize:'48px',fontWeight:'700',lineHeight:'1'}">{{ panelA.pVal.toFixed(2) }}</text>
              <text class="text-micro" style="display:block;margin-top:2px">MPa</text>
              <view class="prog" style="margin:12px 32px 0"><view class="prog-fill" :style="{width:panelA.pPct+'%',background:panelA.pColor}"></view></view>
              <text class="text-micro mt-6" style="display:block">{{ panelA.pVal > (panelA.tankType==='FIXED'?35:2)*0.7 ? '偏高' : '正常' }}</text>
            </view>
            <view class="row g-12 px-16 mb-12">
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">温度</text>
                <text class="data-md mt-6" :style="{color:panelA.tColor}">{{ panelA.tVal.toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> ℃</text></text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
              </view>
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">液位</text>
                <text class="data-md mt-6" style="color:var(--accent-text)">{{ panelA.lvVal.toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> %</text></text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
              </view>
            </view>
            <view class="row g-12 px-16 mb-16">
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">BOG</text>
                <text class="data-md mt-6" :style="{color:panelA.bColor}">{{ panelA.bVal.toFixed(2) }}<text style="font-size:11px;color:var(--text-tertiary)"> %/h</text></text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
              </view>
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">风险</text>
                <text class="data-md mt-6" :style="{color:panelA.riskLevel==='high'?'var(--red)':panelA.riskLevel==='medium'?'var(--yellow)':'var(--green)'}">{{ panelA.riskLevel==='high'?'高':panelA.riskLevel==='medium'?'中':'低' }}</text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">{{ panelA.riskAction }}</text>
              </view>
            </view>
            <view class="px-16" v-if="panelA._gps">
              <text class="text-micro">📍 {{ panelA._gps.lng.toFixed(4) }}, {{ panelA._gps.lat.toFixed(4) }}</text>
              <text v-if="panelA._speed" class="text-micro"> · {{ panelA._speed }}km/h</text>
            </view>
            <view style="display:flex;align-items:center;gap:6px;padding:0 16px;margin-bottom:16px"><view style="width:7px;height:7px;border-radius:50%;flex-shrink:0" :style="{background:panelA.riskLevel==='high'?'var(--red)':panelA.riskLevel==='medium'?'var(--yellow)':'var(--green)'}"></view><text class="text-micro">风险状态：{{ panelA.riskLabel }}</text></view>
          </view>
        </view>
        <!-- 面板 B -->
        <view style="width:50%;flex-shrink:0">
          <view v-if="panelB" style="width:100%">
            <view class="px-16 mb-12" style="text-align:center">
              <text class="text-micro" style="display:block;margin-bottom:4px">压力</text>
              <text :style="{color:panelB.pColor,fontSize:'48px',fontWeight:'700',lineHeight:'1'}">{{ panelB.pVal.toFixed(2) }}</text>
              <text class="text-micro" style="display:block;margin-top:2px">MPa</text>
              <view class="prog" style="margin:12px 32px 0"><view class="prog-fill" :style="{width:panelB.pPct+'%',background:panelB.pColor}"></view></view>
              <text class="text-micro mt-6" style="display:block">{{ panelB.pVal > (panelB.tankType==='FIXED'?35:2)*0.7 ? '偏高' : '正常' }}</text>
            </view>
            <view class="row g-12 px-16 mb-12">
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">温度</text>
                <text class="data-md mt-6" :style="{color:panelB.tColor}">{{ panelB.tVal.toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> ℃</text></text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
              </view>
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">液位</text>
                <text class="data-md mt-6" style="color:var(--accent-text)">{{ panelB.lvVal.toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> %</text></text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
              </view>
            </view>
            <view class="row g-12 px-16 mb-16">
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">BOG</text>
                <text class="data-md mt-6" :style="{color:panelB.bColor}">{{ panelB.bVal.toFixed(2) }}<text style="font-size:11px;color:var(--text-tertiary)"> %/h</text></text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
              </view>
              <view class="card" style="flex:1;padding:12px">
                <text class="text-micro" style="display:block">风险</text>
                <text class="data-md mt-6" :style="{color:panelB.riskLevel==='high'?'var(--red)':panelB.riskLevel==='medium'?'var(--yellow)':'var(--green)'}">{{ panelB.riskLevel==='high'?'高':panelB.riskLevel==='medium'?'中':'低' }}</text>
                <text class="text-micro mt-4" style="color:var(--text-tertiary)">{{ panelB.riskAction }}</text>
              </view>
            </view>
            <view class="px-16" v-if="panelB._gps">
              <text class="text-micro">📍 {{ panelB._gps.lng.toFixed(4) }}, {{ panelB._gps.lat.toFixed(4) }}</text>
              <text v-if="panelB._speed" class="text-micro"> · {{ panelB._speed }}km/h</text>
            </view>
            <view style="display:flex;align-items:center;gap:6px;padding:0 16px;margin-bottom:16px"><view style="width:7px;height:7px;border-radius:50%;flex-shrink:0" :style="{background:panelB.riskLevel==='high'?'var(--red)':panelB.riskLevel==='medium'?'var(--yellow)':'var(--green)'}"></view><text class="text-micro">风险状态：{{ panelB.riskLabel }}</text></view>
          </view>
        </view>
      </view>
    </view>

    <view v-else class="empty-state"><view class="empty-box"><text class="empty-icon">🚛</text><text class="empty-text">暂无车辆数据</text></view></view>

    <CustomTabBar />
  </view>
</template>

<script>
import request from '@/common/request.js'
import { mockVehicles } from '@/common/mock.js'
import { createPoller } from '@/common/poller.js'
import CustomTabBar from '@/components/CustomTabBar.vue'

var W = 6
function slideTrend(arr) {
  if (arr.length < W) return 0
  var half = W / 2
  var sum1 = 0, sum2 = 0
  for (var i = 0; i < half; i++) { sum1 += arr[i]; sum2 += arr[half + i] }
  var avg1 = sum1 / half, avg2 = sum2 / half
  if (avg2 > avg1 * 1.005) return 1
  if (avg2 < avg1 * 0.995) return -1
  return 0
}

function pushSlide(arr, val) {
  arr.push(val)
  if (arr.length > W) arr.shift()
}

function buildDisplay(raw) {
  if (!raw) return null
  var pVal = parseFloat(raw.currentPressure) || 1.0
  var tVal = parseFloat(raw.currentTemperature) || -180
  var lVal = raw.currentLiquidLevel != null ? Number(raw.currentLiquidLevel) : 72
  var bVal = parseFloat(raw.bogRate) || 0.3
  // 根据压力自动判断：>5MPa 为高压气态系统，否则为低温液氢系统
  var isHP = pVal > 5 || ((raw.tankType || '').toUpperCase() === 'FIXED')
  var pm = isHP ? 35 : 2, tm = isHP ? 35 : -150

  var pPct = Math.min(100, pVal / pm * 100)
  var pColor = pVal > pm * 0.9 ? '#f43f5e' : pVal > pm * 0.7 ? '#d4a017' : '#34d399'
  var tColor = tVal > tm ? '#f43f5e' : tVal > tm + 30 ? '#d4a017' : '#34d399'
  var bColor = bVal > 0.5 ? '#f43f5e' : bVal > 0.3 ? '#d4a017' : '#34d399'
  var riskLevel = (bVal > 0.5 || pVal > pm * 0.9 || tVal > tm) ? 'high' : (bVal > 0.3 || pVal > pm * 0.7) ? 'medium' : 'low'

  return {
    plateNo: raw.plateNo, vehicleType: raw.vehicleType, maxLoad: raw.maxLoad,
    bindTankId: raw.bindTankId, tankNo: raw.tankNo || (raw.bindTankId ? 'TK-00' + raw.bindTankId : '未绑定'),
    tankType: raw.tankType || 'MOBILE', status: raw.status != null ? raw.status : 1,
    pVal: pVal, tVal: tVal, lvVal: lVal, bVal: bVal,
    pPct: pPct, pColor: pColor, tColor: tColor, bColor: bColor,
    riskLevel: riskLevel, riskLabel: riskLevel === 'high' ? '高风险' : riskLevel === 'medium' ? '中风险' : '低风险',
    riskAction: riskLevel === 'high' ? '立即干预' : riskLevel === 'medium' ? '密切关注' : '正常',
    _gps: raw._gps, _speed: raw._speed
  }
}


export default {
  components: { CustomTabBar },
  data() { return { v: null, list: [], idx: 0, panelA: null, panelB: null, _pHistory: [], _tHistory: [], _bHistory: [], _touchX: 0, _touchY: 0, _slidePct: 0, _anim: false, _slideTimer: null } },
  created() { this._poller = createPoller(this.fetch, 15) },
  onShow() { this.fetch(); this._poller.start() },
  onHide() { this._poller.stop() },
  beforeDestroy() { this._poller.stop() },
  methods: {
    onTouchStart(e) { if (this.list.length <= 1) return; var t = e.touches[0]; this._touchX = t.clientX; this._touchY = t.clientY },
    onTouchEnd(e) {
      if (this.list.length <= 1) return
      var t = e.changedTouches[0]
      var dx = t.clientX - this._touchX, dy = t.clientY - this._touchY
      if (Math.abs(dx) < 50 || Math.abs(dx) < Math.abs(dy)) return
      if (dx > 0) this.slideTo(-1); else this.slideTo(1)
    },
    slideTo(dir) {
      if (this.list.length <= 1) return
      // 取消上一次动画的定时器
      if (this._slideTimer) { clearTimeout(this._slideTimer); this._slideTimer = null }
      this._anim = false

      var targetIdx = dir > 0 ? (this.idx + 1) % this.list.length : (this.idx - 1 + this.list.length) % this.list.length
      var targetRaw = this.list[targetIdx]
      var targetDisp = buildDisplay(targetRaw)

      if (dir < 0) {
        this.panelA = targetDisp
        this.panelB = this.v
        this._slidePct = -50
      } else {
        this.panelA = this.v
        this.panelB = targetDisp
        this._slidePct = 0
      }
      this.idx = targetIdx
      this.v = targetDisp
      pushSlide(this._pHistory, targetDisp.pVal)
      pushSlide(this._tHistory, targetDisp.tVal)
      pushSlide(this._bHistory, targetDisp.bVal)
      if (targetDisp.bindTankId) this.fetchBog()
      this.fetchRealtime()

      var self = this
      // 用 setTimeout 0 替代 $nextTick，确保 DOM 已更新初始位置
      self._slideTimer = setTimeout(function() {
        self._anim = true
        self._slidePct = dir < 0 ? 0 : -50
        // 动画结束后复位
        self._slideTimer = setTimeout(function() {
          self._anim = false
          self._slidePct = 0
          self.panelA = self.v
          self.panelB = null
          self._slideTimer = null
        }, 360)
      }, 20)
    },
    prevVehicle() { this.slideTo(-1) },
    nextVehicle() { this.slideTo(1) },
    async fetch() {
      try {
        // 同时获取车辆列表和储罐列表
        var [vr, tr] = await Promise.all([
          request.get('/resource/vehicle/list', { params: { page: 1, size: 50 } }),
          request.get('/resource/tank/list', { params: { page: 1, size: 50 } })
        ])
        var vehicles = (vr.data && vr.data.records) || (Array.isArray(vr.data) ? vr.data : [])
        var tanks = (tr.data && tr.data.records) || (Array.isArray(tr.data) ? tr.data : [])

        if (vehicles.length) {
          // 合并车辆和储罐数据：按 bindTankId 匹配
          var self = this
          var tankMap = {}
          tanks.forEach(function(t) { tankMap[t.id] = t })

          var merged = vehicles.map(function(v) {
            var t = tankMap[v.bindTankId] || {}
            return {
              id: v.id, plateNo: v.plateNo, vehicleType: v.vehicleType, maxLoad: v.maxLoad,
              bindTankId: v.bindTankId, tankNo: v.tankNo || t.tankNo || '',
              tankType: t.tankType || 'MOBILE', status: v.status,
              currentPressure: t.currentPressure || v.currentPressure || 1.0,
              currentTemperature: t.currentTemperature || v.currentTemperature || -180,
              currentLiquidLevel: t.currentLiquidLevel || v.currentLiquidLevel || 72,
              bogRate: t.bogRate || v.bogRate || 0.3
            }
          })

          this.list = merged; this.idx = Math.min(this.idx, merged.length - 1)
          var d = buildDisplay(merged[this.idx])
          this.v = d; this.panelA = d; this.panelB = null
          pushSlide(this._pHistory, d.pVal); pushSlide(this._tHistory, d.tVal); pushSlide(this._bHistory, d.bVal)
          if (d.bindTankId) this.fetchBog()
          this.fetchRealtime()
        }
      } catch { this.loadMock() }
    },
    async fetchBog() { try { var r = await request.get('/iot/risk/tank/' + this.v.bindTankId); if (r.data && r.data.riskLevel) this.riskFromApi = r.data } catch {} },
    async fetchRealtime() { try { var r = await request.get('/report/iot/vehicle/realtime'); var list = (r.data && r.data.records) || (Array.isArray(r.data) ? r.data : []); if (list.length && this.v) { var self = this; var rt = list.find(function(x) { return x.plateNo === self.v.plateNo }); if (rt) { if (rt.lng && rt.lat) { self.v._gps = { lng: parseFloat(rt.lng), lat: parseFloat(rt.lat) }; self.panelA = JSON.parse(JSON.stringify(self.v)) }; if (rt.speed != null) { self.v._speed = parseFloat(rt.speed); self.panelA = JSON.parse(JSON.stringify(self.v)) } } } } catch {} },
    loadMock() {
      if (this.list.length) return
      this.list = mockVehicles
      this.idx = Math.min(this.idx, mockVehicles.length - 1)
      var d = buildDisplay(mockVehicles[Math.max(0, this.idx)])
      this.v = d; this.panelA = d; this.panelB = null
    }
  }
}
</script>

<style scoped>
</style>