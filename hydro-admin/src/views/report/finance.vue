<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Money /></el-icon> 运费报表</h2>
      <el-space>
        <el-date-picker v-model="dateRange" type="daterange" range-separator="至"
          start-placeholder="开始日期" end-placeholder="结束日期" @change="fetchData" class="date-picker" />
        <el-button type="primary" size="small" @click="handleExport">导出 Excel</el-button>
      </el-space>
    </div>

    <!-- Stats -->
    <el-row :gutter="16">
      <el-col :span="6"><div class="stat-card"><div class="stat-value">{{ stats.totalRevenue }}</div><div class="stat-label">总营收(元)</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-value">{{ stats.totalCost }}</div><div class="stat-label">总成本(元)</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-value" style="color:#4ade80">{{ stats.profit }}</div><div class="stat-label">净利润(元)</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-value">{{ stats.avgPerTrip }}</div><div class="stat-label">单趟均价(元)</div></div></el-col>
    </el-row>

    <!-- Charts -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="14">
        <div class="glass-card chart-card">
          <div class="card-header"><span>月度营收趋势</span></div>
          <div class="card-body"><div ref="revenueChartRef" class="chart"></div></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="glass-card chart-card">
          <div class="card-header"><span>路线营收占比</span></div>
          <div class="card-body"><div ref="routePieRef" class="chart"></div></div>
        </div>
      </el-col>
    </el-row>

    <!-- Route table -->
    <div class="glass-card mt-16">
      <div class="card-header"><span>路线运费明细</span></div>
      <div class="card-body">
        <el-table :data="tableData" stripe class="dark-table">
          <el-table-column prop="route" label="路线" width="200" />
          <el-table-column prop="totalTrips" label="总趟次" />
          <el-table-column prop="avgCost" label="平均运费(元)" />
          <el-table-column prop="totalRevenue" label="总营收(元)" />
          <el-table-column label="利润率" width="100">
            <template #default="{ row }">
              <span :style="{ color: row.profitMargin > 15 ? '#4ade80' : '#fbbf24' }">{{ row.profitMargin }}%</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Money } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const dateRange = ref([])
const stats = ref({ totalRevenue: 0, totalCost: 0, profit: 0, avgPerTrip: 0 })
const tableData = ref([])
const revenueChartRef = ref(null)
const routePieRef = ref(null)
let revenueChart, routePie

async function fetchData() {
  loading.value = true
  try {
    const params = {}
    if (dateRange.value?.length === 2) {
      params.startTime = dateRange.value[0].toISOString().slice(0, 19).replace('T', ' ')
      params.endTime = dateRange.value[1].toISOString().slice(0, 19).replace('T', ' ')
    }
    const res = await request.get('/report/finance', { params })
    const data = res.data || {}
    if (data.totalRevenue) {
      Object.assign(stats.value, data)
      tableData.value = data.routes || []
    } else {
      stats.value = { totalRevenue: 1340000, totalCost: 1080000, profit: 260000, avgPerTrip: 8550 }
      tableData.value = [
        { route: '北京 → 上海', totalTrips: 12, avgCost: 8500, totalRevenue: 102000, profitMargin: 18.5 },
        { route: '天津 → 广州', totalTrips: 8, avgCost: 12000, totalRevenue: 96000, profitMargin: 12.3 },
        { route: '上海 → 南京', totalTrips: 15, avgCost: 4200, totalRevenue: 63000, profitMargin: 22.1 },
        { route: '广州 → 深圳', totalTrips: 20, avgCost: 2800, totalRevenue: 56000, profitMargin: 25.0 },
        { route: '成都 → 重庆', totalTrips: 10, avgCost: 3500, totalRevenue: 35000, profitMargin: 15.8 }
      ]
    }
    updateRevenueChart()
    updateRoutePie()
  } catch (e) {
    /* mock */ stats.value = { totalRevenue: 1340000, totalCost: 1080000, profit: 260000, avgPerTrip: 8550 }
    /* mock */ tableData.value = [
      { route: '北京 → 上海', totalTrips: 12, avgCost: 8500, totalRevenue: 102000, profitMargin: 18.5 },
      { route: '天津 → 广州', totalTrips: 8, avgCost: 12000, totalRevenue: 96000, profitMargin: 12.3 },
      { route: '上海 → 南京', totalTrips: 15, avgCost: 4200, totalRevenue: 63000, profitMargin: 22.1 },
      { route: '广州 → 深圳', totalTrips: 20, avgCost: 2800, totalRevenue: 56000, profitMargin: 25.0 },
      { route: '成都 → 重庆', totalTrips: 10, avgCost: 3500, totalRevenue: 35000, profitMargin: 15.8 }
    ]
    updateRevenueChart(); updateRoutePie()
  } finally {
    loading.value = false
  }
}
function updateRevenueChart() {
  if (!revenueChart) return
  const months = tableData.value.map(r => r.route).slice(0, 6)
  revenueChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['总营收', '总成本'], bottom: 0, textStyle: { color: '#94a3b8' } },
    grid: { top: 30, right: 20, bottom: 60, left: 60 },
    xAxis: { type: 'category', data: months, axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8', rotate: 20 } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8', formatter: v => v >= 10000 ? (v/10000)+'万' : v } },
    series: [
      { name: '总营收', type: 'bar', data: tableData.value.map(r => r.totalRevenue), itemStyle: { color: '#3b82f6' } },
      { name: '总成本', type: 'bar', data: tableData.value.map(r => r.avgCost * r.totalTrips), itemStyle: { color: '#f97316' } }
    ]
  })
}

