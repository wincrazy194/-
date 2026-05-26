<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Bell /></el-icon>
        检验提醒
      </h2>
      <el-button type="primary" size="small" @click="showAddDialog = true">
        <el-icon style="margin-right:4px"><Plus /></el-icon>
        新增检验
      </el-button>
    </div>

    <!-- Summary stats -->
    <div class="summary-row">
      <div class="summary-item danger" :class="{ active: activeTab === 'expired' }" @click="activeTab = activeTab === 'expired' ? '' : 'expired'">
        <span class="summary-num">{{ stats.expired }}</span>
        <span class="summary-label">已过期</span>
        <span class="active-dot" v-if="activeTab === 'expired'"></span>
      </div>
      <div class="summary-item warning" :class="{ active: activeTab === 'week' }" @click="activeTab = activeTab === 'week' ? '' : 'week'">
        <span class="summary-num">{{ stats.thisWeek }}</span>
        <span class="summary-label">本周到期</span>
        <span class="active-dot" v-if="activeTab === 'week'"></span>
      </div>
      <div class="summary-item primary" :class="{ active: activeTab === 'month' }" @click="activeTab = activeTab === 'month' ? '' : 'month'">
        <span class="summary-num">{{ stats.thisMonth }}</span>
        <span class="summary-label">本月到期</span>
        <span class="active-dot" v-if="activeTab === 'month'"></span>
      </div>
      <div class="summary-item all" :class="{ active: activeTab === 'all' }" @click="activeTab = activeTab === 'all' ? '' : 'all'">
        <span class="summary-num">{{ stats.total }}</span>
        <span class="summary-label">全部</span>
        <span class="active-dot" v-if="activeTab === 'all'"></span>
      </div>
    </div>

    <!-- Timeline -->
    <div class="inspection-timeline" v-if="filteredData.length">
      <div
        class="timeline-row"
        v-for="(row, idx) in filteredData"
        :key="row.id"
        :class="urgencyClass(row.daysLeft)"
      >
        <!-- Countdown badge -->
        <div class="tl-countdown" :class="urgencyClass(row.daysLeft)">
          <span class="countdown-num">{{ row.daysLeft > 0 ? row.daysLeft : '!' }}</span>
          <span class="countdown-unit">{{ row.daysLeft > 0 ? (row.daysLeft > 1 ? '天后' : '明天') : '已过期' }}</span>
        </div>

        <!-- Connector -->
        <div class="tl-connector">
          <div class="tl-dot" :class="urgencyClass(row.daysLeft)"></div>
          <div class="tl-line" v-if="idx < filteredData.length - 1"></div>
        </div>

        <!-- Content -->
        <div class="tl-content">
          <div class="tl-top">
            <div class="tl-target">
              <div class="target-icon" :class="row.targetType === 'TANK' ? 'tank' : 'vehicle'">
                <el-icon :size="18">
                  <component :is="row.targetType === 'TANK' ? Cpu : Van" />
                </el-icon>
              </div>
              <div class="target-info">
                <span class="target-no">{{ row.targetNo }}</span>
                <span class="target-type">{{ row.targetType === 'TANK' ? '储罐' : '车辆' }} · {{ row.inspectionType }}</span>
              </div>
            </div>
            <div class="tl-actions">
              <el-button link type="primary" size="small" @click="handleEdit(row)">
                <el-icon><Edit /></el-icon>
              </el-button>
              <el-button link type="success" size="small" @click="handleComplete(row)">
                <el-icon><CircleCheck /></el-icon>
              </el-button>
              <el-popconfirm title="确定删除？" @confirm="handleDelete(row)">
                <template #reference>
                  <el-button link type="danger" size="small">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </template>
              </el-popconfirm>
            </div>
          </div>
          <div class="tl-dates">
            <div class="date-block">
              <span class="date-label">上次检验</span>
              <span class="date-value">{{ row.lastInspectionDate || '-' }}</span>
            </div>
            <el-icon :size="14" color="#475569"><Right /></el-icon>
            <div class="date-block">
              <span class="date-label">到期日期</span>
              <span class="date-value" :class="{ 'text-danger': row.daysLeft <= 0, 'text-warning': row.daysLeft > 0 && row.daysLeft <= 7 }">
                {{ row.nextInspectionDate || '-' }}
              </span>
            </div>
            <div class="gap-indicator" :class="urgencyClass(row.daysLeft)">
              {{ row.daysLeft > 0 ? `剩余 ${row.daysLeft} 天` : '已过期' }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Empty -->
    <div v-else-if="!loading" class="empty-state">
      <el-icon :size="48" color="#334155"><Bell /></el-icon>
      <p>暂无检验提醒</p>
      <el-button type="primary" @click="showAddDialog = true">新增检验提醒</el-button>
    </div>

    <!-- Add/Edit dialog -->
    <el-dialog v-model="showAddDialog" :title="editingId ? '编辑检验提醒' : '新增检验提醒'" width="500px" class="dark-dialog">
      <el-form :model="form" label-width="100px">
        <el-form-item label="目标类型">
          <el-select v-model="form.targetType" style="width:100%">
            <el-option label="储罐" value="TANK" /><el-option label="车辆" value="VEHICLE" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标编号"><el-input v-model="form.targetNo" /></el-form-item>
        <el-form-item label="检验类型">
          <el-select v-model="form.inspectionType" style="width:100%">
            <el-option label="日常巡检" value="日常巡检" />
            <el-option label="定期检修" value="定期检修" />
            <el-option label="年检" value="年检" />
            <el-option label="压力容器检验" value="压力容器检验" />
          </el-select>
        </el-form-item>
        <el-form-item label="下次巡检"><el-date-picker v-model="form.nextDate" type="date" style="width:100%" /></el-form-item>
        <el-form-item label="提前提醒"><el-input-number v-model="form.daysBefore" :min="1" :max="30" /> 天</el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Bell, Plus, Edit, CircleCheck, Delete, Right, Cpu, Van } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const activeTab = ref('')
