<template>
  <div class="alarm-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Bell /></el-icon>
        告警管理
      </h2>
    </div>

    <!-- Severity summary -->
    <div class="severity-strip glass-card mb-16">
      <div class="sev-item" v-for="s in sevStats" :key="s.key">
        <div class="sev-icon" :style="{ background: s.bg }">
          <el-icon :size="18" :color="s.color"><component :is="s.icon" /></el-icon>
        </div>
        <div class="sev-info">
          <span class="sev-num" :style="{ color: s.color }">{{ s.count }}</span>
          <span class="sev-label">{{ s.label }}</span>
        </div>
      </div>
    </div>

    <!-- Filter bar -->
    <div class="filter-bar glass-card mb-16">
      <div class="filter-left">
        <span class="filter-label">状态：</span>
        <div class="tab-chips">
          <span class="tab-chip" :class="{ active: activeTab === 'all' }" @click="activeTab = 'all'; loadData()">全部</span>
          <span class="tab-chip" :class="{ active: activeTab === 'pending' }" @click="activeTab = 'pending'; loadData()">
            <span class="chip-dot warning"></span>待处理
          </span>
          <span class="tab-chip" :class="{ active: activeTab === 'handled' }" @click="activeTab = 'handled'; loadData()">
            <span class="chip-dot success"></span>已处理
          </span>
          <span class="tab-chip" :class="{ active: activeTab === 'ignored' }" @click="activeTab = 'ignored'; loadData()">
            <span class="chip-dot gray"></span>已忽略
          </span>
        </div>
      </div>
      <div class="filter-right">
        <span class="filter-label">类型：</span>
        <div class="type-chips">
          <span class="type-chip" :class="{ active: filterType === '' }" @click="filterType = ''; loadData()">全部</span>
          <span class="type-chip" v-for="t in alarmTypes" :key="t.key" :class="{ active: filterType === t.key }" @click="filterType = t.key; loadData()" :style="filterType === t.key ? { borderColor: t.color, color: t.color } : {}">
            {{ t.label }}
          </span>
        </div>
      </div>
    </div>

    <!-- Timeline view -->
    <div class="timeline-container glass-card" v-loading="loading">
      <div class="timeline-header">
        <span>告警时间线</span>
        <el-tag size="small" effect="plain">{{ filteredData.length }} 条</el-tag>
      </div>
      <div class="timeline-body">
        <div v-if="filteredData.length" class="timeline-list">
          <div class="timeline-item" v-for="(alarm, idx) in filteredData" :key="alarm.id">
            <div class="tl-line" v-if="idx < filteredData.length - 1"></div>
            <div class="tl-dot" :style="{ background: alarmColor(alarm), boxShadow: alarmGlow(alarm) }"></div>
            <div class="tl-card">
              <div class="tl-header">
                <div class="tl-title">
                  <el-tag :type="alarmLevelType(alarm.alarmLevel)" size="small" effect="plain" class="level-tag">
                    {{ alarmLevelLabel(alarm.alarmLevel) }}
                  </el-tag>
                  <span class="tl-type">{{ alarmTypeLabel(alarm.alarmType) }}</span>
                </div>
                <div class="tl-time">
                  <el-icon :size="12" color="#64748b"><Clock /></el-icon>
                  {{ alarm.createTime }}
                </div>
              </div>
              <div class="tl-content">{{ alarm.alarmContent }}</div>
              <div class="tl-footer">
                <span class="tl-location" v-if="alarm.location">
                  <el-icon :size="12" color="#475569"><Location /></el-icon>
                  {{ alarm.location }}
                </span>
                <span class="tl-status">
                  <span class="tl-status-dot" :class="alarm.status === 0 ? 'pending' : alarm.status === 1 ? 'handled' : 'ignored'"></span>
                  {{ statusLabel(alarm.status) }}
                </span>
                <el-button v-if="alarm.status === 0" link size="small" class="handle-btn" @click="handleAlarm(alarm)">处理</el-button>
                <el-button v-else link size="small" class="handle-btn" @click="viewDetail(alarm)">详情</el-button>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="empty-state">
          <el-icon :size="48" color="#334155"><Bell /></el-icon>
          <p>暂无告警记录</p>
        </div>
      </div>
    </div>

    <!-- Handle dialog -->
    <el-dialog v-model="showHandleDialog" title="处理告警" width="450px">
      <div v-if="currentAlarm" class="alarm-detail-dialog">
        <div class="alarm-brief">
          <el-tag :type="alarmLevelType(currentAlarm.alarmLevel)" size="small">{{ alarmLevelLabel(currentAlarm.alarmLevel) }}</el-tag>
          <span class="brief-type">{{ alarmTypeLabel(currentAlarm.alarmType) }}</span>
        </div>
        <p class="brief-content">{{ currentAlarm.alarmContent }}</p>
        <el-divider />
        <el-form label-width="80px">
          <el-form-item label="处理备注"><el-input v-model="handleRemark" type="textarea" :rows="3" /></el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="showHandleDialog = false">取消</el-button>
        <el-button type="primary" @click="submitHandle">确认处理</el-button>
      </template>
    </el-dialog>

    <!-- View dialog -->
    <el-dialog v-model="showViewDialog" title="告警详情" width="450px">
      <div v-if="currentAlarm" class="alarm-detail-dialog">
        <div class="detail-grid">
          <div class="detail-item"><span class="detail-label">类型</span><span class="detail-value">{{ alarmTypeLabel(currentAlarm.alarmType) }}</span></div>
          <div class="detail-item"><span class="detail-label">级别</span><span class="detail-value">{{ alarmLevelLabel(currentAlarm.alarmLevel) }}</span></div>
          <div class="detail-item"><span class="detail-label">状态</span><span class="detail-value">{{ statusLabel(currentAlarm.status) }}</span></div>
          <div class="detail-item"><span class="detail-label">位置</span><span class="detail-value">{{ currentAlarm.location || '-' }}</span></div>
          <div class="detail-item"><span class="detail-label">处理人</span><span class="detail-value">{{ currentAlarm.handlerUser || currentAlarm.handlerUserId || '-' }}</span></div>
          <div class="detail-item"><span class="detail-label">处理备注</span><span class="detail-value">{{ currentAlarm.handlerRemark || '-' }}</span></div>
          <div class="detail-item full"><span class="detail-label">告警内容</span><span class="detail-value">{{ currentAlarm.alarmContent }}</span></div>
          <div class="detail-item full"><span class="detail-label">时间</span><span class="detail-value">{{ currentAlarm.createTime }}</span></div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Bell, Clock, Location, WarningFilled, CircleCheck, CircleClose, Warning } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const alarmTypes = [
  { key: 'PRESSURE', label: '压力', color: '#ef4444' },
  { key: 'TEMP', label: '温度', color: '#f59e0b' },
  { key: 'SPEED', label: '超速', color: '#f97316' },
  { key: 'GPS_DEVIATION', label: '偏航', color: '#8b5cf6' },
  { key: 'BOG', label: 'BOG', color: '#06b6d4' },
  { key: 'OTHER', label: '其他', color: '#94a3b8' },
]

