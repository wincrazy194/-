<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Monitor /></el-icon> 设施监控</h2>
      <div class="header-actions">
        <span class="auto-refresh-label">自动刷新</span>
        <el-switch v-model="autoRefresh" size="small" @change="toggleAutoRefresh" />
        <el-button :icon="Refresh" @click="refreshData" :loading="loading">刷新</el-button>
      </div>
    </div>

    <!-- 4 x 3 cards -->
    <el-row :gutter="16">
      <el-col :span="6" v-for="f in facilities" :key="f.id">
        <div class="f-card" :class="{ 'f-alarm': f.alarm }">
          <div class="f-head">
            <div class="f-title">
              <span class="f-name">{{ f.name }}</span>
              <span class="f-type">{{ tankTypeStr(f.tankType) }}</span>
            </div>
            <el-tag :type="f.status === 1 ? 'success' : 'danger'" size="small" effect="dark">
              {{ f.status === 1 ? '在线' : '离线' }}
            </el-tag>
          </div>
          <!-- gauge row -->
          <div class="f-gauge-row">
            <div class="f-gauge-item">
              <div :ref="el => setGauge(`${f.id}-p`, el)" class="f-gauge-dom"></div>
              <div class="f-gauge-label">压力</div>
              <div class="f-gauge-val" :class="{ 'text-danger': f.alarm }">{{ f.pressure }} MPa</div>
            </div>
            <div class="f-gauge-item temp-block">
              <div class="temp-bar-wrap">
                <div class="temp-bar-fill" :style="{ height: tempPct(f) + '%', background: tempColor(f) }"></div>
              </div>
              <div class="temp-val" :style="{ color: tempColor(f) }">{{ f.temperature }}</div>
              <div class="f-gauge-label">℃</div>
            </div>
          </div>
          <!-- sensors -->
          <div class="f-sensors">
            <div class="f-sen">
              <span class="f-sen-l">液位</span>
              <el-progress :percentage="f.liquidLevel" :stroke-width="6" :color="f.liquidLevel > 90 ? '#ef4444' : '#3b82f6'" />
              <span class="f-sen-v">{{ f.liquidLevel }}%</span>
            </div>
            <div class="f-sen">
              <span class="f-sen-l">BOG</span>
              <span class="f-sen-v" :class="{ 'text-danger': f.bogRate > 0.5, 'text-warn': f.bogRate > 0.3 && f.bogRate <= 0.5 }">{{ f.bogRate }}/h</span>
            </div>
            <div class="f-sen">
              <span class="f-sen-l">H₂</span>
              <span class="f-sen-v" :class="{ 'text-danger': f.h2 > 1 }">{{ f.h2 }}ppm</span>
            </div>
          </div>
          <!-- mini trend -->
          <div :ref="el => setChart(f.id, el)" class="f-trend"></div>
        </div>
      </el-col>
    </el-row>

    <!-- bar comparison -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>传感器数据对比</span>
        <el-select v-model="metric" size="small" style="width:120px">
          <el-option label="压力" value="pressure" /><el-option label="温度" value="temperature" /><el-option label="液位" value="level" />
        </el-select>
      </div>
      <div class="card-body bar-list">
        <div class="bar-row" v-for="f in facilities" :key="f.id">
          <span class="bar-name">{{ f.name }}</span>
          <span class="bar-range-lo">{{ barRange().min }}{{ barUnit() }}</span>
          <div class="bar-track">
            <div class="bar-fill" :style="barStyle(f)"></div>
          </div>
          <span class="bar-range-hi">{{ barRange().max }}{{ barUnit() }}</span>
          <span class="bar-val">{{ barValue(f) }} {{ barUnit() }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Refresh, Monitor } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const autoRefresh = ref(true)
const metric = ref('pressure')
const facilities = ref([])
let timer = null
const gRefs = {}
const cRefs = {}
const charts = {}
function setGauge(id, el) { if (el) gRefs[id] = el }
function setChart(id, el) { if (el) cRefs[id] = el }
function tankTypeStr(t) { return t === 'MOBILE' ? '移动储罐' : t === 'FIXED' ? '固定储罐' : t }
function tempColor(f) {
  const isFixed = f.tankType === 'FIXED'
  const t = Number(f.temperature)
  if (isFixed) return t > 35 ? '#f87171' : t > 30 ? '#fbbf24' : '#4ade80'
  return t > -150 ? '#f87171' : t > -180 ? '#fbbf24' : '#60a5fa'
}
function tempPct(f) {
  const isFixed = f.tankType === 'FIXED'
  const t = Number(f.temperature)
  if (isFixed) return Math.min(100, Math.max(0, t / 50 * 100))
  return Math.min(100, Math.max(0, (t + 260) / 210 * 100))
}