const loading = ref(false)
const tableData = ref([])
const showAddDialog = ref(false)
const editingId = ref(null)
const form = ref({ targetType: 'TANK', targetNo: '', inspectionType: '日常巡检', nextDate: null, daysBefore: 3 })

function calcDaysLeft(dateStr) {
  if (!dateStr) return 0
  const target = new Date(dateStr)
  const today = new Date()
  return Math.ceil((target - today) / (1000 * 60 * 60 * 24))
}

function urgencyClass(days) {
  if (days <= 0) return 'expired'
  if (days <= 3) return 'urgent'
  if (days <= 7) return 'warning'
  return 'normal'
}

const stats = computed(() => {
  const all = tableData.value
  return {
    expired: all.filter(d => d.daysLeft <= 0).length,
    thisWeek: all.filter(d => d.daysLeft > 0 && d.daysLeft <= 7).length,
    thisMonth: all.filter(d => d.daysLeft > 7 && d.daysLeft <= 30).length,
    total: all.length
  }
})

const filteredData = computed(() => {
  if (!activeTab.value) return tableData.value
  const filters = {
    expired: d => d.daysLeft <= 0,
    week: d => d.daysLeft > 0 && d.daysLeft <= 7,
    month: d => d.daysLeft > 7 && d.daysLeft <= 30,
    all: () => true
  }
  return tableData.value.filter(filters[activeTab.value] || (() => true))
})

