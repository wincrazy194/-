<template>
  <view class="page">

    <!-- 焦点设施 -->
    <view v-if="f" style="position:relative;z-index:1">
      <!-- Header with name + type + switcher -->
      <view class="px-16 mb-6">
        <view style="display:flex;align-items:center;justify-content:space-between;padding:0 8px;margin-bottom:6px">
          <view class="tappable" @tap="prev" v-if="list.length>1" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center"><text style="font-size:22px;color:var(--text-tertiary)">‹</text></view>
          <view v-else style="width:36px"></view>
          <view style="text-align:center">
            <view style="display:flex;align-items:center;justify-content:center;gap:8px">
              <text class="page-title">{{ f.name || '储罐#'+f.id }}</text>
              <view class="status-dot" :class="f.status===1?'online':'offline'"></view>
            </view>
            <text v-if="list.length>1" class="text-micro" style="display:block;margin-top:2px;color:var(--text-tertiary)">{{ idx+1 }}/{{ list.length }}</text>
          </view>
          <view class="tappable" @tap="next" v-if="list.length>1" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center"><text style="font-size:22px;color:var(--text-tertiary)">›</text></view>
          <view v-else style="width:36px"></view>
        </view>
        <text class="text-aux" style="display:block;text-align:center">{{ isFixed?'固定罐':'移动罐' }} · 容量 {{ (f.capacity||0).toFixed(0) }}m³</text>
      </view>

      <!-- 核心传感器 — 压力 48px 大字 -->
      <view class="px-16 mb-12" style="text-align:center">
        <text class="text-micro" style="display:block;margin-bottom:4px">压力</text>
        <text :style="{color:p.color,fontSize:'48px',fontWeight:'700',lineHeight:'1'}">{{ p.val.toFixed(2) }}</text>
        <text class="text-micro" style="display:block;margin-top:2px">MPa</text>
        <view class="prog" style="margin:12px 32px 0"><view class="prog-fill" :style="{width:p.pct+'%',background:p.color}"></view></view>
        <text class="text-micro mt-6" style="display:block">{{ p.val>pm*0.9?'高压预警':p.val>pm*0.7?'偏高':'正常' }}</text>
      </view>

      <!-- 次要传感器 2x2 -->
      <view class="row g-12 px-16 mb-12">
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">温度</text>
          <text class="data-md mt-6" :style="{color:t.color}">{{ t.val.toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> ℃</text></text>
          <text class="text-micro mt-4" :style="{color:t.color}">{{ t.label }}</text>
        </view>
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">液位</text>
          <text class="data-md mt-6" style="color:var(--accent-text)">{{ lvPct.toFixed(0) }}<text style="font-size:11px;color:var(--text-tertiary)"> %</text></text>
          <text class="text-micro mt-4" style="color:var(--text-tertiary)">→ 稳定</text>
        </view>
      </view>
      <!-- 设计参数 -->
      <view class="row g-12 px-16 mb-12">
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">设计压力</text>
          <text class="data-md mt-6" style="color:var(--text-secondary)">{{ (f.maxPressure||0).toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> MPa</text></text>
          <text class="text-micro mt-4" :style="{color:p.val>(f.maxPressure||99)*0.9?'var(--red)':'var(--text-tertiary)'}">{{ p.val>(f.maxPressure||99)*0.9?'接近上限':'正常' }}</text>
        </view>
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">绝热系数</text>
          <text class="data-md mt-6" style="color:var(--accent-text)">{{ (f.insulation||0).toFixed(4) }}</text>
          <text class="text-micro mt-4" :style="{color:(f.insulation||0)>0.02?'var(--yellow)':'var(--green)'}">{{ (f.insulation||0)>0.02?'需关注':'良好' }}</text>
        </view>
      </view>
      <!-- 风险评估 -->
      <view class="row g-12 px-16 mb-16">
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">BOG风险</text>
          <text class="data-md mt-6" :style="{color:bog.color}">{{ bog.label }}</text>
          <text class="text-micro mt-4" :style="{color:bog.color}">{{ bog.detail }}</text>
        </view>
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">综合状态</text>
          <text class="data-md mt-6" :style="{color:risk.color}">{{ risk.level }}</text>
          <text class="text-micro mt-4" style="color:var(--text-tertiary)">{{ risk.detail }}</text>
        </view>
      </view>

      <!-- BOG + 氢浓度 -->
      <view class="row g-12 px-16 mb-12">
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">BOG蒸发率</text>
          <text class="data-md mt-6" :style="{color:bog.color}">{{ (f.bogRate||0).toFixed(2) }}<text style="font-size:11px;color:var(--text-tertiary)"> %/h</text></text>
          <text class="text-micro mt-4" :style="{color:bog.color}">{{ bog.detail }}</text>
        </view>
        <view class="card" style="flex:1;padding:12px">
          <text class="text-micro" style="display:block">氢浓度</text>
          <text class="data-md mt-6" :style="{color:(f.h2||0)>1?'var(--red)':(f.h2||0)>0.5?'var(--yellow)':'var(--green)'}">{{ (f.h2||0).toFixed(1) }}<text style="font-size:11px;color:var(--text-tertiary)"> %</text></text>
          <text class="text-micro mt-4" :style="{color:(f.h2||0)>1?'var(--red)':(f.h2||0)>0.5?'var(--yellow)':'var(--green)'}">{{ (f.h2||0)>1?'浓度偏高':(f.h2||0)>0.5?'正常范围':'安全' }}</text>
        </view>
      </view>
      <view style="display:flex;align-items:center;gap:6px;padding:0 16px;margin-bottom:16px">
        <view style="width:7px;height:7px;border-radius:50%;flex-shrink:0" :style="{background:risk.color}"></view>
        <text class="text-micro">状态评估：{{ risk.detail }}</text>
      </view>
    </view>

    <view v-else class="empty-state"><view class="empty-box"><text class="empty-icon">🏭</text><text class="empty-text">暂无设施</text></view></view>

    <CustomTabBar />
  </view>
</template>

<script>
import request from '@/common/request.js'
import { mockMonitorTanks } from '@/common/mock.js'
import { createPoller } from '@/common/poller.js'
import CustomTabBar from '@/components/CustomTabBar.vue'

export default {
  components: { CustomTabBar },
  data() { return { f: null, list: [], idx: 0 } },
  computed: {
    isFixed() { return ((this.f||{}).tankType||'').toUpperCase() === 'FIXED' || (Number((this.f||{}).pressure)||0) > 5 },
    pm() { return this.isFixed ? 35 : 2 },
    p() {
      var v = Number((this.f||{}).pressure) || 0, m = this.pm
      return { val: v, pct: Math.min(100, v/m*100), color: v>m*0.9?'#f43f5e':v>m*0.7?'#d4a017':'#34d399' }
    },
    t() {
      var v = Number((this.f||{}).temperature) || 0, m = this.isFixed ? 35 : -150
      var color = this.isFixed ? (v>m?'#f43f5e':'#34d399') : (v>m?'#f43f5e':v>m+30?'#d4a017':'#34d399')
      return { val: v, color: color, label: this.isFixed ? (v>m?'高温预警':'正常') : (v>m?'超温预警':v>m+30?'偏高':'正常') }
    },
    lvPct() {
      var v = Number((this.f||{}).liquidLevel) || 0
      return Math.min(100, Math.max(0, v))
    },
    bog() {
      var v = Number((this.f||{}).bogRate) || 0
      if (v > 0.5) return { label: '高风险', detail: 'BOG超标，立即干预', color: '#f43f5e' }
      if (v > 0.3) return { label: '中等', detail: 'BOG偏高，密切关注', color: '#d4a017' }
      return { label: '正常', detail: 'BOG在安全范围', color: '#34d399' }
    },
    risk() {
      var pv = Number((this.f||{}).pressure) || 0, tv = Number((this.f||{}).temperature) || 0, bv = Number((this.f||{}).bogRate) || 0
      var pm = this.pm, tm = this.isFixed ? 35 : -150
      if (pv>pm*0.9 || bv>0.5 || (this.isFixed ? tv>tm : tv>tm)) return { level: '异常', detail: '需要立即干预', color: '#f43f5e' }
      if (pv>pm*0.7 || bv>0.3 || (this.isFixed ? false : tv>tm+30)) return { level: '关注', detail: '密切关注参数变化', color: '#d4a017' }
      return { level: '正常', detail: '所有参数正常', color: '#34d399' }
    }
  },
  created() { this._poller = createPoller(this.fetch, 20) },
  onShow() { this.fetch(); this._poller.start() },
  onHide() { this._poller.stop() },
  beforeDestroy() { this._poller.stop() },
  methods: {
    prev() { if (this.list.length>1) { this.idx=(this.idx-1+this.list.length)%this.list.length; this.f = this.list[this.idx] } },
    next() { if (this.list.length>1) { this.idx=(this.idx+1)%this.list.length; this.f = this.list[this.idx] } },
    async fetch() {
      try {
        var r = await request.get('/resource/tank/list', { params: { page:1, size:50 } })
        var raw = (r.data&&r.data.records) ? r.data.records : (Array.isArray(r.data)?r.data:[])
        if (raw.length) {
          this.list = raw.map(function(t) { return { id:t.id, name:t.tankNo, tankType:t.tankType, status:t.status, capacity:t.capacity, maxPressure:Number(t.maxPressure)||0, insulation:Number(t.insulationFactor)||0, pressure:Number(t.currentPressure)||0, temperature:Number(t.currentTemperature)||0, liquidLevel:Number(t.currentLiquidLevel)||0, bogRate:Number(t.bogRate)||0, h2:Number(t.h2Concentration)||0 } })
          this.idx = Math.min(this.idx, raw.length-1)
          this.f = this.list[this.idx]
        }
      } catch {
        if (!this.list.length) { this.list = mockMonitorTanks.map(function(t){return{...t}}); this.f = this.list[0] }
      }
    }
  }
}
</script>

<style scoped>
.row { display:flex; align-items:center; }
.g-6 { gap:6px; } .g-12 { gap:12px; }
.mt-4 { margin-top:4px; } .mt-6 { margin-top:6px; } .mb-6 { margin-bottom:6px; } .mb-12 { margin-bottom:12px; } .mb-16 { margin-bottom:16px; }
</style>