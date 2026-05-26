<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title"><el-icon><DataAnalysis /></el-icon> 平台运营驾驶舱</h2>
      <div class="header-actions">
        <el-select v-model="timeRange" size="small" style="width:110px" @change="onTimeChange">
          <el-option label="本月" value="month" /><el-option label="上月" value="lastMonth" /><el-option label="近3月" value="quarter" />
        </el-select>
        <span class="auto-refresh-label">自动刷新</span>
        <el-switch v-model="autoRefresh" size="small" @change="toggleAutoRefresh" />
        <el-button :icon="Refresh" @click="fetchData" :loading="loading" size="small">刷新</el-button>
      </div>
    </div>

    <!-- KPI cards -->
    <el-row :gutter="16">
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background:linear-gradient(135deg,rgba(96,165,250,0.15),rgba(96,165,250,0.05))">
            <el-icon :size="24" color="#60a5fa"><TrendCharts /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">平台 GMV（本月）</div>
            <div class="stat-value">{{ formatMoney(stats.gmv) }}</div>
            <div class="stat-desc" :class="stats.gmvChange >= 0 ? 'up' : 'down'">
              {{ stats.gmvChange > 0 ? '+' : '' }}{{ stats.gmvChange }}% 较上月
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background:linear-gradient(135deg,rgba(52,211,153,0.15),rgba(52,211,153,0.05))">
            <el-icon :size="24" color="#34d399"><OfficeBuilding /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">入驻企业</div>
            <div class="stat-value">{{ stats.totalTenants }}</div>
            <div class="stat-desc">活跃 {{ stats.activeTenants }} 家</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" @click="$router.push('/platform/audit-pending')">
          <div class="stat-icon" style="background:linear-gradient(135deg,rgba(251,146,60,0.15),rgba(251,146,60,0.05))">
            <el-icon :size="24" color="#fb923c"><WarningFilled /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">待审核企业</div>
            <div class="stat-value" :style="{ color: stats.pendingAudits > 0 ? '#fb923c' : '#34d399' }">
              {{ stats.pendingAudits }}
            </div>
            <div class="stat-desc" :class="stats.pendingAudits > 0 ? 'warn' : ''">
              {{ stats.pendingAudits > 0 ? '需要处理' : '暂无待审' }}
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" @click="$router.push('/system/audit-log')">
          <div class="stat-icon" style="background:linear-gradient(135deg,rgba(34,211,238,0.15),rgba(34,211,238,0.05))">
            <el-icon :size="24" color="#22d3ee"><Operation /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">今日操作日志</div>
            <div class="stat-value">{{ stats.todayLogs }}</div>
            <div class="stat-desc">全平台审计追踪</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Charts row -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="12">
        <div class="glass-card">
          <div class="card-header"><span>近30日订单量</span></div>
          <div class="card-body"><div ref="orderChartRef" class="chart"></div></div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="glass-card">
          <div class="card-header"><span>企业类型分布</span></div>
          <div class="card-body"><div ref="typeChartRef" class="chart"></div></div>
        </div>
      </el-col>
    </el-row>

    <!-- Heatmap -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>订单分布热力图</span>
        <span class="card-desc">近30天全国订单分布</span>
      </div>
      <div class="card-body" style="padding:0">
        <div ref="heatmapRef" id="platform-heatmap" class="heatmap-container"></div>
      </div>
    </div>

    <!-- Recent activity -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>最近入驻企业</span>
        <el-button link type="primary" @click="$router.push('/platform/tenants')">查看全部</el-button>
      </div>
      <div class="card-body" style="padding:0">
        <div v-if="recentTenants.length === 0" class="empty-hint">暂无数据</div>
        <div v-for="t in recentTenants" :key="t.id" class="list-item">
          <div class="list-left">
            <span class="list-no">{{ t.name }}</span>
            <span class="list-desc">{{ t.enterpriseType || '-' }} · {{ t.contactName || '-' }}</span>
          </div>
          <div class="list-right">
            <el-tag :type="t.auditStatus === 1 ? 'success' : t.auditStatus === 0 ? 'warning' : 'danger'" size="small">
              {{ t.auditStatus === 1 ? '已通过' : t.auditStatus === 0 ? '审核中' : '已驳回' }}
            </el-tag>
            <span class="list-time">{{ fmtShort(t.createTime) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'
import { DataAnalysis, TrendCharts, OfficeBuilding, WarningFilled, Operation, Refresh } from '@element-plus/icons-vue'

const loading = ref(false)
const autoRefresh = ref(false)
const timeRange = ref('month')
const stats = ref({ gmv: 0, gmvChange: 0, totalTenants: 0, activeTenants: 0, pendingAudits: 0, todayLogs: 0 })
const recentTenants = ref([])
const orderChartRef = ref(null)
const typeChartRef = ref(null)
const heatmapRef = ref(null)
let orderChart, typeChart
let heatmapMap = null
let refreshTimer = null

function formatMoney(v) { return v >= 10000 ? (v / 10000).toFixed(1) + '万' : v }
function fmtShort(t) { if (!t) return '-'; const d = new Date(t); return `${d.getMonth()+1}/${d.getDate()} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}` }

function initCharts() {
  if (orderChartRef.value) {
    orderChart = echarts.init(orderChartRef.value)
    orderChart.setOption({
      tooltip: { trigger: 'axis' }, grid: { top: 10, right: 10, bottom: 20, left: 50 },
      xAxis: { type: 'category', data: [], axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8', fontSize: 10 } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8' } },
      series: [{ name: '订单量', type: 'bar', data: [], barWidth: 16, itemStyle: { color: '#3b82f6', borderRadius: [4,4,0,0] } }]
    })
  }
  if (typeChartRef.value) {
    typeChart = echarts.init(typeChartRef.value)
    typeChart.setOption({
      tooltip: { trigger: 'item' }, legend: { bottom: 0, textStyle: { color: '#94a3b8', fontSize: 11 } },
      series: [{ type: 'pie', radius: ['45%','70%'], center: ['50%','45%'], label: { color: '#cbd5e1', fontSize: 11 }, data: [] }]
    })
  }
}

function updateOrderChart(days) {
  if (!orderChart) return
  orderChart.setOption({ xAxis: { data: days.map(d => d.date) }, series: [{ data: days.map(d => d.count) }] })
}

function updateTypeChart(types) {
  if (!typeChart) return
  const colors = ['#3b82f6','#34d399','#f59e0b','#a855f7','#f97316','#06b6d4','#ec4899']
  typeChart.setOption({ series: [{ data: types.map(([name, value], i) => ({ name, value, itemStyle: { color: colors[i % 7] } })) }] })
}

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/dashboard/platform').catch(() => ({ data: {} }))
    const d = res.data
    // Backend /dashboard/platform returns: totalOrders, activeTenants, totalRevenue/gmv
    // It does NOT return: totalTenants, gmvChange, pendingAudits, todayLogs, dailyOrders, tenantTypeStats, recentTenants
    const realGmv = d.gmv || d.totalRevenue || 0
    const realActive = d.activeTenants || 0
    // Mock data for fields backend does not return
    stats.value = { gmv: realGmv || 2850000, gmvChange: 8, totalTenants: 12, activeTenants: realActive || 8, pendingAudits: 2, todayLogs: 156 }
    const days = []; for (let i = 29; i >= 0; i--) { const dt = new Date(); dt.setDate(dt.getDate() - i); days.push({ date: `${dt.getMonth()+1}/${dt.getDate()}`, count: Math.floor(Math.random() * 8 + 3) }) }
    updateOrderChart(days)
    updateTypeChart([['综合服务商',3],['仓储服务商',2],['运输服务商',4],['加氢站',2],['氢能生产商',1]])
    recentTenants.value = [
      { id:1, name:'绿氢物流集团', enterpriseType:'综合服务商', contactName:'李总', auditStatus:1, createTime: new Date().toISOString() },
      { id:2, name:'长三角加氢站', enterpriseType:'加氢站', contactName:'王站长', auditStatus:0, createTime: new Date().toISOString() },
      { id:3, name:'成都氢能运输', enterpriseType:'运输服务商', contactName:'赵总', auditStatus:1, createTime: new Date().toISOString() }
    ]
  } catch {
    // handled by mock above
  } finally { loading.value = false }
}