const activeTab = ref('all')
const filterType = ref('')
const loading = ref(false)
const allData = ref([])
const filteredData = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const showHandleDialog = ref(false)
const showViewDialog = ref(false)
const currentAlarm = ref(null)
const handleRemark = ref('')

const alarmTypeMap = { PRESSURE:'压力', TEMP:'温度', SPEED:'超速', GPS_DEVIATION:'偏航', BOG:'BOG', OTHER:'其他' }
function alarmTypeLabel(t) { return alarmTypeMap[t] || t || '未知' }

const statusMap = { 0: ['待处理', 'warning'], 1: ['已处理', 'success'], 2: ['已忽略', 'info'] }
function statusType(s) { return statusMap[s]?.[1] || 'info' }
function statusLabel(s) { return statusMap[s]?.[0] || '未知' }

function alarmLevelLabel(l) { return l >= 2 ? '高' : '中' }
function alarmLevelType(l) { return l >= 2 ? 'danger' : 'warning' }

function alarmColor(alarm) {
  if (alarm.status === 0) return alarm.alarmLevel >= 2 ? '#ef4444' : '#f59e0b'
  if (alarm.status === 1) return '#22c55e'
  return '#64748b'
}
function alarmGlow(alarm) {
  if (alarm.status === 0 && alarm.alarmLevel >= 2) return '0 0 8px rgba(239,68,68,0.6)'
  if (alarm.status === 0) return '0 0 8px rgba(245,158,11,0.5)'
  return 'none'
}

