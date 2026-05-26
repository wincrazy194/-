<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Warning /></el-icon> BOG风险预警</h2>
      <el-button :icon="Refresh" @click="refreshData" :loading="loading">刷新数据</el-button>
    </div>

    <!-- Risk rows -->
    <div class="glass-card mb-16" v-loading="loading">
      <div class="card-header"><span>储罐风险概览</span><el-tag size="small" effect="plain">{{ facilities.length }} 个储罐</el-tag></div>
      <div class="risk-list">
        <div v-if="facilities.length === 0" class="empty-hint">暂无数据</div>
        <div v-for="f in facilities" :key="f.id" class="risk-row" :class="'risk-' + f.riskLevel">
          <div class="r-left">
            <div class="r-level-dot" :class="'dot-' + f.riskLevel"></div>
            <div class="r-info">
              <span class="r-name">{{ f.name }}</span>
              <span class="r-bog" :class="{ 'text-danger': f.bogRate > 0.5, 'text-warn': f.bogRate > 0.3 && f.bogRate <= 0.5 }">
                BOG {{ f.bogRate }}%/h
              </span>
            </div>
          </div>
          <div class="r-metrics">
            <div class="r-m"><span class="r-m-l">压力</span><span class="r-m-v">{{ f.pressure }}MPa</span></div>
            <div class="r-m"><span class="r-m-l">温度</span><span class="r-m-v">{{ f.temperature }}℃</span></div>
            <div class="r-m"><span class="r-m-l">液位</span><span class="r-m-v">{{ f.level }}%</span></div>
            <div class="r-m"><span class="r-m-l">BOG率</span><span class="r-m-v r-bog-badge" :class="{ 'text-danger': f.bogRate > 0.5, 'text-warn': f.bogRate > 0.3 && f.bogRate <= 0.5 }">{{ f.bogRate }}%/h</span></div>
          </div>
          <el-tag :type="riskTag(f.riskLevel)" size="small" effect="dark" class="r-tag">
            {{ riskLabel(f.riskLevel) }}
          </el-tag>
        </div>
      </div>
    </div>

    <!-- Trend chart -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>BOG蒸发率趋势（24小时）</span>
        <span class="card-desc">阈值线 0.50%/h</span>
      </div>
      <div class="card-body"><div ref="trendRef" class="chart"></div></div>
    </div>

    <!-- Quick calculator -->
    <div class="glass-card mt-16">
      <div class="card-header"><span>快速风险评估</span></div>
      <div class="card-body calc-row">
        <el-select v-model="calcForm.tankId" style="width:200px" placeholder="选择储罐" @change="onTankChange">
          <el-option v-for="t in tankOptions" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
        <el-input-number v-model="calcForm.temperature" :min="-260" :max="50" :step="0.5" controls-position="right" style="width:130px" />
        <span class="calc-hint">℃</span>
        <el-input-number v-model="calcForm.pressure" :min="0" :precision="2" :step="0.05" controls-position="right" style="width:150px" />
        <span class="calc-hint">MPa</span>
        <el-button type="primary" @click="handleCalculate" :loading="calculating">计算</el-button>
        <div class="calc-result" v-if="calcResult">
          <span class="calc-score" :style="{ color: calcColor(calcResult.riskLevel) }">{{ calcResult.riskLevel === 'HIGH' ? '高风险' : calcResult.riskLevel === 'MEDIUM' ? '中风险' : '低风险' }}</span>
          <span class="calc-sug">{{ calcResult.suggestion }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Refresh, Warning } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const calculating = ref(false)
const calcResult = ref(null)
const facilities = ref([])
const trendRef = ref(null)
let trendChart = null
const tankOptions = ref([])
const calcForm = reactive({ tankId: null, temperature: -162, pressure: 1.0 })

function riskTag(l) { return l === 'HIGH' ? 'danger' : l === 'MEDIUM' ? 'warning' : 'success' }
function riskLabel(l) { return l === 'HIGH' ? '高风险' : l === 'MEDIUM' ? '中风险' : '低风险' }
function calcColor(l) { return l === 'HIGH' ? '#f87171' : l === 'MEDIUM' ? '#fbbf24' : '#4ade80' }