async function fetchData() {
  loading.value = true
  try {
    const url = '/resource/inspection/list'
    const res = await request.get(url)
    const data = res.data?.records || res.data || []
    if (data.length) {
      tableData.value = data.map(d => ({ ...d, daysLeft: calcDaysLeft(d.nextInspectionDate) }))
    } else {
      tableData.value = [
        { id: 1, targetType: 'TANK', targetNo: 'TK-001', inspectionType: '日常巡检', lastInspectionDate: '2026-04-20', nextInspectionDate: '2026-05-04', status: 1 },
        { id: 2, targetType: 'TANK', targetNo: 'TK-002', inspectionType: '日常巡检', lastInspectionDate: '2026-04-18', nextInspectionDate: '2026-05-02', status: 1 },
        { id: 3, targetType: 'TANK', targetNo: 'TK-003', inspectionType: '定期检修', lastInspectionDate: '2026-04-05', nextInspectionDate: '2026-05-12', status: 1 },
        { id: 4, targetType: 'VEHICLE', targetNo: '京A00001', inspectionType: '年检', lastInspectionDate: '2025-05-15', nextInspectionDate: '2026-05-15', status: 1 },
        { id: 5, targetType: 'VEHICLE', targetNo: '京B00002', inspectionType: '年检', lastInspectionDate: '2025-03-20', nextInspectionDate: '2026-03-20', status: 1 },
      ].map(d => ({ ...d, daysLeft: calcDaysLeft(d.nextInspectionDate) }))
    }
    tableData.value.sort((a, b) => a.daysLeft - b.daysLeft)
  } catch {
    tableData.value = [
      { id: 1, targetType: 'TANK', targetNo: 'TK-001', inspectionType: '日常巡检', lastInspectionDate: '2026-04-20', nextInspectionDate: '2026-05-04', status: 1 },
      { id: 2, targetType: 'TANK', targetNo: 'TK-002', inspectionType: '日常巡检', lastInspectionDate: '2026-04-18', nextInspectionDate: '2026-05-02', status: 1 },
      { id: 3, targetType: 'TANK', targetNo: 'TK-003', inspectionType: '定期检修', lastInspectionDate: '2026-04-05', nextInspectionDate: '2026-05-12', status: 1 },
      { id: 4, targetType: 'VEHICLE', targetNo: '京A00001', inspectionType: '年检', lastInspectionDate: '2025-05-15', nextInspectionDate: '2026-05-15', status: 1 },
      { id: 5, targetType: 'VEHICLE', targetNo: '京B00002', inspectionType: '年检', lastInspectionDate: '2025-03-20', nextInspectionDate: '2026-03-20', status: 1 },
    ].map(d => ({ ...d, daysLeft: calcDaysLeft(d.nextInspectionDate) }))
    ElMessage.error('获取检验提醒失败')
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  try {
    const payload = {
      targetType: form.value.targetType,
      targetNo: form.value.targetNo,
      inspectionType: form.value.inspectionType,
      lastInspectionDate: new Date().toISOString().slice(0, 10),
      nextInspectionDate: form.value.nextDate ? form.value.nextDate.toISOString().slice(0, 10) : '',
      daysBefore: form.value.daysBefore
    }
    if (editingId.value) {
      await request.put(`/resource/inspection/${editingId.value}`, payload)
    } else {
      await request.post('/resource/inspection', payload)
    }
    ElMessage.success('保存成功')
    showAddDialog.value = false
    fetchData()
  } catch {
    ElMessage.error('保存失败')
  }
}

function handleEdit(row) {
  editingId.value = row.id
  form.value = {
    targetType: row.targetType,
    targetNo: row.targetNo,
    inspectionType: row.inspectionType,
    nextDate: row.nextInspectionDate ? new Date(row.nextInspectionDate) : null,
    daysBefore: row.daysBefore || 3
  }
  showAddDialog.value = true
}

async function handleComplete(row) {
  try {
    await request.put(`/resource/inspection/${row.id}`, {
      lastInspectionDate: new Date().toISOString().slice(0, 10),
      nextInspectionDate: row.nextInspectionDate
    })
    ElMessage.success('已标记完成')
    fetchData()
  } catch {
    ElMessage.error('操作失败')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除 ${row.targetNo} 的检验提醒？`)
    await request.delete(`/resource/inspection/${row.id}`)
    ElMessage.success('删除成功')
    fetchData()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('删除失败')
  }
}

onMounted(fetchData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #f59e0b; }

/* ====== Summary stats ====== */
.summary-row { display: flex; gap: 12px; margin-bottom: 28px; }
.summary-item {
  flex: 1; text-align: center; padding: 20px 16px;
  background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; cursor: pointer; transition: all 0.2s; position: relative;
}
.summary-item:hover { border-color: rgba(59, 130, 246, 0.3); transform: translateY(-2px); }
.summary-item.active { border-color: rgba(59, 130, 246, 0.5); background: rgba(59, 130, 246, 0.08); }
.summary-num { display: block; font-size: 32px; font-weight: 800; line-height: 1; }
.summary-label { display: block; font-size: 12px; color: #64748b; margin-top: 8px; }
.summary-item.danger .summary-num { color: #f87171; }
.summary-item.warning .summary-num { color: #fbbf24; }
.summary-item.primary .summary-num { color: #60a5fa; }
.summary-item.all .summary-num { color: #e2e8f0; }

.active-dot {
  position: absolute; top: 8px; right: 8px; width: 6px; height: 6px;
  border-radius: 50%; background: #3b82f6; animation: blink 1.5s infinite;
}
@keyframes blink { 0%,100%{opacity:1} 50%{opacity:.3} }

/* ====== Timeline ====== */
.inspection-timeline { padding-left: 8px; }

.timeline-row { display: flex; align-items: stretch; gap: 0; position: relative; }

/* Countdown badge */
.tl-countdown {
  width: 62px; height: 62px; border-radius: 14px;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  flex-shrink: 0; margin-right: 0; margin-top: 8px;
  transition: transform 0.2s;
}
.timeline-row:hover .tl-countdown { transform: scale(1.05); }

.tl-countdown.expired { background: rgba(239, 68, 68, 0.12); border: 1px solid rgba(239, 68, 68, 0.3); }
.tl-countdown.urgent  { background: rgba(239, 68, 68, 0.08); border: 1px solid rgba(239, 68, 68, 0.2); }
.tl-countdown.warning { background: rgba(251, 191, 36, 0.1); border: 1px solid rgba(251, 191, 36, 0.25); }
.tl-countdown.normal  { background: rgba(96, 165, 250, 0.08); border: 1px solid rgba(96, 165, 250, 0.2); }

.countdown-num { font-size: 24px; font-weight: 800; line-height: 1; }
.countdown-unit { font-size: 9px; margin-top: 2px; }
.tl-countdown.expired .countdown-num { color: #f87171; }
.tl-countdown.urgent  .countdown-num { color: #f87171; }
.tl-countdown.warning .countdown-num { color: #fbbf24; }
.tl-countdown.normal  .countdown-num { color: #60a5fa; }
.tl-countdown.expired .countdown-unit { color: #f87171; }
.tl-countdown.urgent  .countdown-unit { color: #f87171; }
.tl-countdown.warning .countdown-unit { color: #fbbf24; }
.tl-countdown.normal  .countdown-unit { color: #94a3b8; }

/* Connector */
.tl-connector {
  display: flex; flex-direction: column; align-items: center;
  width: 28px; flex-shrink: 0; padding-top: 20px;
}
.tl-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.tl-dot.expired { background: #f87171; box-shadow: 0 0 6px rgba(239, 68, 68, 0.5); }
.tl-dot.urgent  { background: #f87171; }
.tl-dot.warning { background: #fbbf24; box-shadow: 0 0 6px rgba(251, 191, 36, 0.4); }
.tl-dot.normal  { background: #475569; }
.tl-line {
  flex: 1; width: 1px; background: rgba(51, 65, 85, 0.5);
  min-height: 30px; margin-top: 4px;
}

/* Content */
.tl-content {
  flex: 1; padding: 12px 16px 16px; margin-bottom: 0; min-width: 0;
}
.tl-top {
  display: flex; justify-content: space-between; align-items: flex-start; gap: 12px;
}
.tl-target { display: flex; align-items: center; gap: 12px; flex: 1; min-width: 0; }
.target-icon {
  width: 36px; height: 36px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.target-icon.tank { background: rgba(59, 130, 246, 0.12); color: #60a5fa; }
.target-icon.vehicle { background: rgba(52, 211, 153, 0.12); color: #34d399; }
.target-info { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.target-no {
  font-family: 'JetBrains Mono', monospace; font-size: 15px; font-weight: 600; color: #e2e8f0;
}
.target-type { font-size: 12px; color: #64748b; }

.tl-actions { display: flex; gap: 2px; flex-shrink: 0; }

.tl-dates {
  display: flex; align-items: center; gap: 12px; margin-top: 10px;
}
.date-block { display: flex; flex-direction: column; gap: 2px; }
.date-label { font-size: 10px; color: #475569; text-transform: uppercase; letter-spacing: 0.5px; }
.date-value { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #94a3b8; }
.date-value.text-danger { color: #f87171; }
.date-value.text-warning { color: #fbbf24; }

.gap-indicator {
  margin-left: auto; padding: 3px 10px; border-radius: 6px;
  font-size: 11px; font-weight: 600; letter-spacing: 0.3px;
}
.gap-indicator.expired { background: rgba(239, 68, 68, 0.12); color: #f87171; }
.gap-indicator.urgent  { background: rgba(239, 68, 68, 0.08); color: #f87171; }
.gap-indicator.warning { background: rgba(251, 191, 36, 0.1); color: #fbbf24; }
.gap-indicator.normal  { background: rgba(96, 165, 250, 0.08); color: #60a5fa; }

/* Empty */
.empty-state {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 80px 0; color: #475569;
}
.empty-state p { margin: 12px 0 16px; font-size: 14px; }

/* Dark dialog */
:deep(.dark-dialog .el-dialog) { background: #1e293b; border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
:deep(.dark-dialog .el-dialog__title) { color: #e2e8f0; }
:deep(.dark-dialog .el-dialog__header) { border-bottom: 1px solid rgba(51, 65, 85, 0.3); padding: 20px 20px 16px; }
:deep(.dark-dialog .el-dialog__footer) { border-top: 1px solid rgba(51, 65, 85, 0.3); padding: 12px 20px 20px; }
:deep(.dark-dialog .el-form-item__label) { color: #cbd5e1; }
:deep(.dark-dialog .el-input__wrapper) {
  background: rgba(30, 41, 59, 0.6); border-color: rgba(51, 65, 85, 0.5); box-shadow: none;
}
:deep(.dark-dialog .el-input__wrapper:hover) { border-color: #3b82f6; }
:deep(.dark-dialog .el-input__wrapper.is-focus) { border-color: #3b82f6; box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3); }
:deep(.dark-dialog .el-input__inner) { color: #e2e8f0; }
:deep(.dark-dialog .el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
:deep(.dark-dialog .el-input-number .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
</style>
