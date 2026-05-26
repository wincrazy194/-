<template>
  <div class="dashboard" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Odometer /></el-icon>
        数据驾驶舱
      </h2>
      <p class="page-desc">实时监控氢储运全链路关键指标，智能分析运营态势</p>
    </div>

    <!-- Stat cards — 4 equal -->
    <el-row :gutter="16">
      <el-col :span="6">
        <div class="stat-card" @click="$router.push('/order/list')">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(96,165,250,0.15), rgba(96,165,250,0.05))">
            <el-icon :size="22" color="#60a5fa"><Tickets /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">今日运量</div>
            <div class="stat-value">{{ stats.todayTrips }}</div>
            <div class="stat-desc" :class="stats.todayTripsChange >= 0 ? 'up' : 'down'">
              {{ stats.todayTripsChange > 0 ? '+' : '' }}{{ stats.todayTripsChange }}% 较昨日
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" @click="$router.push('/monitor/vehicle')">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(52,211,153,0.15), rgba(52,211,153,0.05))">
            <el-icon :size="22" color="#34d399"><Monitor /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">在线车辆</div>
            <div class="stat-value">
              {{ stats.onlineVehicles }}<span class="stat-sub">/{{ stats.totalVehicles }}</span>
            </div>
            <div class="stat-desc">在线率 {{ stats.vehicleOnlineRate }}%</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" @click="$router.push('/monitor/alarm')">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(251,146,60,0.15), rgba(251,146,60,0.05))">
            <el-icon :size="22" color="#fb923c"><WarningFilled /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">待处理预警</div>
            <div class="stat-value" :style="{ color: stats.pendingAlarms > 0 ? '#fb923c' : '#34d399' }">
              {{ stats.pendingAlarms }}
            </div>
            <div class="stat-desc" :class="stats.pendingAlarms > 0 ? 'warn' : ''">
              {{ stats.pendingAlarms > 0 ? '需要关注' : '一切正常' }}
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" @click="$router.push('/report/overview')">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(34,211,238,0.15), rgba(34,211,238,0.05))">
            <el-icon :size="22" color="#22d3ee"><TrendCharts /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">运行中订单</div>
            <div class="stat-value">{{ stats.runningOrders }}</div>
            <div class="stat-desc">准时率 {{ stats.onTimeRate }}%</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Charts row -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="16">
        <div class="glass-card">
          <div class="card-header"><span>近7日运量趋势</span></div>
          <div class="card-body">
            <div ref="trendChartRef" class="chart chart-large"></div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="glass-card" style="margin-bottom: 16px">
          <div class="card-header"><span>告警级别分布</span></div>
          <div class="card-body">
            <div ref="alarmChartRef" class="chart chart-mini"></div>
          </div>
        </div>
        <div class="glass-card">
          <div class="card-header"><span>订单类型占比</span></div>
          <div class="card-body">
            <div ref="pieChartRef" class="chart chart-mini"></div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Tank monitoring row -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="24">
        <div class="glass-card">
          <div class="card-header">
            <span>储罐实时监控</span>
            <el-tag size="small" :type="tankAlertCount > 0 ? 'danger' : 'success'">
              {{ tankAlertCount > 0 ? tankAlertCount + ' 告警' : '全部正常' }}
            </el-tag>
          </div>
          <div class="card-body">
            <div v-if="tanks.length === 0" class="empty-hint">暂无储罐数据</div>
            <div v-else class="tank-progress-row">
              <div class="tank-progress-item" v-for="tank in tanks" :key="tank.id" :class="{ 'tank-danger': isOverpressure(tank.currentPressure) }">
                <div class="tank-progress-ring">
                  <el-progress
                    type="dashboard"
                    :percentage="tankProgressPct(tank.currentPressure)"
                    :color="pressureColor(tank.currentPressure)"
                    :stroke-width="8"
                    :width="110"
                  >
                    <template #default="{ percentage }">
                      <span class="tank-ring-value" :style="{ color: pressureColor(tank.currentPressure) }">
                        {{ tank.currentPressure || 0 }}
                      </span>
                      <span class="tank-ring-unit">MPa</span>
                    </template>
                  </el-progress>
                </div>
                <div class="tank-progress-info">
                  <div class="tank-progress-no">{{ tank.tankNo }}</div>
                  <el-tag size="small" :type="tank.status === 1 ? 'success' : 'info'">
                    {{ tank.status === 1 ? '运行' : '停用' }}
                  </el-tag>
                  <div class="tank-progress-meta">
                    <span>液位 {{ tank.currentLiquidLevel || 0 }}%</span>
                    <span>BOG {{ tank.bogRate || 0 }}%</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Recent order + alarm lists -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="12">
        <div class="glass-card">
          <div class="card-header">
            <span>最近订单</span>
            <el-button link type="primary" @click="$router.push('/order/list')">查看全部</el-button>
          </div>
          <div class="card-body list-body">
            <div v-if="recentOrders.length === 0" class="empty-hint">暂无订单</div>
            <div
              v-for="o in recentOrders"
              :key="o.id"
              class="list-item"
              @click="$router.push(`/order/detail/${o.id}`)"
            >
              <div class="list-left">
                <span class="list-no">{{ o.orderNo }}</span>
                <span class="list-desc">{{ o.cargoDesc }}</span>
              </div>
              <div class="list-right">
                <el-tag :type="statusType(o.stateMachine)" size="small">{{ stateLabel(o.stateMachine) }}</el-tag>
                <span class="list-time">{{ fmtShort(o.createTime) }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="glass-card">
          <div class="card-header">
            <span>最新预警</span>
            <el-button link type="primary" @click="$router.push('/monitor/alarm')">查看全部</el-button>
          </div>
          <div class="card-body list-body">
            <div v-if="recentAlarms.length === 0" class="empty-hint">暂无预警</div>
            <div
              v-for="a in recentAlarms"
              :key="a.id"
              class="list-item"
            >
              <div class="list-left">
                <span class="list-dot" :class="a.alarmLevel >= 2 ? 'dot-danger' : 'dot-warn'"></span>
                <span class="list-desc">{{ alarmTypeLabel(a.alarmType) }}：{{ a.alarmContent }}</span>
              </div>
              <div class="list-right">
                <el-tag :type="a.alarmLevel >= 2 ? 'danger' : 'warning'" size="small">
                  {{ a.alarmLevel >= 2 ? '严重' : '警告' }}
                </el-tag>
                <span class="list-time">{{ fmtShort(a.createTime) }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Activity feed -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>实时动态</span>
        <el-tag size="small" effect="plain">自动刷新</el-tag>
      </div>
      <div class="card-body activity-bar">
        <div v-if="activityItems.length === 0" class="empty-hint">暂无动态</div>
        <div class="activity-scroll" v-else>
          <div v-for="(item, idx) in activityItems" :key="idx" class="activity-chip" :class="'chip-' + item.type">
            <el-tag :type="activityChip(item.type)" size="small" effect="dark">{{ activityChipLabel(item.type) }}</el-tag>
            <span class="chip-text">{{ item.text }}</span>
            <span class="chip-time">{{ formatTime(item.createTime) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'
import { mockDashboardStats, mockDashboardTrendDays, mockDashboardAlarmStats, mockDashboardOrderTypes } from '@/mock/data'
import { Odometer, Tickets, Monitor, WarningFilled, TrendCharts } from '@element-plus/icons-vue'

const loading = ref(false)
const stats = ref({
  todayTrips: 0, todayTripsChange: 0,
  onlineVehicles: 0, totalVehicles: 0, vehicleOnlineRate: 0,
  onTimeRate: 0, pendingAlarms: 0, runningOrders: 0
})
const recentOrders = ref([])
const recentAlarms = ref([])
const tanks = ref([])
const activityItems = ref([])

const trendChartRef = ref(null)
const alarmChartRef = ref(null)
const pieChartRef = ref(null)
let trendChart, alarmChart, pieChart
let refreshTimer = null
let activityTimer = null

const statusMap = { 'CREATED':'info','DISPATCHED':'info','LOADING':'warning','ON_WAY':'','UNLOADING':'warning','FINISHED':'success','CANCELLED':'danger' }
const stateLabelMap = { 'CREATED':'已创建','DISPATCHED':'已调度','LOADING':'装货中','ON_WAY':'运输中','UNLOADING':'卸货中','FINISHED':'已完成','CANCELLED':'已取消' }
const alarmTypeMap = { 'PRESSURE':'压力','TEMP':'温度','SPEED':'超速','GPS_DEVIATION':'偏航','BOG':'BOG','OTHER':'其他' }

function statusType(s) { return statusMap[s] || 'info' }
function stateLabel(s) { return stateLabelMap[s] || s || '未知' }
function alarmTypeLabel(t) { return alarmTypeMap[t] || t || '未知' }
function formatTime(t) { if (!t) return ''; const d = new Date(t); return `${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}` }
function fmtShort(t) { if (!t) return '-'; const d = new Date(t); return `${d.getMonth()+1}/${d.getDate()} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}` }

function isOverpressure(p) { return p != null && Number(p) > 35 }
const tankAlertCount = computed(() => tanks.value.filter(t => isOverpressure(t.currentPressure)).length)
function tankProgressPct(pressure) { return Math.min(100, Math.round((Number(pressure) || 0) / 50 * 100)) }
function pressureColor(p) { const v = Number(p) || 0; return v > 42 ? '#ef4444' : v > 30 ? '#fbbf24' : '#4ade80' }

function activityChip(type) { return type === 'alarm' ? 'danger' : type === 'order' ? 'primary' : 'success' }
function activityChipLabel(type) { return type === 'alarm' ? '告警' : type === 'order' ? '订单' : '报价' }

// === Chart init ===
function initCharts() {
  if (trendChartRef.value) {
    trendChart = echarts.init(trendChartRef.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { top: 10, right: 20, bottom: 20, left: 50 },
      xAxis: { type: 'category', data: [], axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8' } },
      series: [{
        name: '运量(单)', type: 'line', smooth: true, data: [],
        areaStyle: { color: new echarts.graphic.LinearGradient(0,0,0,1, [{ offset:0, color:'rgba(59,130,246,0.3)' }, { offset:1, color:'rgba(59,130,246,0.02)' }]) },
        lineStyle: { color: '#3b82f6', width: 2 }, itemStyle: { color: '#3b82f6' }
      }]
    })
  }
  if (alarmChartRef.value) {
    alarmChart = echarts.init(alarmChartRef.value)
    alarmChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { top: 8, right: 8, bottom: 20, left: 40 },
      xAxis: { type: 'category', data: ['提示','警告','严重'], axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8', fontSize: 10 } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8', fontSize: 10 } },
      series: [{ type: 'bar', data: [{ value:0, itemStyle:{ color:'#fbbf24' } }, { value:0, itemStyle:{ color:'#f97316' } }, { value:0, itemStyle:{ color:'#ef4444' } }], barWidth: 24, itemStyle: { borderRadius: [4,4,0,0] } }]
    })
  }
  if (pieChartRef.value) {
    pieChart = echarts.init(pieChartRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { color: '#94a3b8', fontSize: 10 }, itemWidth: 10, itemHeight: 10 },
      series: [{ type: 'pie', radius: ['45%','70%'], center: ['50%','40%'], label: { formatter: '{b}\n{d}%', color: '#cbd5e1', fontSize: 10 }, data: [] }]
    })
  }
}

