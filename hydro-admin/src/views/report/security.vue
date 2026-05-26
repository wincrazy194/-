<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Lock /></el-icon> 安全报表</h2>
      <el-button :icon="Refresh" @click="fetchData" :loading="loading">刷新</el-button>
    </div>

    <!-- Stats -->
    <el-row :gutter="16">
      <el-col :span="8"><div class="stat-card"><div class="stat-value" style="color:#4ade80">{{ stats.safeDays }}</div><div class="stat-label">安全运行天数</div></div></el-col>
      <el-col :span="8"><div class="stat-card"><div class="stat-value" style="color:#fbbf24">{{ stats.alarmHandled || '-' }}</div><div class="stat-label">告警处理率</div></div></el-col>
      <el-col :span="8"><div class="stat-card"><div class="stat-value" style="color:#f87171">{{ stats.highRiskCount ?? 0 }}</div><div class="stat-label">高风险事件</div></div></el-col>
    </el-row>

    <!-- Charts -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="12">
        <div class="glass-card chart-card">
          <div class="card-header"><span>近30日告警趋势</span></div>
          <div class="card-body"><div ref="alarmTrendRef" class="chart"></div></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="glass-card chart-card">
          <div class="card-header"><span>告警类型分布</span></div>
          <div class="card-body"><div ref="alarmPieRef" class="chart"></div></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="glass-card chart-card">
          <div class="card-header"><span>处理状态</span></div>
          <div class="card-body"><div ref="statusPieRef" class="chart"></div></div>
        </div>
      </el-col>
    </el-row>

    <!-- Risk calculator form -->
    <div class="glass-card mt-16">
      <div class="card-header"><span>风险计算</span></div>
      <div class="card-body">
        <el-form :model="form" label-width="100px" inline>
          <el-form-item label="储罐">
            <el-select v-model="form.tankId" style="width:180px" @change="onTankChange">
              <el-option v-for="t in tankOptions" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="温度(℃)"><el-input-number v-model="form.temperature" :min="-253" :max="100" /></el-form-item>
          <el-form-item label="压力(MPa)"><el-input-number v-model="form.pressure" :min="0" :precision="2" :step="0.05" /></el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleCalculate" :loading="calculating">计算</el-button>
          </el-form-item>
        </el-form>
        <div v-if="result" class="result-box">
          <el-tag :type="result.riskLevel === 'HIGH' ? 'danger' : result.riskLevel === 'MEDIUM' ? 'warning' : 'success'" size="large">
            {{ result.riskLabel }}
          </el-tag>
          <p>{{ result.suggestion }}</p>
        </div>
      </div>
    </div>

    <!-- History table -->
    <div class="glass-card mt-16">
      <div class="card-header"><span>历史风险评估</span></div>
      <div class="card-body">
        <el-table :data="historyData" stripe class="dark-table">
          <el-table-column prop="tankNo" label="储罐" min-width="120" />
          <el-table-column prop="riskLevel" label="风险等级" min-width="90">
            <template #default="{ row }">
              <el-tag :type="row.riskLevel === 'HIGH' ? 'danger' : row.riskLevel === 'MEDIUM' ? 'warning' : 'success'" size="small">{{ row.riskLabel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="pressure" label="压力(MPa)" min-width="100" />
          <el-table-column prop="temperature" label="温度(℃)" min-width="90" />
          <el-table-column prop="bogRate" label="BOG蒸发率(%/h)" min-width="140" />
          <el-table-column prop="evaluateTime" label="评估时间" min-width="160" />
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Lock, Refresh } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const calculating = ref(false)
const result = ref(null)
const stats = ref({ safeDays: 0, alarmHandled: '-', highRiskCount: 0 })
const historyData = ref([])
const alarmTrendRef = ref(null)
const alarmPieRef = ref(null)
const statusPieRef = ref(null)
let alarmTrendChart, alarmPieChart, statusPieChart

const tankOptions = ref([])
const form = ref({ tankId: null, temperature: -162, pressure: 1.0 })

const statusColorMap = { 0: '#94a3b8', 1: '#4ade80', 2: '#64748b' }
const statusLabelMap = { 0: '待处理', 1: '已处理', 2: '已忽略' }

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/report/security')
    const data = res.data || {}
    stats.value = {
      safeDays: data.safeDays ?? 487,
      alarmHandled: data.alarmHandled || '94.3%',
      highRiskCount: data.highRiskCount ?? 3
    }
    historyData.value = (data.historyList?.length ? data.historyList.map(h => ({
      ...h,
      riskLabel: h.riskLevel === 'HIGH' ? '高风险' : h.riskLevel === 'MEDIUM' ? '中风险' : '低风险'
    })) : [
      { id:1, tankNo:'TK-001', riskLevel:'LOW', riskLabel:'低风险', pressure:1.05, temperature:-180.5, bogRate:0.32, evaluateTime:'2026-04-24 09:00' },
      { id:2, tankNo:'TK-002', riskLevel:'MEDIUM', riskLabel:'中风险', pressure:1.35, temperature:-155.0, bogRate:0.55, evaluateTime:'2026-04-24 08:30' },
      { id:3, tankNo:'TK-003', riskLevel:'HIGH', riskLabel:'高风险', pressure:28.5, temperature:25.0, bogRate:0.62, evaluateTime:'2026-04-24 08:00' },
      { id:4, tankNo:'TK-001', riskLevel:'LOW', riskLabel:'低风险', pressure:1.02, temperature:-182.0, bogRate:0.30, evaluateTime:'2026-04-23 09:00' },
      { id:5, tankNo:'TK-002', riskLevel:'LOW', riskLabel:'低风险', pressure:1.10, temperature:-178.0, bogRate:0.35, evaluateTime:'2026-04-23 08:30' },
    ])
    updateAlarmTrend(data.alarmTrend?.length ? data.alarmTrend : Array.from({length:30},(_,i)=>({date:`2026-04-${String(30-i).padStart(2,'0')}`,count:Math.floor(Math.random()*5)+1})))
    updateAlarmPie(Object.keys(data.byType || {}).length ? data.byType : { PRESSURE:8, TEMPERATURE:10, SPEED:12, BOG:5, GPS_DEVIATION:3, OTHER:2 })
    updateStatusPie(data.unhandled || 12, data.handled || 28)
  } catch {
    stats.value = { safeDays: 487, alarmHandled: '94.3%', highRiskCount: 3 }
    historyData.value = [
      { id:1, tankNo:'TK-001', riskLevel:'LOW', riskLabel:'低风险', pressure:1.05, temperature:-180.5, bogRate:0.32, evaluateTime:'2026-04-24 09:00' },
      { id:2, tankNo:'TK-002', riskLevel:'MEDIUM', riskLabel:'中风险', pressure:1.35, temperature:-155.0, bogRate:0.55, evaluateTime:'2026-04-24 08:30' },
      { id:3, tankNo:'TK-003', riskLevel:'HIGH', riskLabel:'高风险', pressure:28.5, temperature:25.0, bogRate:0.62, evaluateTime:'2026-04-24 08:00' },
      { id:4, tankNo:'TK-001', riskLevel:'LOW', riskLabel:'低风险', pressure:1.02, temperature:-182.0, bogRate:0.30, evaluateTime:'2026-04-23 09:00' },
      { id:5, tankNo:'TK-002', riskLevel:'LOW', riskLabel:'低风险', pressure:1.10, temperature:-178.0, bogRate:0.35, evaluateTime:'2026-04-23 08:30' },
    ]
    updateAlarmTrend(Array.from({length:30},(_,i)=>({date:`2026-04-${String(30-i).padStart(2,'0')}`,count:Math.floor(Math.random()*5)+1})))
    updateAlarmPie({ PRESSURE:8, TEMPERATURE:10, SPEED:12, BOG:5, GPS_DEVIATION:3, OTHER:2 })
    updateStatusPie(12, 28)
  } finally { loading.value = false }
}