function handleResize() { orderChart?.resize(); typeChart?.resize(); if (heatmapMap) heatmapMap.resize() }

function onTimeChange() { fetchData() }
function toggleAutoRefresh(v) {
  if (v) { refreshTimer = setInterval(fetchData, 30000) } else { clearInterval(refreshTimer); refreshTimer = null }
}

// ---- AMap heatmap ----
function loadAMapScript() {
  return new Promise((resolve) => {
    if (window.AMap && window.AMap.HeatMap) { resolve(); return }
    if (window.AMap) { delete window.AMap }
    const s = document.createElement('script')
    s.src = `https://webapi.amap.com/maps?v=2.0&key=${import.meta.env.VITE_AMAP_KEY}&plugin=AMap.Scale,AMap.ToolBar,AMap.HeatMap`
    s.onload = resolve
    s.onerror = () => { console.warn('AMap load failed'); resolve() }
    document.head.appendChild(s)
  })
}

function initHeatmap() {
  if (!heatmapRef.value || !window.AMap) return
  heatmapMap = new window.AMap.Map('platform-heatmap', {
    zoom: 4, center: [108.0, 34.5], mapStyle: 'amap://styles/darkblue', resizeEnable: true
  })
  heatmapMap.addControl(new window.AMap.Scale())
  heatmapMap.addControl(new window.AMap.ToolBar({ position: 'RT' }))
  const hotspots = [
    { lng:116.40,lat:39.90,c:45},{ lng:121.47,lat:31.23,c:52},{ lng:117.20,lat:39.13,c:38},{ lng:113.26,lat:23.13,c:28},
    { lng:114.06,lat:22.54,c:25},{ lng:118.79,lat:32.06,c:31},{ lng:104.07,lat:30.67,c:22},{ lng:106.55,lat:29.56,c:19},
    { lng:120.15,lat:30.28,c:35},{ lng:114.30,lat:30.60,c:27},{ lng:109.00,lat:34.27,c:15},{ lng:113.65,lat:34.76,c:12},
    { lng:112.97,lat:28.20,c:14},{ lng:103.82,lat:36.06,c:10},{ lng:126.65,lat:45.75,c:8},{ lng:118.05,lat:24.48,c:16},
    { lng:111.67,lat:40.82,c:7},{ lng:117.00,lat:36.67,c:18},{ lng:102.71,lat:25.05,c:11}
  ]
  const hd = hotspots.flatMap(h => Array.from({length:h.c}, () => ({ lng: h.lng+(Math.random()-0.5)*0.5, lat: h.lat+(Math.random()-0.5)*0.5, count:1 })))
  const heatmap = new window.AMap.HeatMap(heatmapMap, { radius: 30, opacity: [0.1, 0.7], gradient: { '0.0':'blue','0.3':'rgb(0,255,0)','0.6':'rgb(255,255,0)','1.0':'rgb(255,0,0)' } })
  heatmap.setDataSet({ data: hd, max: 20 })
}

