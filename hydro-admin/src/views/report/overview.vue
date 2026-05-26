<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><TrendCharts /></el-icon>
        运营概览
      </h2>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        size="default"
        @change="fetchData"
        class="date-picker"
      />
    </div>

    <!-- Stat cards -->
    <el-row :gutter="16">
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-value">{{ overview.totalOrders || 0 }}</div>
          <div class="stat-label">总订单数</div>
          <div class="stat-desc">
            <span :class="overview.orderChange >= 0 ? 'up' : 'down'">
              {{ overview.orderChange > 0 ? '+' : '' }}{{ overview.orderChange || 0 }}% 环比
            </span>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-value">{{ overview.completedOrders || 0 }}</div>
          <div class="stat-label">已完成</div>
          <div class="stat-desc">完成率 {{ overview.completionRate || 0 }}%</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-value">¥{{ formatMoney(overview.totalRevenue || 0) }}</div>
          <div class="stat-label">总营收</div>
          <div class="stat-desc">
            <span :class="overview.revenueChange >= 0 ? 'up' : 'down'">
              {{ overview.revenueChange > 0 ? '+' : '' }}{{ overview.revenueChange || 0 }}% 环比
            </span>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card warning-card">
          <div class="stat-value" style="color: #fb923c">{{ overview.alarmCount || 0 }}</div>
          <div class="stat-label">告警次数</div>
          <div class="stat-desc">已处理 {{ overview.alarmHandled || 0 }} 次</div>
        </div>
      </el-col>
    </el-row>

    <!-- Charts row 1 -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="12">
        <div class="glass-card chart-card">
          <div class="card-header"><span>订单量趋势</span></div>
          <div class="card-body">
            <div ref="orderTrendRef" class="chart"></div>
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="glass-card chart-card">
          <div class="card-header"><span>营收统计</span></div>
          <div class="card-body">
            <div ref="revenueRef" class="chart"></div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Charts row 2 -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="10">
        <div class="glass-card chart-card">
          <div class="card-header"><span>告警类型分布</span></div>
          <div class="card-body">
            <div ref="alarmPieRef" class="chart"></div>
          </div>
        </div>
      </el-col>
      <el-col :span="14">
        <div class="glass-card chart-card">
          <div class="card-header"><span>订单状态分布</span></div>
          <div class="card-body">
            <div ref="orderStatusRef" class="chart"></div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'
import { TrendCharts } from '@element-plus/icons-vue'

const loading = ref(false)
const dateRange = ref([])
const overview = ref({
  totalOrders: 0, completedOrders: 0, totalRevenue: 0,
  alarmCount: 0, alarmHandled: 0, orderChange: 0,
  revenueChange: 0, completionRate: 0
})

const orderTrendRef = ref(null)
const revenueRef = ref(null)
const alarmPieRef = ref(null)
const orderStatusRef = ref(null)
let orderTrendChart, revenueChart, alarmPieChart, orderStatusChart

function formatMoney(v) {
  if (v >= 10000) return (v / 10000).toFixed(1) + '万'
  return v.toLocaleString()
}

function initCharts() {
  if (orderTrendRef.value) {
    orderTrendChart = echarts.init(orderTrendRef.value)
    orderTrendChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { top: 30, right: 20, bottom: 30, left: 50 },
      xAxis: {
        type: 'category', data: [], boundaryGap: false,
        axisLine: { lineStyle: { color: '#334155' } },
        axisLabel: { color: '#94a3b8' }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#1e293b' } },
        axisLabel: { color: '#94a3b8' }
      },
      series: [{
        name: '订单数', type: 'line', smooth: true, data: [],
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(59,130,246,0.3)' },
            { offset: 1, color: 'rgba(59,130,246,0.02)' }
          ])
        },
        lineStyle: { color: '#3b82f6', width: 2 },
        itemStyle: { color: '#3b82f6' }
      }]
    })
  }
  if (revenueRef.value) {
    revenueChart = echarts.init(revenueRef.value)
    revenueChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { top: 30, right: 20, bottom: 30, left: 60 },
      xAxis: {
        type: 'category', data: [],
        axisLine: { lineStyle: { color: '#334155' } },
        axisLabel: { color: '#94a3b8' }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#1e293b' } },
        axisLabel: { color: '#94a3b8', formatter: v => v >= 10000 ? (v / 10000) + '万' : v }
      },
      series: [{
        name: '营收(元)', type: 'bar', data: [],
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#34d399' },
            { offset: 1, color: 'rgba(52,211,153,0.1)' }
          ]),
          borderRadius: [4, 4, 0, 0]
        }
      }]
    })
  }
  if (alarmPieRef.value) {
    alarmPieChart = echarts.init(alarmPieRef.value)
    alarmPieChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 10, textStyle: { color: '#94a3b8' } },
      series: [{
        type: 'pie', radius: ['40%', '70%'], center: ['50%', '45%'],
        label: { formatter: '{b}: {d}%', color: '#cbd5e1' },
        data: []
      }]
    })
  }
  if (orderStatusRef.value) {
    orderStatusChart = echarts.init(orderStatusRef.value)
    orderStatusChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 10, textStyle: { color: '#94a3b8' } },
      grid: { top: 30, right: 30, bottom: 50, left: 100 },
      xAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#1e293b' } },
        axisLabel: { color: '#94a3b8' }
      },
      yAxis: {
        type: 'category', data: [],
        axisLine: { lineStyle: { color: '#334155' } },
        axisLabel: { color: '#94a3b8' }
      },
      series: [{
        name: '订单数', type: 'bar', data: [],
        itemStyle: {
          borderRadius: [0, 4, 4, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#3b82f6' },
            { offset: 1, color: '#60a5fa' }
          ])
        }
      }]
    })
  }
}