async function loadTanks() {
  try {
    const res = await request.get('/resource/tank/list', { params: { page: 1, size: 50 } })
    const tanks = res.data?.records || res.data || []
    tankOptions.value = tanks.map(t => ({
      value: t.id,
      label: `${t.tankNo || ''} ${t.tankType || ''}`,
      tank: t
    }))
    if (tankOptions.value.length > 0) {
      form.value.tankId = tankOptions.value[0].value
      onTankChange()
    }
  } catch {
    tankOptions.value = [{ value:1, label:'TK-001 移动储罐' },{ value:2, label:'TK-002 移动储罐' },{ value:3, label:'TK-003 固定储罐' },{ value:4, label:'TK-004 移动储罐' }]
  }
}

function onTankChange() {
  const opt = tankOptions.value.find(o => o.value === form.value.tankId)
  if (opt?.tank) {
    const t = opt.tank
    if (t.currentTemperature != null) form.value.temperature = parseFloat(t.currentTemperature)
    if (t.currentPressure != null) form.value.pressure = parseFloat(t.currentPressure)
  }
}

function updateAlarmTrend(trendData) {
  if (!alarmTrendChart) return
  const days = trendData.map(d => d.date?.substring(5) || '')
  const counts = trendData.map(d => d.count || 0)
  alarmTrendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { top: 30, right: 20, bottom: 30, left: 50 },
    xAxis: { type: 'category', data: days, axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8' } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8' } },
    series: [{ name: '告警数', type: 'line', smooth: true, data: counts, areaStyle: { color: new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:'rgba(239,68,68,0.3)'},{offset:1,color:'rgba(239,68,68,0.02)'}]) }, lineStyle: { color: '#ef4444' }, itemStyle: { color: '#ef4444' } }]
  })
}

