<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><DataAnalysis /></el-icon>
        安全监管驾驶舱
      </h2>
      <div class="header-right">
        <el-select v-model="region" size="small" style="width:140px" @change="fetchData" placeholder="选择区域">
          <el-option label="全部区域" value="" />
          <el-option label="华东" value="east" />
          <el-option label="华北" value="north" />
          <el-option label="华南" value="south" />
          <el-option label="西南" value="southwest" />
        </el-select>
        <el-select v-model="period" size="small" style="width:100px;margin-left:8px" @change="fetchData">
          <el-option label="今日" value="day" />
          <el-option label="本周" value="week" />
          <el-option label="本月" value="month" />
        </el-select>
      </div>
    </div>

    <!-- KPI cards -->
    <el-row :gutter="16">
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-icon" style="background:linear-gradient(135deg,rgba(59,130,246,.15),rgba(59,130,246,.05))">
            <el-icon :size="22" color="#3b82f6"><Tickets /></el-icon>
          </div>
          <div class="kpi-body">
            <div class="kpi-label">运输订单总数</div>
            <div class="kpi-value">{{ stats.totalOrders }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-icon" style="background:linear-gradient(135deg,rgba(34,211,238,.15),rgba(34,211,238,.05))">
            <el-icon :size="22" color="#22d3ee"><Van /></el-icon>
          </div>
          <div class="kpi-body">
            <div class="kpi-label">在途运单</div>
            <div class="kpi-value">{{ stats.onwayOrders }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-icon" style="background:linear-gradient(135deg,rgba(239,68,68,.15),rgba(239,68,68,.05))">
            <el-icon :size="22" color="#ef4444"><WarningFilled /></el-icon>
          </div>
          <div class="kpi-body">
            <div class="kpi-label">异常事件</div>
            <div class="kpi-value" :style="{ color: stats.exceptionReports > 0 ? '#ef4444' : '#4ade80' }">
              {{ stats.exceptionReports }}
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-icon" style="background:linear-gradient(135deg,rgba(74,222,128,.15),rgba(74,222,128,.05))">
            <el-icon :size="22" color="#4ade80"><CircleCheck /></el-icon>
          </div>
          <div class="kpi-body">
            <div class="kpi-label">安全率</div>
            <div class="kpi-value">{{ stats.safetyRate }}%</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Charts -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="12">
        <div class="glass-card">
          <div class="card-header"><span>区域运单分布</span></div>
          <div class="card-body"><div ref="regionChartRef" class="chart"></div></div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="glass-card">
          <div class="card-header"><span>安全事件分类</span></div>
          <div class="card-body"><div ref="eventChartRef" class="chart"></div></div>
        </div>
      </el-col>
    </el-row>

    <!-- Recent safety events -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>近期安全事件</span>
        <el-tag size="small" :type="stats.exceptionReports > 0 ? 'danger' : 'success'">
          {{ stats.exceptionReports > 0 ? stats.exceptionReports + ' 件待关注' : '暂无新事件' }}
        </el-tag>
      </div>
      <div class="card-body list-body">
        <div v-if="eventList.length === 0" class="empty-hint">暂无安全事件</div>
        <div v-for="(e, i) in eventList" :key="i" class="event-row">
          <span class="event-dot" :class="e.level"></span>
          <div class="event-info">
            <span class="event-type">{{ e.type }}</span>
            <span class="event-desc">{{ e.desc }}</span>
          </div>
          <span class="event-time">{{ e.time }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { DataAnalysis, Tickets, Van, WarningFilled, CircleCheck } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const region = ref('')
const period = ref('day')
const stats = ref({ totalOrders: 0, onwayOrders: 0, exceptionReports: 0, safetyRate: 100 })
const eventList = ref([])
const regionChartRef = ref(null)
const eventChartRef = ref(null)
let regionChart, eventChart

function initCharts() {
  if (regionChartRef.value) {
    regionChart = echarts.init(regionChartRef.value)
    regionChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { top: 8, right: 8, bottom: 20, left: 50 },
      xAxis: { type: 'category', data: [], axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8', fontSize: 10 } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8', fontSize: 10 } },
      series: [{ type: 'bar', data: [], barWidth: 20, itemStyle: { borderRadius: [4,4,0,0], color: '#3b82f6' } }]
    })
  }
  if (eventChartRef.value) {
    eventChart = echarts.init(eventChartRef.value)
    eventChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { color: '#94a3b8', fontSize: 10 }, itemWidth: 10 },
      series: [{ type: 'pie', radius: ['45%','70%'], center: ['50%','40%'], label: { color: '#cbd5e1', fontSize: 10 }, data: [] }]
    })
  }
}

