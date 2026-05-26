<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Cpu /></el-icon> 系统健康检查</h2>
      <div class="header-actions">
        <span class="last-updated" v-if="lastUpdated">更新于 {{ lastUpdated }}</span>
        <el-switch v-model="autoRefresh" active-text="自动刷新" size="small" />
        <el-button :icon="Refresh" @click="refreshHealth" :loading="loading" size="small">刷新</el-button>
      </div>
    </div>

    <!-- Service status -->
    <div class="glass-card mb-16">
      <div class="card-header">
        <span>服务状态</span>
        <el-tag size="small" :type="allUp ? 'success' : 'danger'">
          {{ allUp ? '全部正常' : '部分异常' }}
        </el-tag>
      </div>
      <div class="card-body">
        <div class="service-grid">
          <div class="service-row" v-for="svc in serviceList" :key="svc.key">
            <span class="service-dot" :class="svc.up ? 'up' : 'down'"></span>
            <span class="service-name">{{ svc.label }}</span>
            <el-tag :type="svc.up ? 'success' : 'danger'" size="small" effect="dark">
              {{ svc.up ? '运行中' : svc.text }}
            </el-tag>
          </div>
          <div class="service-row">
            <span class="service-dot up" v-if="uptime"></span>
            <span class="service-name">运行时长</span>
            <span class="detail-val">{{ uptime }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- System metrics -->
    <el-row :gutter="16">
      <el-col :span="8">
        <div class="glass-card metric-card">
          <div class="card-header"><span>CPU</span></div>
          <div class="card-body">
            <div class="metric-wrap">
              <div class="metric-value cpu-color">{{ cpuCores }}</div>
              <div class="metric-sub">核心</div>
            </div>
            <div class="metric-detail">
              <span class="detail-item"><span class="detail-label">系统负载</span><span class="detail-val">{{ loadAverage }}</span></span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="glass-card metric-card">
          <div class="card-header"><span>内存使用</span></div>
          <div class="card-body">
            <div class="metric-wrap">
              <div class="metric-value" :style="{ color: memoryColor }">{{ memoryUsage }}%</div>
              <el-progress
                :percentage="memoryUsage"
                :color="memoryColor"
                :stroke-width="16"
                :show-text="false"
                class="metric-bar"
              />
            </div>
            <div class="metric-detail">
              <span class="detail-item"><span class="detail-label">已用</span><span class="detail-val">{{ memoryUsed }}</span></span>
              <span class="detail-item"><span class="detail-label">总计</span><span class="detail-val">{{ memoryTotal }}</span></span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="glass-card metric-card">
          <div class="card-header"><span>磁盘使用</span></div>
          <div class="card-body">
            <div class="metric-wrap">
              <div class="metric-value" :style="{ color: diskColor }">{{ diskUsage }}%</div>
              <el-progress
                :percentage="diskUsage"
                :color="diskColor"
                :stroke-width="16"
                :show-text="false"
                class="metric-bar"
              />
            </div>
            <div class="metric-detail">
              <span class="detail-item"><span class="detail-label">已用</span><span class="detail-val">{{ diskUsed }}</span></span>
              <span class="detail-item"><span class="detail-label">总计</span><span class="detail-val">{{ diskTotal }}</span></span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Refresh, Cpu } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const autoRefresh = ref(false)
const lastUpdated = ref('')
let refreshTimer = null

// Service status
const appStatus = ref('UP')
const dbStatus = ref('UP')
const mqttStatus = ref('UNKNOWN')
const tsdbStatus = ref('UNKNOWN')

// System metrics
const cpuCores = ref('-')
const loadAverage = ref('-')
const memoryUsage = ref(0)
const memoryUsed = ref('-')
const memoryTotal = ref('-')
const diskUsage = ref(0)
const diskUsed = ref('-')
const diskTotal = ref('-')
const uptime = ref('-')

const serviceList = computed(() => [
  { key: 'app', label: '核心服务', up: appStatus.value === 'UP', text: appStatus.value === 'UP' ? '运行中' : '异常' },
  { key: 'db', label: '数据库', up: dbStatus.value === 'UP', text: dbStatus.value },
  { key: 'mqtt', label: 'MQTT', up: mqttStatus.value === 'UP', text: mqttStatus.value === 'UP' ? '运行中' : '未连接' },
  { key: 'tsdb', label: '时序库', up: tsdbStatus.value === 'UP', text: tsdbStatus.value === 'UP' ? '运行中' : '不可用' },
])
const allUp = computed(() => serviceList.value.every(s => s.up))