function updateTrendChart(days) {
  if (!trendChart) return
  trendChart.setOption({ xAxis: { data: days.map(d => d.date) }, series: [{ data: days.map(d => d.count) }] })
}

function updateAlarmChart(counts) {
  if (!alarmChart) return
  alarmChart.setOption({ series: [{ data: [{ value: counts.info||0, itemStyle:{ color:'#fbbf24' } }, { value: counts.warning||0, itemStyle:{ color:'#f97316' } }, { value: counts.critical||0, itemStyle:{ color:'#ef4444' } }] }] })
}

const piePalette = ['#3b82f6','#34d399','#f59e0b','#a855f7','#06b6d4','#f97316','#8b5cf6','#ec4899','#14b8a6','#eab308']
function updatePieChart(items) {
  if (!pieChart) return
  pieChart.setOption({ series: [{ data: items.map(([name,value], i) => ({ name, value, itemStyle:{ color: piePalette[i % piePalette.length] } })) }] })
}

// === Data fetch ===
async function fetchDashboard() {
  loading.value = true
  try {
    const res = await request.get('/dashboard/enterprise')
    const data = res.data
    if (!data || (!data.todayTrips && !data.totalVehicles)) {
      /* mock fallback */ throw new Error('empty')
    }
    stats.value.todayTrips = data.todayTrips || 0
    const trendData = data.trendData || []
    const yesterdayTrips = trendData.length > 1 ? trendData[trendData.length - 2].count : 0
    stats.value.todayTripsChange = data.todayTripsTrend || 0
    stats.value.activeOrdersTrend = data.activeOrdersTrend || 0
    stats.value.onlineVehicles = data.onlineVehicles || 0
    stats.value.totalVehicles = data.totalVehicles || 0
    stats.value.vehicleOnlineRate = data.vehicleOnlineRate || 0
    stats.value.onTimeRate = data.onTimeRate || 0
    stats.value.pendingAlarms = data.pendingAlarms || 0
    stats.value.runningOrders = data.runningOrders || 0
    recentOrders.value = data.recentOrders || []
    recentAlarms.value = data.recentAlarms || []
    tanks.value = data.tanks || []
    updateTrendChart(trendData)
    updateAlarmChart(data.alarmLevelStats || {})
    const typeEntries = Object.entries(data.orderTypeStats || {})
    if (typeEntries.length > 0) updatePieChart(typeEntries)
  } catch (e) {
    /* mock */ stats.value = mockDashboardStats
    updateTrendChart(mockDashboardTrendDays)
    updateAlarmChart(mockDashboardAlarmStats)
    updatePieChart(Object.entries(mockDashboardOrderTypes))
  } finally {
    loading.value = false
  }
}