const sevStats = computed(() => [
  { key: 'pending', label: '待处理', count: allData.value.filter(d => d.status === 0).length, color: '#f59e0b', bg: 'rgba(245,158,11,0.15)', icon: Warning },
  { key: 'handled', label: '已处理', count: allData.value.filter(d => d.status === 1).length, color: '#22c55e', bg: 'rgba(34,197,94,0.12)', icon: CircleCheck },
  { key: 'high', label: '高级别', count: allData.value.filter(d => d.alarmLevel >= 2 && d.status === 0).length, color: '#ef4444', bg: 'rgba(239,68,68,0.12)', icon: WarningFilled },
  { key: 'ignored', label: '已忽略', count: allData.value.filter(d => d.status === 2).length, color: '#64748b', bg: 'rgba(100,116,139,0.12)', icon: CircleClose },
])

function filterAlarms() {
  let data = [...allData.value]
  if (activeTab.value === 'pending') data = data.filter(d => d.status === 0)
  else if (activeTab.value === 'handled') data = data.filter(d => d.status === 1)
  else if (activeTab.value === 'ignored') data = data.filter(d => d.status === 2)
  if (filterType.value) data = data.filter(d => d.alarmType === filterType.value)
  filteredData.value = data
}

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (activeTab.value === 'pending') params.status = 0
    else if (activeTab.value === 'handled') params.status = 1
    else if (activeTab.value === 'ignored') params.status = 2
    if (filterType.value) params.alarmType = filterType.value
    const res = await request.get('/alarm/list', { params })
    const data = res.data?.records || res.data || []
    if (data.length) {
      allData.value = data
      total.value = res.data?.total || data.length
    } else {
      allData.value = [
        { id:1, alarmType:'PRESSURE', alarmContent:'储罐压力超过安全阈值，当前压力1.35MPa', alarmLevel:2, location:'京港澳高速 K125+300', status:0, handlerUser:null, handlerRemark:null, createTime:'2026-04-24 11:20' },
        { id:2, alarmType:'TEMP', alarmContent:'储罐温度偏高，当前温度-148℃', alarmLevel:1, location:'京港澳高速 K125+300', status:0, handlerUser:null, handlerRemark:null, createTime:'2026-04-24 11:15' },
        { id:3, alarmType:'GPS_DEVIATION', alarmContent:'车辆偏离规划路线超过600米', alarmLevel:1, location:'广东省广州市白云区', status:0, handlerUser:null, handlerRemark:null, createTime:'2026-04-24 10:30' },
        { id:4, alarmType:'SPEED', alarmContent:'车辆超速行驶，当前速度85km/h，限速80km/h', alarmLevel:1, location:'G4京港澳高速 湖南段', status:1, handlerUser:'王调度', handlerRemark:'已电话提醒司机减速', createTime:'2026-04-24 10:45' },
        { id:5, alarmType:'BOG', alarmContent:'BOG蒸发率超标，当前0.62%/h', alarmLevel:2, location:'京沪高速 山东段', status:1, handlerUser:'系统管理员', handlerRemark:'设备校准后恢复正常', createTime:'2026-04-23 16:00' },
        { id:6, alarmType:'TEMP', alarmContent:'2号储罐温度异常升高至-155℃', alarmLevel:2, location:'北京市朝阳区化工园区', status:1, handlerUser:'系统管理员', handlerRemark:'已检查，传感器正常', createTime:'2026-04-24 09:00' },
        { id:7, alarmType:'OTHER', alarmContent:'储罐区门禁异常开启', alarmLevel:1, location:'上海市浦东新区厂区', status:2, handlerUser:'系统管理员', handlerRemark:'误报，已确认', createTime:'2026-04-23 08:30' },
      ]
      total.value = 7
    }
    filterAlarms()
  } catch { ElMessage.error('获取告警列表失败') }
  finally { loading.value = false }
}

function handleAlarm(row) {
  currentAlarm.value = row
  handleRemark.value = ''
  showHandleDialog.value = true
}

async function submitHandle() {
  try {
    await request.post(`/alarm/handle/${currentAlarm.value.id}?remark=${encodeURIComponent(handleRemark.value)}`)
    ElMessage.success('处理成功')
    showHandleDialog.value = false
    loadData()
  } catch { ElMessage.error('处理失败') }
}

function viewDetail(row) {
  currentAlarm.value = row
  showViewDialog.value = true
}

onMounted(loadData)
</script>

<style scoped>
.alarm-page { padding: 0; }

.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #ef4444; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.mb-16 { margin-bottom: 16px; }