const mock = [
  { id:1, name:'TK-001', tankType:'MOBILE', status:1, pressure:1.05, temperature:-180.5, liquidLevel:72, bogRate:0.32, h2:0.5, alarm:false },
  { id:2, name:'TK-002', tankType:'MOBILE', status:1, pressure:1.35, temperature:-155.0, liquidLevel:45, bogRate:0.55, h2:0.8, alarm:true },
  { id:3, name:'TK-003', tankType:'FIXED', status:1, pressure:28.5, temperature:25.0, liquidLevel:88, bogRate:0.62, h2:1.2, alarm:true },
  { id:4, name:'TK-004', tankType:'MOBILE', status:1, pressure:0.98, temperature:-185.0, liquidLevel:60, bogRate:0.28, h2:0.3, alarm:false },
]

// ---- mini gauges ----
function buildGauges() {
  facilities.value.forEach(f => {
    const pEl = gRefs[`${f.id}-p`]; const cEl = cRefs[f.id]
    if (pEl && !charts[`${f.id}-p`]) {
      const c = echarts.init(pEl)
      const max = f.tankType === 'FIXED' ? 35 : 2
      c.setOption({ series: [{ type: 'gauge', min: 0, max, progress: { show: true, width: 6 }, axisLine: { lineStyle: { width: 6 } }, axisTick: { show: false }, axisLabel: { show: false }, pointer: { show: false }, detail: { show: false }, data: [{ value: Number(f.pressure) }] }] })
      charts[`${f.id}-p`] = c
    }
    if (cEl && !charts[`${f.id}-trend`]) {
      const c = echarts.init(cEl)
      const mins = Array.from({length:12},(_,i)=>{const d=new Date();d.setMinutes(d.getMinutes()-11+i);return String(d.getMinutes()).padStart(2,'0')+'分'})
      c.setOption({ grid:{top:5,right:5,bottom:5,left:5}, xAxis:{type:'category',data:mins,axisLabel:{color:'#475569',fontSize:9},axisLine:{lineStyle:{color:'#334155'}}}, yAxis:{type:'value',splitNumber:2,splitLine:{lineStyle:{color:'#1e293b'}},axisLabel:{color:'#475569',fontSize:9}}, series:[{type:'line',smooth:true,data:Array(12).fill(0).map(()=>(Math.random()*0.3+Number(f.pressure)*0.9).toFixed(2)),lineStyle:{width:1.5,color:'#3b82f6'},areaStyle:{color:new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:'rgba(59,130,246,0.2)'},{offset:1,color:'rgba(59,130,246,0.02)'}])},symbol:'none'}] })
      charts[`${f.id}-trend`] = c
    }
  })
}

// ---- bar comparison helpers ----
const barColors = ['#3b82f6', '#34d399', '#f59e0b', '#a855f7']
function barValue(f) {
  return metric.value === 'pressure' ? Number(f.pressure) : metric.value === 'temperature' ? Number(f.temperature) : Number(f.liquidLevel)
}
function barUnit() {
  return metric.value === 'pressure' ? 'MPa' : metric.value === 'temperature' ? '℃' : '%'
}
function barRange() {
  const vals = facilities.value.map(barValue).filter(v => !isNaN(v))
  const dataMin = Math.min(...vals)
  const dataMax = Math.max(...vals)
  const pad = (dataMax - dataMin) * 0.1 || 1
  return { min: dataMin - pad, max: dataMax + pad, span: dataMax - dataMin + pad * 2 || 1 }
}
function barPct(f) {
  const { min, span } = barRange()
  return ((barValue(f) - min) / span) * 100
}
function barStyle(f) {
  const idx = facilities.value.indexOf(f)
  return { width: barPct(f) + '%', background: barColors[idx % 4] }
}

// ---- data ----
async function refreshData() {
  loading.value = true
  try {
    const res = await request.get('/resource/tank/list')
    const data = res.data?.records || res.data || []
    if (data.length > 0) {
      facilities.value = data.map(t => ({
        id: t.id,
        name: t.tankNo || `Tank-${t.id}`,
        tankType: t.tankType || '',
        status: t.sensorStatus ?? t.status ?? 1,
        pressure: t.currentPressure != null ? Number(t.currentPressure) : 0,
        temperature: t.currentTemperature != null ? Number(t.currentTemperature) : 0,
        liquidLevel: t.currentLiquidLevel != null ? Number(t.currentLiquidLevel) : 0,
        bogRate: t.bogRate != null ? Number(t.bogRate) : 0,
        h2: t.h2Concentration != null ? Number(t.h2Concentration) : 0,
        alarm: t.sensorStatus === 2
      }))
    } else {
      facilities.value = mock
    }
  } catch {
    facilities.value = mock
  } finally {
    loading.value = false
  }
  await nextTick()
  Object.values(charts).forEach(c => c.dispose())
  Object.keys(charts).forEach(k => delete charts[k])
  buildGauges()
}