function updateRoutePie() {
  if (!routePie) return
  const colors = ['#3b82f6','#34d399','#f59e0b','#a855f7','#06b6d4']
  routePie.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, textStyle: { color: '#94a3b8' } },
    series: [{
      type: 'pie', radius: ['40%', '70%'],
      label: { formatter: '{b}: {d}%', color: '#cbd5e1' },
      data: tableData.value.map((r, i) => ({ name: r.route, value: r.totalRevenue, itemStyle: { color: colors[i % 5] } }))
    }]
  })
}

async function handleExport() {
  try {
    const params = {}
    if (dateRange.value?.length === 2) {
      params.startTime = dateRange.value[0].toISOString().slice(0, 19).replace('T', ' ')
      params.endTime = dateRange.value[1].toISOString().slice(0, 19).replace('T', ' ')
    }
    const res = await request.get('/report/export/orders/excel', { params, responseType: 'blob' })
    if (res.status === 204) {
      ElMessage.warning('暂无可导出的数据')
      return
    }
    const url = URL.createObjectURL(res.data)
    const a = document.createElement('a')
    a.href = url
    a.download = `运费报表_${new Date().toISOString().slice(0, 10)}.xlsx`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败，请检查后端服务是否启动')
  }
}

function downloadBlob(data, filename) {
  const url = window.URL.createObjectURL(new Blob([data]))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}
function initCharts() {
  if (revenueChartRef.value) revenueChart = echarts.init(revenueChartRef.value)
  if (routePieRef.value) routePie = echarts.init(routePieRef.value)
}
function handleResize() { revenueChart?.resize(); routePie?.resize() }

onMounted(async () => {
  await nextTick(); initCharts(); fetchData()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => { revenueChart?.dispose(); routePie?.dispose(); window.removeEventListener('resize', handleResize) })
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #34d399; }
.date-picker { width: 280px; }
.stat-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; padding: 20px; text-align: center; }
.stat-card:hover { border-color: rgba(59,130,246,0.3); transform: translateY(-2px); }
.stat-value { font-size: 28px; font-weight: 700; color: #fff; }
.stat-label { color: #94a3b8; font-size: 13px; margin-top: 4px; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 12px; }
.chart { width: 100%; height: 300px; }
.mt-16 { margin-top: 16px; }
.dark-table { --el-table-border-color: rgba(51,65,85,0.5); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.08); }
</style>