/* Severity strip */
.severity-strip { padding: 16px 20px; display: flex; align-items: center; gap: 24px; }
.sev-item { display: flex; align-items: center; gap: 12px; flex: 1; }
.sev-icon { width: 40px; height: 40px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
.sev-info { display: flex; flex-direction: column; }
.sev-num { font-size: 20px; font-weight: 700; }
.sev-label { font-size: 11px; color: #64748b; }

/* Filter bar */
.filter-bar { padding: 14px 20px; display: flex; flex-direction: column; gap: 10px; }
.filter-left, .filter-right { display: flex; align-items: center; gap: 8px; }
.filter-label { font-size: 12px; color: #64748b; white-space: nowrap; }
.tab-chips { display: flex; align-items: center; gap: 6px; }
.tab-chip { padding: 4px 14px; border-radius: 16px; font-size: 12px; color: #94a3b8; background: rgba(30,41,59,0.6); cursor: pointer; transition: all 0.2s; display: flex; align-items: center; gap: 5px; }
.tab-chip:hover { background: rgba(59,130,246,0.1); }
.tab-chip.active { background: rgba(59,130,246,0.15); color: #60a5fa; }
.chip-dot { width: 6px; height: 6px; border-radius: 50%; }
.chip-dot.warning { background: #f59e0b; }
.chip-dot.success { background: #22c55e; }
.chip-dot.gray { background: #64748b; }

.type-chips { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.type-chip { padding: 3px 12px; border-radius: 14px; font-size: 11px; color: #94a3b8; border: 1px solid rgba(51,65,85,0.5); cursor: pointer; transition: all 0.2s; }
.type-chip:hover { border-color: rgba(96,165,250,0.4); }
.type-chip.active { font-weight: 600; }

/* Timeline container */
.timeline-container { display: flex; flex-direction: column; }
.timeline-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); font-weight: 600; font-size: 14px; color: #fff; }
.timeline-body { overflow-y: auto; padding: 24px 20px; }

/* Timeline items */
.timeline-list { display: flex; flex-direction: column; gap: 0; }
.timeline-item { display: flex; position: relative; padding-left: 28px; padding-bottom: 20px; }
.timeline-item:last-child { padding-bottom: 0; }
.tl-line { position: absolute; left: 7px; top: 20px; bottom: 0; width: 2px; background: rgba(51,65,85,0.4); }
.tl-dot { position: absolute; left: 0; top: 6px; width: 16px; height: 16px; border-radius: 50%; border: 2px solid rgba(15,23,42,0.8); z-index: 1; }

/* Timeline card */
.tl-card { flex: 1; background: rgba(30,41,59,0.5); border: 1px solid rgba(51,65,85,0.4); border-radius: 10px; padding: 14px 16px; transition: border-color 0.2s; }
.tl-card:hover { border-color: rgba(96,165,250,0.3); }

.tl-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.tl-title { display: flex; align-items: center; gap: 8px; }
.level-tag { font-size: 11px; }
.tl-type { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.tl-time { display: flex; align-items: center; gap: 4px; font-size: 11px; color: #64748b; }

.tl-content { font-size: 13px; color: #94a3b8; line-height: 1.6; margin-bottom: 10px; }

.tl-footer { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.tl-location { display: flex; align-items: center; gap: 4px; font-size: 11px; color: #475569; }
.tl-status { display: flex; align-items: center; gap: 5px; font-size: 11px; color: #64748b; }
.tl-status-dot { width: 6px; height: 6px; border-radius: 50%; }
.tl-status-dot.pending { background: #f59e0b; box-shadow: 0 0 4px rgba(245,158,11,0.4); }
.tl-status-dot.handled { background: #22c55e; }
.tl-status-dot.ignored { background: #64748b; }
.handle-btn { margin-left: auto; font-size: 12px; color: #60a5fa; }

/* Empty state */
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 80px 0; color: #475569; }
.empty-state p { margin-top: 12px; font-size: 14px; }

/* Dialog */
.alarm-detail-dialog p { color: #cbd5e1; margin: 6px 0; font-size: 14px; }
.alarm-brief { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.brief-type { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.brief-content { color: #94a3b8; font-size: 13px; line-height: 1.6; margin: 0; }

.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.detail-item { display: flex; flex-direction: column; gap: 4px; }
.detail-item.full { grid-column: 1 / -1; }
.detail-label { font-size: 11px; color: #64748b; text-transform: uppercase; letter-spacing: 0.5px; }
.detail-value { font-size: 13px; color: #cbd5e1; }

:deep(.el-input__wrapper) { background: rgba(30,41,59,0.6) !important; }
:deep(.el-select .el-input__wrapper) { background: rgba(30,41,59,0.6) !important; }
</style>
