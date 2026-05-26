<template>
  <div class="audit-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Document /></el-icon>
        操作日志
      </h2>
      <div class="header-actions">
        <el-button type="primary" size="small" @click="handleExport">导出</el-button>
      </div>
    </div>

    <!-- Module stats strip -->
    <div class="status-strip glass-card mb-16">
      <div class="strip-item" v-for="s in stripStats" :key="s.key">
        <div class="strip-bar">
          <div class="strip-fill" :style="{ width: s.pct + '%', background: s.color }"></div>
        </div>
        <div class="strip-info">
          <span class="strip-label">{{ s.label }}</span>
          <span class="strip-count" :style="{ color: s.color }">{{ s.count }}</span>
        </div>
      </div>
    </div>

    <!-- Search -->
    <el-form :inline="true" :model="query" class="glass-card search-card mb-16">
      <el-form-item label="模块">
        <el-select v-model="query.module" placeholder="全部" clearable :teleported="true" style="width:150px">
          <el-option v-for="m in moduleOptions" :key="m" :label="m" :value="m" />
        </el-select>
      </el-form-item>
      <el-form-item label="操作人"><el-input v-model="query.username" placeholder="请输入" clearable /></el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker v-model="query.dateRange" type="daterange" range-separator="至"
          start-placeholder="开始" end-placeholder="结束" style="width:240px" />
      </el-form-item>
      <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
    </el-form>

    <!-- Table -->
    <div class="glass-card table-card">
      <div class="card-header">
        <span>操作记录</span>
        <el-tag size="small" effect="plain">共 {{ total }} 条</el-tag>
      </div>
      <div class="card-body no-padding">
        <el-table :data="tableData" v-loading="loading" class="audit-table" :row-class-name="rowClass">
          <el-table-column label="模块" width="130">
            <template #default="{ row }">
              <el-tag size="small" effect="plain" :style="{ borderColor: modColor(row.module), color: modColor(row.module) }">{{ row.module }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作类型" width="100">
            <template #default="{ row }">
              <span class="op-type">{{ row.operType }}</span>
            </template>
          </el-table-column>
          <el-table-column label="描述" min-width="240" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="desc-text">{{ row.operDesc }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作人" width="110">
            <template #default="{ row }">
              <span class="user-text">{{ row.username }}</span>
            </template>
          </el-table-column>
          <el-table-column label="IP" width="140">
            <template #default="{ row }">
              <span class="mono-text">{{ row.ipAddr }}</span>
            </template>
          </el-table-column>
          <el-table-column label="耗时" width="90">
            <template #default="{ row }">
              <span class="cost" :class="row.costMs > 200 ? 'slow' : ''">{{ row.costMs }}ms</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="70">
            <template #default="{ row }">
              <div class="status-cell">
                <span class="status-dot" :class="row.status === 0 ? 'green' : 'red'"></span>
                <el-tag :type="row.status === 0 ? 'success' : 'danger'" size="small" effect="light">{{ row.status === 0 ? '成功' : '失败' }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="180">
            <template #default="{ row }">
              <span class="time-text">{{ fmtTime(row.createTime) }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card-footer">
        <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
          :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @current-change="loadData" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Document } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const query = ref({ module: '', username: '', dateRange: null })
const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

function modColor(m) { return colorFor(m) }
const moduleOptions = computed(() => [...new Set(tableData.value.map(d => d.module))].sort())
function rowClass({ row }) { return row.status !== 0 ? 'row-fail' : row.costMs > 200 ? 'row-slow' : '' }

const palette = ['#3b82f6','#f59e0b','#22c55e','#ef4444','#a855f7','#06b6d4','#ec4899','#14b8a6','#f97316','#8b5cf6']
let modColorIdx = {}
function fmtTime(t) { if (!t) return '-'; return t.replace('T', ' ').substring(0, 19) }
function colorFor(mod) {
  if (!modColorIdx[mod]) modColorIdx[mod] = palette[Object.keys(modColorIdx).length % palette.length]
  return modColorIdx[mod]
}

const stripStats = computed(() => {
  const counts = {}
  tableData.value.forEach(d => { counts[d.module] = (counts[d.module] || 0) + 1 })
  const total = tableData.value.length || 1
  return Object.entries(counts).map(([mod, count]) => ({ key: mod, label: mod, count, color: colorFor(mod), pct: Math.round(count / total * 100) }))
})

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (query.value.module) params.module = query.value.module
    if (query.value.username) params.username = query.value.username
    if (query.value.dateRange?.length === 2) {
      params.startTime = query.value.dateRange[0].toISOString().slice(0, 10)
      params.endTime = query.value.dateRange[1].toISOString().slice(0, 10)
    }
    const res = await request.get('/audit/log/list', { params })
    const data = res.data?.records || res.data || []
    if (data.length) { tableData.value = data; total.value = res.data?.total || data.length; modColorIdx = {} }
    else {
      tableData.value = [
        { id:1, module:'ORDER', operType:'CREATE', operDesc:'创建运输订单 ORD-20260418-001', username:'admin', ipAddr:'192.168.1.100', costMs:156, status:0, createTime:'2026-04-18 09:00' },
        { id:2, module:'MARKET', operType:'HANDLE', operDesc:'确认需求单 DM-20260420-001 的承运方', username:'dispatcher01', ipAddr:'192.168.1.101', costMs:89, status:0, createTime:'2026-04-20 10:30' },
        { id:3, module:'RESOURCE', operType:'CREATE', operDesc:'新增液氢运输车 京A00001', username:'admin', ipAddr:'192.168.1.100', costMs:203, status:0, createTime:'2026-04-15 14:20' },
        { id:4, module:'ALARM', operType:'HANDLE', operDesc:'处理告警：车辆超速', username:'dispatcher01', ipAddr:'192.168.1.101', costMs:45, status:0, createTime:'2026-04-24 10:45' },
        { id:5, module:'USER', operType:'LOGIN', operDesc:'用户登录成功', username:'admin', ipAddr:'192.168.1.100', costMs:234, status:0, createTime:'2026-04-24 08:00' },
      ]
      total.value = 5
    }
  } catch { ElMessage.error('获取日志列表失败') }
  finally { loading.value = false }
}

async function handleExport() {
  try {
    const params = {}
    if (query.value.module) params.module = query.value.module
    if (query.value.username) params.username = query.value.username
    if (query.value.dateRange?.length === 2) {
      params.startTime = query.value.dateRange[0].toISOString().slice(0, 10)
      params.endTime = query.value.dateRange[1].toISOString().slice(0, 10)
    }
    // Backend returns JSON: { code:200, data:[{...},...] }
    // Convert to CSV client-side, then download
    const res = await request.get('/audit/log/export', { params })
    const rows = res.data || []
    if (rows.length === 0) { ElMessage.warning('无数据可导出'); return }
    const headers = Object.keys(rows[0])
    const csvContent = '﻿' + headers.join(',') + '\n'
      + rows.map(row => headers.map(k => {
        const v = row[k] != null ? String(row[k]).replace(/"/g, '""') : ''
        return v.includes(',') || v.includes('\n') ? `"${v}"` : v
      }).join(',')).join('\n')
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a'); link.href = url; link.download = `操作日志_${new Date().toISOString().slice(0, 10)}.csv`
    document.body.appendChild(link); link.click(); document.body.removeChild(link); window.URL.revokeObjectURL(url)
    ElMessage.success(`导出成功，共 ${rows.length} 条`)
  } catch { ElMessage.error('导出失败，请检查后端服务是否启动') }
}

onMounted(loadData)
</script>

<style scoped>
.audit-page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #64748b; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.mb-16 { margin-bottom: 16px; }

/* Status strip */
.status-strip { padding: 16px 20px; display: flex; align-items: center; gap: 20px; }
.strip-item { display: flex; align-items: center; gap: 10px; flex: 1; }
.strip-bar { flex: 1; height: 8px; background: rgba(30,41,59,0.8); border-radius: 4px; overflow: hidden; min-width: 60px; }
.strip-fill { height: 100%; border-radius: 4px; transition: width 0.6s ease; }
.strip-info { display: flex; flex-direction: column; align-items: flex-start; min-width: 40px; }
.strip-label { font-size: 11px; color: #64748b; }
.strip-count { font-size: 16px; font-weight: 700; }

/* Search */
.search-card { padding: 16px 20px; display: flex; flex-wrap: wrap; gap: 8px 16px; align-items: flex-end; }
.search-card :deep(.el-form-item) { margin-bottom: 0; margin-right: 0; }
.search-card :deep(.el-form-item__label) { color: #94a3b8; font-size: 13px; }

/* Table */
.table-card { display: flex; flex-direction: column; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51,65,85,0.5); }
.no-padding :deep(.el-table) { --el-table-border-color: rgba(51,65,85,0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.06); }
.audit-table { width: 100%; }
.audit-table :deep(.el-table__body-wrapper) { overflow-y: auto; }
.audit-table :deep(.el-table__row.row-fail) { background: rgba(239,68,68,0.04); }
.audit-table :deep(.el-table__row.row-slow) { background: rgba(251,191,36,0.03); }

.op-type { font-size: 12px; color: #cbd5e1; font-family: 'JetBrains Mono', monospace; }
.desc-text { color: #94a3b8; font-size: 13px; }
.user-text { color: #cbd5e1; font-size: 13px; }
.mono-text { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #94a3b8; }
.cost { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #cbd5e1; }
.cost.slow { color: #fbbf24; }
.time-text { color: #64748b; font-size: 12px; }
.status-cell { display: flex; align-items: center; gap: 6px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; }
.status-dot.green { background: #4ade80; }
.status-dot.red { background: #ef4444; }

.search-card :deep(.el-input__wrapper) { background: rgba(30,41,59,0.6); }
.search-card :deep(.el-select .el-input__wrapper) { background: rgba(30,41,59,0.6); }
</style>
