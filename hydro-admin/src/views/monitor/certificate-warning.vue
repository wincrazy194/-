<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><BellFilled /></el-icon> 证书到期预警</h2>
      <div>
        <el-button :icon="Refresh" @click="fetchAll" :loading="loading">刷新</el-button>
        <el-button type="warning" :icon="RefreshRight" @click="handleRefresh" :loading="refreshing">手动刷新状态</el-button>
      </div>
    </div>

    <!-- Stats -->
    <el-row :gutter="16" class="mb-16">
      <el-col :span="6">
        <div class="stat-card stat-expired">
          <div class="stat-value">{{ stats.expired || 0 }}</div>
          <div class="stat-label">已过期</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-urgent">
          <div class="stat-value">{{ stats.expiring || 0 }}</div>
          <div class="stat-label">即将到期（≤30天）</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-warning">
          <div class="stat-value">{{ stats.warning || 0 }}</div>
          <div class="stat-label">预警中（≤360天）</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-normal">
          <div class="stat-value">{{ stats.total || 0 }}</div>
          <div class="stat-label">总计</div>
        </div>
      </el-col>
    </el-row>

    <!-- Tabs: all warnings -->
    <div class="glass-card mb-16">
      <div class="card-header">
        <span>预警明细</span>
        <el-radio-group v-model="activeTab" size="small" @change="onTabChange">
          <el-radio-button label="all">全部预警</el-radio-button>
          <el-radio-button label="person">人员证书</el-radio-button>
          <el-radio-button label="qualification">企业资质</el-radio-button>
          <el-radio-button label="vehicle">车辆证书</el-radio-button>
        </el-radio-group>
      </div>
      <div class="card-body">
        <el-table :data="filteredData" stripe class="dark-table" v-loading="loading">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag :type="typeTag(row.sourceType)" size="small">{{ typeLabel(row.sourceType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="certType" label="证书/资质类型" width="130" show-overflow-tooltip />
          <el-table-column prop="certNo" label="编号" width="140" show-overflow-tooltip />
          <el-table-column prop="subjectName" label="所属对象" width="140" show-overflow-tooltip />
          <el-table-column prop="expireDate" label="到期日期" width="120" />
          <el-table-column label="剩余天数" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.expired ? 'danger' : row.expiring ? 'warning' : 'info'" size="small">
                {{ row.daysLeft }} 天
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="viewCertUrl(row)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- Trend chart: expiring count by days-left range -->
    <div class="glass-card">
      <div class="card-header"><span>到期分布</span></div>
      <div class="card-body">
        <div ref="chartRef" class="chart"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { BellFilled, Refresh, RefreshRight } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const refreshing = ref(false)
const activeTab = ref('all')
const allData = ref([])
const stats = ref({ expired: 0, expiring: 0, warning: 0, total: 0 })
const chartRef = ref(null)
let chart = null

const typeMap = {
  PERSON: ['人员证书', 'primary'],
  QUALIFICATION: ['企业资质', 'success'],
  VEHICLE: ['车辆证书', 'warning']
}
function typeLabel(t) { return typeMap[t]?.[0] || t }
function typeTag(t) { return typeMap[t]?.[1] || 'info' }

const statusMap = { 0: ['已失效', 'danger'], 1: ['有效', 'success'], 2: ['即将到期', 'warning'] }
function statusLabel(s) { return statusMap[s]?.[0] || '-' }
function statusTag(s) { return statusMap[s]?.[1] || 'info' }

const filteredData = computed(() => {
  if (activeTab.value === 'all') return allData.value
  const typeMap = { person: 'PERSON', qualification: 'QUALIFICATION', vehicle: 'VEHICLE' }
  return allData.value.filter(r => r.sourceType === typeMap[activeTab.value])
})

async function fetchAll() {
  loading.value = true
  try {
    const res = await request.get('/warning/certificate/all', { params: { daysWithin: 360 } })
    const data = res.data || {}
    allData.value = [
      ...(data.personCredentials || []),
      ...(data.tenantQualifications || []),
      ...(data.vehicleCertificates || [])
    ]
    // Sort by daysLeft ascending
    allData.value.sort((a, b) => a.daysLeft - b.daysLeft)

    stats.value = {
      expired: allData.value.filter(r => r.expired).length,
      expiring: allData.value.filter(r => r.expiring).length,
      warning: allData.value.length,
      total: (data.personCount || 0) + (data.qualificationCount || 0) + (data.vehicleCount || 0)
    }
    updateChart()
  } catch {
    /* mock */ allData.value = [
      { id:1, sourceType:'PERSON', certType:'危险品运输从业资格证', certNo:'HYD-2024-0001', subjectName:'赵师傅', expireDate:'2027-01-15', status:1, daysLeft:200, expired:false, expiring:false },
      { id:2, sourceType:'PERSON', certType:'危险品运输从业资格证', certNo:'HYD-2024-0002', subjectName:'刘师傅', expireDate:'2026-06-01', status:2, daysLeft:25, expired:false, expiring:true },
      { id:3, sourceType:'QUALIFICATION', certType:'危险品道路运输许可证', certNo:'YSZ-2024-0001', subjectName:'华能氢源科技', expireDate:'2025-01-10', status:0, daysLeft:-480, expired:true, expiring:false },
      { id:4, sourceType:'VEHICLE', certType:'道路运输证', certNo:'YSZ-2024-0002', subjectName:'沪A·H2001', expireDate:'2025-12-31', status:0, daysLeft:-125, expired:true, expiring:false },
      { id:5, sourceType:'VEHICLE', certType:'行驶证', certNo:'XSZ-2024-0001', subjectName:'沪A·H2002', expireDate:'2027-03-20', status:1, daysLeft:300, expired:false, expiring:false },
    ]
    stats.value = { expired: 2, expiring: 1, warning: 5, total: 5 }
    updateChart()
  } finally { loading.value = false }
}

async function handleRefresh() {
  refreshing.value = true
  try {
    await request.post('/warning/certificate/refresh')
    ElMessage.success('已刷新所有证书状态')
    fetchAll()
  } catch {
    ElMessage.error('刷新失败')
  } finally { refreshing.value = false }
}

function onTabChange() { updateChart() }

function viewCertUrl(row) {
  if (row.certUrl) {
    window.open(row.certUrl, '_blank')
  } else {
    ElMessage.info('暂无证书文件')
  }
}

function updateChart() {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)

  const data = activeTab.value === 'all' ? allData.value : filteredData.value
  const ranges = [
    { label: '已过期', min: -Infinity, max: 0 },
    { label: '≤7天', min: 1, max: 7 },
    { label: '8-30天', min: 8, max: 30 },
    { label: '31-90天', min: 31, max: 90 },
    { label: '91-180天', min: 91, max: 180 },
    { label: '181-360天', min: 181, max: 360 }
  ]
  const counts = ranges.map(r => data.filter(d => d.daysLeft >= r.min && d.daysLeft <= r.max).length)
  const colors = ['#ef4444', '#f87171', '#fbbf24', '#fb923c', '#a78bfa', '#94a3b8']

  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { top: 20, right: 20, bottom: 30, left: 80 },
    xAxis: { type: 'category', data: ranges.map(r => r.label), axisLine: { lineStyle: { color: '#334155' } }, axisLabel: { color: '#94a3b8', interval: 0, rotate: 0 } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#1e293b' } }, axisLabel: { color: '#94a3b8' } },
    series: [{ type: 'bar', data: counts.map((v, i) => ({ value: v, itemStyle: { color: colors[i] } })), barWidth: '40%' }]
  })
}

function handleResize() { chart?.resize() }

onMounted(async () => {
  await nextTick()
  if (chartRef.value) chart = echarts.init(chartRef.value)
  await fetchAll()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  chart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #f59e0b; }
.stat-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; padding: 20px; text-align: center; transition: all 0.2s; }
.stat-card:hover { transform: translateY(-2px); }
.stat-value { font-size: 28px; font-weight: 700; }
.stat-label { color: #94a3b8; font-size: 13px; margin-top: 4px; }
.stat-expired { border-color: rgba(239,68,68,0.3); } .stat-expired .stat-value { color: #f87171; }
.stat-urgent { border-color: rgba(245,158,11,0.3); } .stat-urgent .stat-value { color: #fbbf24; }
.stat-warning { border-color: rgba(167,139,250,0.3); } .stat-warning .stat-value { color: #a78bfa; }
.stat-normal { border-color: rgba(100,116,139,0.3); } .stat-normal .stat-value { color: #94a3b8; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 12px; }
.chart { width: 100%; height: 280px; }
.mb-16 { margin-bottom: 16px; }
.dark-table { --el-table-border-color: rgba(51,65,85,0.5); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.08); }
</style>