// ---- Trend chart ----
function initTrend() {
  if (trendRef.value) {
    trendChart = echarts.init(trendRef.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { bottom: 0, textStyle: { color: '#94a3b8', fontSize: 11 } },
      grid: { top: 20, right: 20, bottom: 40, left: 55 },
      xAxis: { type: 'category', data: [], axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8' } },
      yAxis: { type: 'value', name: '%/h', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8' } },
      series: []
    })
  }
}

// ---- Trend data: fetch history from /iot/risk/tank/{id}/history ----
async function updateTrendChart() {
  if (!trendChart) return
  const colors = ['#3b82f6', '#34d399', '#f59e0b', '#a855f7']
  // Default: use current bogRate + small random variation as fallback
  const hours = Array.from({length: 24}, (_, i) => { const d = new Date(); d.setHours(d.getHours() - 23 + i); return String(d.getHours()).padStart(2, '0') + ':00' })
  let seriesData = facilities.value.map((f, i) => ({
    name: f.name, type: 'line', smooth: true,
    data: hours.map(() => { const v = Number(f.bogRate) || 0; return (v + (Math.random() - 0.5) * v * 0.15).toFixed(3) }),
    lineStyle: { width: 2, color: colors[i] }, itemStyle: { color: colors[i] }, symbol: 'none'
  }))
  // Try to load real history data
  const historyPromises = facilities.value.map(async (f, i) => {
    try {
      const res = await request.get(`/iot/risk/tank/${f.id}/history`).catch(() => null)
      if (res && res.data && res.data.length > 0) {
        const records = res.data
        const timeLabels = records.map(r => { const d = new Date(r.assessmentTime); return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0') })
        const values = records.map(r => r.bogRate != null ? Number(r.bogRate).toFixed(3) : '0')
        // Replace fallback with real data, keeping the same array length
        const data = hours.map(h => { const idx = timeLabels.findIndex(t => t.startsWith(h.slice(0, 2))); return idx >= 0 ? values[idx] : (Number(f.bogRate || 0) + (Math.random() - 0.5) * Number(f.bogRate || 0) * 0.15).toFixed(3) })
        seriesData[i] = { name: f.name, type: 'line', smooth: true, data, lineStyle: { width: 2, color: colors[i] }, itemStyle: { color: colors[i] }, symbol: 'none' }
      }
    } catch { /* keep fallback data */ }
  })
  await Promise.all(historyPromises)
  trendChart.setOption({
    legend: { data: [...facilities.value.map(f => f.name), '阈值线 (0.50%/h)'] },
    xAxis: { data: hours },
    series: [
      ...seriesData,
      { name: '阈值线 (0.50%/h)', type: 'line', data: hours.map(() => 0.5), lineStyle: { color: '#ef4444', type: 'dashed', width: 1.5 }, symbol: 'none', itemStyle: { color: '#ef4444' } }
    ]
  })
}

// ---- Data ----
function loadMockData() {
  facilities.value = [
    { id: 1, name: 'TK-001 移动储罐', riskLevel: 'LOW', pressure: 1.05, temperature: -180.5, bogRate: 0.32, level: 72 },
    { id: 2, name: 'TK-002 移动储罐', riskLevel: 'MEDIUM', pressure: 1.35, temperature: -155.0, bogRate: 0.55, level: 45 },
    { id: 3, name: 'TK-003 固定储罐', riskLevel: 'HIGH', pressure: 28.5, temperature: 25.0, bogRate: 0.62, level: 88 },
  ]
  updateTrendChart()
}

async function refreshData() {
  loading.value = true
  try {
    await loadTankOptions()
    const loaded = []
    for (const opt of tankOptions.value.slice(0, 4)) {
      try {
        const res = await request.get(`/iot/risk/tank/${opt.value}`)
        if (res.data) {
          const d = res.data
          loaded.push({ id: d.tankId, name: `${d.tankNo || ''} ${d.tankType || ''}`, riskLevel: d.riskLevel || 'LOW', pressure: d.pressure || 0, temperature: d.temperature || 0, bogRate: d.bogRate || 0, level: d.liquidLevel || 0 })
        }
      } catch { /* continue next */ }
    }
    if (loaded.length > 0) { facilities.value = loaded } else { loadMockData(); return }
    updateTrendChart()
  } catch { loadMockData() }
  finally { loading.value = false }
}

async function loadTankOptions() {
  try {
    const res = await request.get('/resource/tank/list', { params: { page: 1, size: 50 } })
    const tanks = res.data?.records || []
    tankOptions.value = tanks.map(t => ({ value: t.id, label: `${t.tankNo || ''} ${t.tankType || ''}` }))
    if (tankOptions.value.length > 0 && !calcForm.tankId) calcForm.tankId = tankOptions.value[0].value
  } catch {
    tankOptions.value = [{ value: 1, label: 'TK-001 液氢储罐' }, { value: 2, label: 'TK-002 液氢储罐' }, { value: 3, label: 'TK-003 高压气氢储罐' }, { value: 4, label: 'TK-004 液氢储罐' }]
  }
}

async function onTankChange(tankId) {
  if (!tankId) return
  try {
    const res = await request.get(`/iot/risk/tank/${tankId}`)
    if (res.data) {
      calcForm.temperature = res.data.temperature ?? calcForm.temperature
      calcForm.pressure = res.data.pressure ?? calcForm.pressure
      calcResult.value = { riskLevel: res.data.riskLevel || 'LOW', riskScore: res.data.riskScore || 0, suggestion: res.data.suggestion || '' }
    }
  } catch { /* 加载失败不覆盖已有值 */ }
}

async function handleCalculate() {
  if (!calcForm.tankId) return
  calculating.value = true
  try {
    const res = await request.get(`/iot/risk/tank/${calcForm.tankId}`)
    if (res.data) {
      calcForm.temperature = res.data.temperature ?? calcForm.temperature
      calcForm.pressure = res.data.pressure ?? calcForm.pressure
      calcResult.value = { riskLevel: res.data.riskLevel || 'LOW', riskScore: res.data.riskScore || 0, suggestion: res.data.suggestion || '' }
    }
  } catch {
    const level = calcForm.pressure > 1.2 ? 'HIGH' : calcForm.temperature > -160 ? 'MEDIUM' : 'LOW'
    calcResult.value = { riskLevel: level, suggestion: level === 'HIGH' ? 'BOG蒸发率超标，建议开启再液化系统' : level === 'MEDIUM' ? '接近安全阈值，请密切监控' : '当前风险较低，无需特别处理' }
  }
  calculating.value = false
}

function handleResize() { trendChart?.resize() }

onMounted(async () => {
  await nextTick(); initTrend()
  await refreshData()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  trendChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #f59e0b; }

.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 12px 16px; }
.card-desc { color: #64748b; font-size: 12px; font-weight: 400; }
.mt-16 { margin-top: 16px; }
.mb-16 { margin-bottom: 16px; }
.empty-hint { text-align: center; color: #64748b; padding: 24px; font-size: 13px; }

/* ---- Risk rows ---- */
.risk-list { padding: 0; }
.risk-row {
  display: flex; align-items: center; gap: 16px; padding: 14px 20px;
  border-bottom: 1px solid rgba(51,65,85,0.25); transition: background 0.2s;
}
.risk-row:last-child { border-bottom: none; }
.risk-row:hover { background: rgba(59,130,246,0.03); }
.risk-row.risk-HIGH { animation: breathe 2s infinite; border-color: rgba(239,68,68,0.15); }
@keyframes breathe { 0%,100%{box-shadow:0 0 4px rgba(239,68,68,0.1)} 50%{box-shadow:0 0 20px rgba(239,68,68,0.25)} }

.r-left { display: flex; align-items: center; gap: 12px; min-width: 180px; }
.r-level-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.dot-HIGH { background: #f87171; box-shadow: 0 0 8px rgba(239,68,68,0.5); }
.dot-MEDIUM { background: #fbbf24; box-shadow: 0 0 6px rgba(251,191,36,0.4); }
.dot-LOW { background: #4ade80; box-shadow: 0 0 4px rgba(74,222,128,0.3); }

.r-info { display: flex; flex-direction: column; gap: 2px; }
.r-name { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.r-bog { font-size: 11px; color: #94a3b8; font-family: 'JetBrains Mono', monospace; }
.r-bog.text-danger { color: #f87171; }
.r-bog.text-warn { color: #fbbf24; }

.r-metrics { display: flex; gap: 24px; flex: 1; }
.r-m { display: flex; flex-direction: column; gap: 2px; }
.r-m-l { font-size: 10px; color: #475569; text-transform: uppercase; letter-spacing: 0.5px; }
.r-m-v { font-size: 13px; font-weight: 600; color: #cbd5e1; font-family: 'JetBrains Mono', monospace; }

.r-tag { flex-shrink: 0; }

/* ---- Trend chart ---- */
.chart { width: 100%; height: 300px; }

/* ---- Calculator ---- */
.calc-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.calc-hint { color: #94a3b8; font-size: 13px; margin-right: 8px; }
.calc-result { display: flex; align-items: center; gap: 12px; margin-left: auto; }
.calc-score { font-size: 18px; font-weight: 800; }
.calc-sug { font-size: 12px; color: #94a3b8; max-width: 320px; }
</style>