async function fetchActivity() {
  try {
    const today = new Date().toISOString().slice(0, 10)
    const [orderRes, alarmRes] = await Promise.all([
      request.get('/order/list', { params: { page: 1, size: 50 } }).catch(() => ({ data: {} })),
      request.get('/alarm/list', { params: { page: 1, size: 50 } }).catch(() => ({ data: {} }))
    ])
    const items = []
    const allOrders = orderRes.data?.records || orderRes.data || []
    const allAlarms = alarmRes.data?.records || alarmRes.data || []
    allOrders.filter(o => o.createTime?.startsWith(today)).slice(0, 3).forEach(o => {
      items.push({ type: 'order', createTime: o.createTime, text: `订单 ${o.orderNo} ${stateLabel(o.stateMachine)}` })
    })
    allAlarms.filter(a => a.createTime?.startsWith(today)).slice(0, 5).forEach(a => {
      items.push({ type: 'alarm', createTime: a.createTime, text: `${alarmTypeLabel(a.alarmType)}: ${a.alarmContent}` })
    })
    items.sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
    activityItems.value = items.slice(0, 8)
  } catch (e) { console.warn('Activity fetch failed:', e) }
}

function handleResize() { trendChart?.resize(); alarmChart?.resize(); pieChart?.resize() }