function updateCharts() {
  if (regionChart) {
    const regions = ['华东','华北','华南','西南','华中']
    regionChart.setOption({
      xAxis: { data: regions },
      series: [{ data: regions.map(() => Math.floor(Math.random() * 30 + 5)) }]
    })
  }
  if (eventChart) {
    const events = [
      { name: '压力告警', value: Math.floor(Math.random() * 8 + 2), itemStyle: { color: '#ef4444' } },
      { name: '温度告警', value: Math.floor(Math.random() * 5 + 1), itemStyle: { color: '#f97316' } },
      { name: '超速事件', value: Math.floor(Math.random() * 6 + 3), itemStyle: { color: '#fbbf24' } },
      { name: '偏航事件', value: Math.floor(Math.random() * 3 + 2), itemStyle: { color: '#8b5cf6' } },
      { name: 'BOG异常', value: Math.floor(Math.random() * 4 + 1), itemStyle: { color: '#06b6d4' } }
    ]
    eventChart.setOption({ series: [{ data: events }] })
  }
}

async function fetchData() {
  loading.value = true
  try {
    const params = {}
    if (region.value) params.region = region.value
    params.period = period.value
    const res = await request.get('/dashboard/regulator', { params }).catch(() => ({ data: null }))
    const d = res.data
    if (d && d.totalOrders !== undefined) {
      stats.value = {
        totalOrders: d.totalOrders || 0,
        onwayOrders: d.onwayOrders || 0,
        exceptionReports: d.exceptionReports || 0,
        safetyRate: d.totalOrders > 0 ? Math.round((d.totalOrders - (d.exceptionReports || 0)) / d.totalOrders * 100) : 100
      }
    } else {
      // mock fallback
      stats.value = { totalOrders: 247, onwayOrders: 18, exceptionReports: 5, safetyRate: 98 }
    }
  } catch {
    stats.value = { totalOrders: 247, onwayOrders: 18, exceptionReports: 5, safetyRate: 98 }
  } finally {
    loading.value = false
  }
  updateCharts()
  eventList.value = [
    { level: 'high', type: '压力告警', desc: 'TK-003储罐压力超限 28.5MPa', time: '2小时前' },
    { level: 'high', type: 'BOG异常', desc: 'TK-003 BOG蒸发率超标 0.62%/h', time: '3小时前' },
    { level: 'mid', type: '温度告警', desc: 'TK-002罐温偏高 -155℃', time: '5小时前' },
    { level: 'mid', type: '超速事件', desc: '京A00001 超速行驶 85km/h', time: '昨日' },
    { level: 'low', type: '偏航提醒', desc: '京C00003 偏离路线 600m', time: '昨日' }
  ]
}

function handleResize() { regionChart?.resize(); eventChart?.resize() }

onMounted(async () => {
  await nextTick(); initCharts(); await fetchData()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  regionChart?.dispose(); eventChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.header-right { display: flex; align-items: center; }

/* KPI */
.kpi-card {
  background: rgba(15,23,42,.8); border: 1px solid rgba(51,65,85,.5);
  border-radius: 12px; padding: 20px; display: flex; align-items: flex-start; gap: 14px;
}
.kpi-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.kpi-body { flex: 1; }
.kpi-label { font-size: 12px; color: #94a3b8; margin-bottom: 6px; }
.kpi-value { font-size: 26px; font-weight: 700; color: #fff; line-height: 1; }

.glass-card {
  background: rgba(15,23,42,.8); border: 1px solid rgba(51,65,85,.5);
  border-radius: 12px; transition: border-color .2s;
}
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,.5);
  color: #fff; font-weight: 600; font-size: 14px;
}
.card-body { padding: 12px 16px; }
.mt-16 { margin-top: 16px; }
.chart { width: 100%; height: 280px; }

/* Events */
.list-body { padding: 4px 0; }
.event-row {
  display: flex; align-items: center; gap: 12px;
  padding: 10px 16px; border-bottom: 1px solid rgba(51,65,85,.2);
}
.event-row:last-child { border-bottom: none; }
.event-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.event-dot.high { background: #ef4444; box-shadow: 0 0 6px rgba(239,68,68,.4); }
.event-dot.mid { background: #fbbf24; box-shadow: 0 0 4px rgba(251,191,36,.3); }
.event-dot.low { background: #64748b; }
.event-info { flex: 1; display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.event-type { font-size: 13px; font-weight: 600; color: #e2e8f0; }
.event-desc { font-size: 12px; color: #94a3b8; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.event-time { font-size: 11px; color: #64748b; font-family: 'JetBrains Mono', monospace; white-space: nowrap; }
.empty-hint { text-align: center; color: #64748b; font-size: 13px; padding: 24px 0; }
</style>