async function fetchData() {
  loading.value = true
  try {
    const params = {}
    if (dateRange.value?.length === 2) {
      params.startDate = dateRange.value[0].toISOString().slice(0, 10)
      params.endDate = dateRange.value[1].toISOString().slice(0, 10)
    }
    const res = await request.get('/report/overview', { params })
    const data = res.data || {}

    if (data.totalOrders !== undefined) {
      Object.assign(overview.value, data)
    } else {
      // Keep existing overview values as fallback
    }

    const days = data.days || []
    if (days.length > 0) {
      orderTrendChart?.setOption({
        xAxis: { data: days.map(d => d.date) },
        series: [{ data: days.map(d => d.count) }]
      })
      revenueChart?.setOption({
        xAxis: { data: days.map(d => d.date) },
        series: [{ data: days.map(d => d.revenue) }]
      })
    } else { /* mock trend */
      const labels = [], orderData = [], revData = []
      for (let i = 6; i >= 0; i--) { const d = new Date(); d.setDate(d.getDate() - i); labels.push(`${d.getMonth() + 1}/${d.getDate()}`); orderData.push(Math.floor(Math.random() * 10) + 5); revData.push(Math.floor(Math.random() * 50000) + 20000) }
      orderTrendChart?.setOption({ xAxis: { data: labels }, series: [{ data: orderData }] })
      revenueChart?.setOption({ xAxis: { data: labels }, series: [{ data: revData }] })
    }

    if (data.alarmTypes?.length > 0) {
      const alarmColors = { '压力': '#3b82f6', '温度': '#f59e0b', '超速': '#ef4444', '偏航': '#8b5cf6', 'BOG': '#06b6d4' }
      alarmPieChart?.setOption({
        series: [{
          data: data.alarmTypes.map(t => ({
            name: t.name, value: t.value,
            itemStyle: { color: alarmColors[t.name] || '#94a3b8' }
          }))
        }]
      })
    } else { /* mock pie */
      alarmPieChart?.setOption({ series: [{ data: [{ name: '压力', value: 4, itemStyle: { color: '#3b82f6' } }, { name: '温度', value: 3, itemStyle: { color: '#f59e0b' } }, { name: '超速', value: 5, itemStyle: { color: '#ef4444' } }, { name: '偏航', value: 2, itemStyle: { color: '#8b5cf6' } }, { name: 'BOG', value: 1, itemStyle: { color: '#06b6d4' } }] }] })
    }

    if (data.orderStatus?.length > 0) {
      orderStatusChart?.setOption({
        yAxis: { data: data.orderStatus.map(s => s.name).reverse() },
        series: [{ data: data.orderStatus.map(s => s.value).reverse() }]
      })
    } else { /* mock status */
      orderStatusChart?.setOption({ yAxis: { data: ['已创建', '已调度', '装货中', '运输中', '卸货中', '已完成'].reverse() }, series: [{ data: [2, 3, 1, 5, 1, 12].reverse() }] })
    }

    if (!data.totalOrders) { /* mock overview */
      overview.value = { totalOrders: 156, completedOrders: 142, totalRevenue: 780000, alarmCount: 23, alarmHandled: 19, orderChange: 12, revenueChange: 8, completionRate: 91 }
    }
  } catch {
    overview.value = { totalOrders: 156, completedOrders: 142, totalRevenue: 780000, alarmCount: 23, alarmHandled: 19, orderChange: 12, revenueChange: 8, completionRate: 91 }
  } finally {
    loading.value = false
  }
}

function handleResize() {
  orderTrendChart?.resize()
  revenueChart?.resize()
  alarmPieChart?.resize()
  orderStatusChart?.resize()
}

onMounted(async () => {
  initCharts()
  await fetchData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  orderTrendChart?.dispose()
  revenueChart?.dispose()
  alarmPieChart?.dispose()
  orderStatusChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 24px;
}
.page-title {
  font-size: 22px; font-weight: 700; color: #fff;
  display: flex; align-items: center; gap: 10px; margin: 0;
}
.page-title .el-icon { color: #3b82f6; }
.date-picker { width: 280px; }

.stat-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; padding: 20px;
  transition: all 0.2s ease; cursor: default;
}
.stat-card:hover { border-color: rgba(59, 130, 246, 0.3); transform: translateY(-2px); }
.stat-value { font-size: 28px; font-weight: 700; color: #fff; }
.stat-label { color: #94a3b8; font-size: 13px; margin-top: 4px; }
.stat-desc { font-size: 11px; color: #64748b; margin-top: 6px; }
.stat-desc.up { color: #4ade80; }
.stat-desc.down { color: #f87171; }
.warning-card { border-color: rgba(251, 146, 60, 0.3); }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px;
}
.card-body { padding: 12px; }
.chart-card .card-body { padding: 12px; }
.chart { width: 100%; height: 300px; }
.mt-16 { margin-top: 16px; }
</style>