const memoryColor = computed(() => memoryUsage.value > 90 ? '#ef4444' : memoryUsage.value > 70 ? '#fbbf24' : '#3b82f6')
const diskColor = computed(() => diskUsage.value > 90 ? '#ef4444' : diskUsage.value > 70 ? '#fbbf24' : '#3b82f6')

function formatTime() {
  const d = new Date()
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
}

async function refreshHealth() {
  loading.value = true
  try {
    const res = await request.get('/system/health')
    const data = res.data || {}
    appStatus.value = data.status || 'UP'

    // Database
    const db = data.database || {}
    dbStatus.value = db.status || 'UP'

    // CPU
    const cpu = data.cpu || {}
    cpuCores.value = cpu.availableProcessors || '-'
    loadAverage.value = cpu.systemLoad || '-'

    // Memory
    const mem = data.memory || {}
    memoryUsed.value = (mem.usedMB || 0) + 'MB'
    memoryTotal.value = (mem.maxMB || 0) + 'MB'
    const memPct = mem.usagePercent || ''
    memoryUsage.value = parseInt(String(memPct).replace('%', '')) || 0

    // Disk
    const disk = data.disk || {}
    const totalGB = disk.totalGB || 0
    const freeGB = disk.freeGB || 0
    diskTotal.value = totalGB + 'GB'
    diskUsed.value = (totalGB - freeGB) + 'GB'
    diskUsage.value = totalGB > 0 ? Math.round((totalGB - freeGB) / totalGB * 100) : 0

    uptime.value = data.uptime || '-'

    // IoT infrastructure status
    try { const r = await request.get('/iot/mqtt/status'); mqttStatus.value = (r.data?.enabled || r.data?.brokerPort) ? 'UP' : 'DOWN' } catch { mqttStatus.value = 'DOWN' }
    try { const r = await request.get('/iot/tsdb/status'); const s = r.data || ''; tsdbStatus.value = s.includes('usingMemoryFallback=true') ? 'DOWN' : 'UP' } catch { tsdbStatus.value = 'DOWN' }

    lastUpdated.value = formatTime()
  } catch {
    ElMessage.error('获取系统健康信息失败')
  } finally {
    loading.value = false
  }
}

// Watch auto-refresh toggle
import { watch } from 'vue'
watch(autoRefresh, (val) => {
  if (val) {
    refreshTimer = setInterval(refreshHealth, 10000)
  } else {
    if (refreshTimer) { clearInterval(refreshTimer); refreshTimer = null }
  }
})

onMounted(() => refreshHealth())
onUnmounted(() => { if (refreshTimer) clearInterval(refreshTimer) })
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.header-actions { display: flex; align-items: center; gap: 16px; }
.last-updated { font-size: 12px; color: #64748b; font-family: 'JetBrains Mono', monospace; }
.mb-16 { margin-bottom: 16px; }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px; gap: 8px;
}
.card-body { padding: 20px; }

/* Service grid */
.service-grid { display: flex; flex-wrap: wrap; gap: 0; }
.service-row {
  display: flex; align-items: center; gap: 10px;
  padding: 12px 16px; border-radius: 8px; transition: background 0.2s;
}
.service-row:hover { background: rgba(59, 130, 246, 0.06); }
.service-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.service-dot.up { background: #34d399; box-shadow: 0 0 8px rgba(52, 211, 153, 0.5); }
.service-dot.down { background: #ef4444; box-shadow: 0 0 8px rgba(239, 68, 68, 0.5); }
.service-name { font-size: 13px; color: #cbd5e1; flex: 1; }

/* Metric cards */
.metric-card .card-body { padding: 20px; }
.metric-wrap { text-align: center; margin-bottom: 16px; }
.metric-value { font-size: 40px; font-weight: 700; margin-bottom: 12px; line-height: 1; }
.metric-value.cpu-color { color: #60a5fa; }
.metric-sub { color: #64748b; font-size: 13px; }
.metric-bar { margin: 0 auto; max-width: 240px; }
.metric-bar :deep(.el-progress-bar__outer) { background: rgba(30, 41, 59, 0.8); }
.metric-detail { display: flex; justify-content: space-around; }
.detail-item { display: flex; flex-direction: column; align-items: center; gap: 4px; }
.detail-label { font-size: 11px; color: #64748b; }
.detail-val { font-size: 14px; font-weight: 600; color: #94a3b8; font-family: 'JetBrains Mono', monospace; }
</style>