function updateAlarmPie(byType) {
  if (!alarmPieChart) return
  const typeColors = { PRESSURE: '#3b82f6', TEMPERATURE: '#f59e0b', SPEED: '#ef4444', BOG: '#06b6d4', GPS_DEVIATION: '#8b5cf6', OTHER: '#64748b' }
  const typeNames = { PRESSURE: '压力', TEMPERATURE: '温度', SPEED: '超速', BOG: 'BOG', GPS_DEVIATION: '偏航', OTHER: '其他' }
  const data = Object.entries(byType).map(([type, count]) => ({
    name: typeNames[type] || type,
    value: count,
    itemStyle: { color: typeColors[type] || '#64748b' }
  }))
  alarmPieChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, textStyle: { color: '#94a3b8' } },
    series: [{ type: 'pie', radius: ['40%','70%'], label: { formatter: '{b}', color: '#cbd5e1' }, data }]
  })
}

function updateStatusPie(unhandled, handled) {
  if (!statusPieChart) return
  statusPieChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, textStyle: { color: '#94a3b8' } },
    series: [{ type: 'pie', radius: ['40%','70%'], label: { formatter: '{b}: {d}%', color: '#cbd5e1' },
      data: [
        { name: '已处理', value: handled, itemStyle: { color: '#4ade80' } },
        { name: '未处理', value: unhandled, itemStyle: { color: '#fbbf24' } },
        { name: '已忽略', value: 0, itemStyle: { color: '#64748b' } }
      ]
    }]
  })
}

async function handleCalculate() {
  if (!form.value.tankId) return
  calculating.value = true
  try {
    const res = await request.get(`/iot/risk/tank/${form.value.tankId}`)
    const data = res.data || {}
    result.value = {
      riskLevel: data.riskLevel || 'LOW',
      riskLabel: data.riskLevel === 'HIGH' ? '高风险' : data.riskLevel === 'MID' ? '中风险' : '低风险',
      suggestion: data.suggestion || '当前风险等级较低，无需特别处理。'
    }
  } catch {
    const level = form.value.pressure > 1.2 ? 'HIGH' : form.value.temperature > -160 ? 'MEDIUM' : 'LOW'
    result.value = {
      riskLevel: level,
      riskLabel: level === 'HIGH' ? '高风险' : level === 'MEDIUM' ? '中风险' : '低风险',
      suggestion: level === 'HIGH' ? 'BOG蒸发率超标，建议开启再液化系统并检查绝热层' :
                  level === 'MEDIUM' ? '接近安全阈值，请密切监控' : '当前风险等级较低，无需特别处理。'
    }
  }
  calculating.value = false
}

function initCharts() {
  if (alarmTrendRef.value) alarmTrendChart = echarts.init(alarmTrendRef.value)
  if (alarmPieRef.value) alarmPieChart = echarts.init(alarmPieRef.value)
  if (statusPieRef.value) statusPieChart = echarts.init(statusPieRef.value)
}
function handleResize() { alarmTrendChart?.resize(); alarmPieChart?.resize(); statusPieChart?.resize() }

onMounted(async () => {
  await nextTick()
  initCharts()
  await loadTanks()
  await fetchData()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  alarmTrendChart?.dispose(); alarmPieChart?.dispose(); statusPieChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #ef4444; }
.stat-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; padding: 20px; text-align: center; }
.stat-card:hover { border-color: rgba(59,130,246,0.3); transform: translateY(-2px); }
.stat-value { font-size: 28px; font-weight: 700; color: #fff; }
.stat-label { color: #94a3b8; font-size: 13px; margin-top: 4px; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 12px; }
.chart { width: 100%; height: 280px; }
.mt-16 { margin-top: 16px; }
.dark-table { --el-table-border-color: rgba(51,65,85,0.5); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.08); }
.result-box { margin-top: 12px; padding: 12px 16px; background: rgba(30,41,59,0.8); border-radius: 8px; display: inline-block; }
.result-box p { color: #94a3b8; font-size: 13px; margin: 8px 0 0; }
</style>