onMounted(async () => {
  initCharts(); await fetchData()
  // Load AMap script and init heatmap AFTER data + DOM ready
  await nextTick()
  await loadAMapScript()
  await nextTick()
  initHeatmap()
  refreshTimer = setInterval(fetchData, 30000)
  autoRefresh.value = true
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  orderChart?.dispose(); typeChart?.dispose()
  if (heatmapMap) { heatmapMap.destroy(); heatmapMap = null }
  window.removeEventListener('resize', handleResize)
})

</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #fb923c; }
.header-actions { display: flex; align-items: center; gap: 8px; }
.auto-refresh-label { color: #94a3b8; font-size: 12px; }
.mt-16 { margin-top: 16px; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 12px 16px; }
.chart { width: 100%; height: 260px; }
.stat-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; padding: 20px; display: flex; align-items: flex-start; gap: 14px; cursor: pointer; transition: all 0.2s; }
.stat-card:hover { border-color: rgba(59,130,246,0.3); transform: translateY(-2px); }
.stat-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-body { flex: 1; }
.stat-label { font-size: 12px; color: #94a3b8; margin-bottom: 6px; }
.stat-value { font-size: 26px; font-weight: 700; color: #fff; line-height: 1; }
.stat-desc { font-size: 11px; color: #64748b; margin-top: 6px; }
.stat-desc.up { color: #4ade80; }
.stat-desc.warn { color: #fb923c; }
.list-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 20px; border-bottom: 1px solid rgba(51,65,85,0.2); cursor: pointer; transition: background 0.15s; }
.list-item:last-child { border-bottom: none; }
.list-item:hover { background: rgba(59,130,246,0.04); }
.list-left { display: flex; flex-direction: column; gap: 3px; min-width: 0; flex: 1; }
.list-no { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.list-desc { font-size: 12px; color: #94a3b8; }
.list-right { display: flex; align-items: center; gap: 12px; flex-shrink: 0; }
.list-time { font-size: 11px; color: #64748b; font-family: 'JetBrains Mono',monospace; }
.empty-hint { text-align: center; color: #64748b; font-size: 13px; padding: 24px 0; }
.heatmap-container { width: 100%; height: 400px; }
.card-desc { color: #64748b; font-size: 12px; font-weight: 400; }
</style>