function toggleAutoRefresh(v) {
  if (v) { timer = setInterval(refreshData, 30000) } else { clearInterval(timer); timer = null }
}
function handleResize() {
  Object.values(charts).forEach(c => c.resize())
}

onMounted(async () => {
  await nextTick()
  await refreshData()
  timer = setInterval(refreshData, 30000)
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  clearInterval(timer)
  Object.values(charts).forEach(c => c.dispose())
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:24px; }
.page-title { font-size:22px; font-weight:700; color:#fff; display:flex; align-items:center; gap:10px; margin:0; }
.page-title .el-icon { color:#34d399; }
.header-actions { display:flex; align-items:center; gap:8px; }
.auto-refresh-label { color:#94a3b8; font-size:12px; }

.f-card { background:rgba(15,23,42,0.8); border:1px solid rgba(51,65,85,0.5); border-radius:12px; padding:16px; transition:all 0.2s; }
.f-card:hover { border-color:rgba(59,130,246,0.3); }
.f-card.f-alarm { border-color:rgba(239,68,68,0.4); }
.f-head { display:flex; justify-content:space-between; align-items:center; margin-bottom:14px; }
.f-title { display:flex; align-items:center; gap:8px; }
.f-name { font-weight:600; color:#fff; font-size:14px; }
.f-type { color:#64748b; font-size:11px; }
.f-gauge-row { display:flex; gap:8px; margin-bottom:12px; }
.f-gauge-item { flex:1; text-align:center; }
.f-gauge-dom { height:60px; }
/* temperature vertical bar */
.temp-block { display:flex; align-items:center; gap:6px; justify-content:center; }
.temp-bar-wrap { width:6px; height:48px; background:rgba(30,41,59,0.8); border-radius:3px; overflow:hidden; position:relative; }
.temp-bar-fill { position:absolute; bottom:0; left:0; right:0; border-radius:3px; transition:height 0.5s,background 0.5s; }
.temp-val { font-size:18px; font-weight:800; font-family:'JetBrains Mono',monospace; }
.f-gauge-label { color:#64748b; font-size:11px; }
.f-gauge-val { color:#cbd5e1; font-size:12px; font-weight:500; }
.f-gauge-val.text-danger { color:#f87171; }
.f-sensors { display:flex; flex-direction:column; gap:6px; margin-bottom:10px; }
.f-sen { display:flex; align-items:center; gap:8px; font-size:12px; }
.f-sen-l { color:#64748b; width:30px; flex-shrink:0; }
.f-sen-v { font-weight:500; color:#cbd5e1; font-family:'JetBrains Mono',monospace; }
.f-sen-v.text-danger { color:#f87171; }
.f-sen-v.text-warn { color:#fbbf24; }
.f-sen .el-progress { flex:1; }
.f-trend { height:80px; }

.glass-card { background:rgba(15,23,42,0.8); border:1px solid rgba(51,65,85,0.5); border-radius:12px; }
.card-header { display:flex; align-items:center; justify-content:space-between; padding:14px 20px; border-bottom:1px solid rgba(51,65,85,0.5); color:#fff; font-weight:600; font-size:14px; }
.card-body { padding:12px; }
/* bar comparison */
.bar-list { padding: 16px 20px; display:flex; flex-direction:column; gap: 16px; }
.bar-row { display:flex; align-items:center; gap:8px; }
.bar-name { width:70px; font-family:'JetBrains Mono',monospace; font-size:13px; font-weight:600; color:#e2e8f0; text-align:right; flex-shrink:0; }
.bar-range-lo,
.bar-range-hi { width:60px; font-family:'JetBrains Mono',monospace; font-size:10px; color:#475569; flex-shrink:0; }
.bar-range-lo { text-align:right; }
.bar-range-hi { text-align:left; }
.bar-track { flex:1; height:22px; background:rgba(30,41,59,0.8); border-radius:6px; overflow:hidden; }
.bar-fill { height:100%; border-radius:6px; transition:width 0.5s ease; }
.bar-val { width:80px; font-family:'JetBrains Mono',monospace; font-size:13px; font-weight:600; color:#cbd5e1; text-align:right; flex-shrink:0; }
.mt-16 { margin-top:16px; }
</style>