onMounted(async () => {
  initCharts()
  await fetchDashboard()
  await fetchActivity()
  refreshTimer = setInterval(fetchDashboard, 30000)
  activityTimer = setInterval(fetchActivity, 15000)
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  if (activityTimer) clearInterval(activityTimer)
  trendChart?.dispose(); alarmChart?.dispose(); pieChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.dashboard { padding: 0; }
.page-header { margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.page-desc { color: #64748b; font-size: 13px; margin-top: 6px; }

/* Stat cards */
.stat-card {
  background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; padding: 20px; display: flex; align-items: flex-start; gap: 14px;
  transition: all 0.2s ease; cursor: pointer;
}
.stat-card:hover { border-color: rgba(59, 130, 246, 0.3); transform: translateY(-2px); }
.stat-icon {
  width: 44px; height: 44px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.stat-body { flex: 1; }
.stat-label { font-size: 12px; color: #94a3b8; margin-bottom: 6px; }
.stat-value { font-size: 26px; font-weight: 700; color: #fff; line-height: 1; }
.stat-sub { font-size: 14px; font-weight: 400; color: #64748b; }
.stat-desc { font-size: 11px; color: #64748b; margin-top: 6px; }
.stat-desc.up { color: #4ade80; }
.stat-desc.down { color: #f87171; }
.stat-desc.warn { color: #fb923c; }

/* Glass card */
.glass-card {
  background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px; gap: 8px;
}
.card-body { padding: 12px 16px; }
.mt-16 { margin-top: 16px; }

/* Charts */
.chart { width: 100%; }
.chart-large { height: 380px; }
.chart-mini { height: 160px; }

/* Tank progress row */
.tank-progress-row { display: flex; gap: 20px; justify-content: center; flex-wrap: wrap; }
.tank-progress-item {
  display: flex; flex-direction: column; align-items: center; gap: 8px;
  padding: 8px 16px 12px; border-radius: 12px; transition: all 0.3s;
}
.tank-progress-item:hover { background: rgba(59, 130, 246, 0.04); }
.tank-progress-item.tank-danger { animation: breathe 2s ease-in-out infinite; }
.tank-progress-ring :deep(.el-progress__text) { display: flex; flex-direction: column; align-items: center; }
.tank-ring-value { font-size: 22px; font-weight: 700; line-height: 1; }
.tank-ring-unit { font-size: 10px; color: #64748b; margin-top: 2px; }
.tank-progress-info { text-align: center; }
.tank-progress-no { font-family: 'JetBrains Mono', monospace; font-size: 13px; font-weight: 600; color: #e2e8f0; margin-bottom: 4px; }
.tank-progress-meta { display: flex; gap: 12px; font-size: 10px; color: #64748b; margin-top: 6px; }

/* List items (order + alarm) */
.list-body { padding: 4px 0; }
.list-item {
  display: flex; justify-content: space-between; align-items: center;
  padding: 10px 16px; border-bottom: 1px solid rgba(51, 65, 85, 0.2);
  cursor: pointer; transition: background 0.15s;
}
.list-item:last-child { border-bottom: none; }
.list-item:hover { background: rgba(59, 130, 246, 0.04); }
.list-left { display: flex; flex-direction: column; gap: 3px; min-width: 0; flex: 1; }
.list-no { font-family: 'JetBrains Mono', monospace; font-size: 12px; font-weight: 600; color: #e2e8f0; }
.list-desc { font-size: 12px; color: #94a3b8; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.list-right { display: flex; align-items: center; gap: 12px; flex-shrink: 0; }
.list-time { font-size: 11px; color: #64748b; font-family: 'JetBrains Mono', monospace; }
.list-dot { width: 7px; height: 7px; border-radius: 50%; flex-shrink: 0; margin-right: 6px; }
.dot-danger { background: #ef4444; box-shadow: 0 0 6px rgba(239,68,68,0.4); }
.dot-warn { background: #fbbf24; box-shadow: 0 0 6px rgba(251,191,36,0.3); }

/* Activity bar */
.activity-bar { padding: 10px 16px; }
.activity-scroll { display: flex; gap: 10px; flex-wrap: wrap; }
.activity-chip {
  display: flex; align-items: center; gap: 8px;
  padding: 6px 12px; border-radius: 8px;
  background: rgba(30, 41, 59, 0.5); border: 1px solid rgba(51, 65, 85, 0.3);
}
.chip-alarm { border-color: rgba(239, 68, 68, 0.15); }
.chip-order { border-color: rgba(59, 130, 246, 0.15); }
.chip-bid { border-color: rgba(52, 211, 153, 0.15); }
.chip-text { font-size: 12px; color: #cbd5e1; max-width: 260px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.chip-time { font-size: 10px; color: #475569; white-space: nowrap; }

.empty-hint { text-align: center; color: #64748b; font-size: 13px; padding: 24px 0; }

@keyframes breathe {
  0%, 100% { box-shadow: 0 0 4px rgba(239, 68, 68, 0.15); }
  50% { box-shadow: 0 0 16px rgba(239, 68, 68, 0.4); }
}
</style>
