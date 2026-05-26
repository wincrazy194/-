<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Bell /></el-icon> 告警规则</h2>
      <el-button type="primary" size="small" @click="openAddDialog">新增规则</el-button>
    </div>

    <!-- Filter chips -->
    <div class="glass-card filter-bar">
      <div class="filter-row">
        <span class="filter-label">告警类型</span>
        <div class="chip-group">
          <span class="type-chip" :class="{ active: !typeFilter }" @click="typeFilter = ''">全部</span>
          <span
            v-for="t in alarmTypes" :key="t.key"
            class="type-chip"
            :class="{ active: typeFilter === t.key }"
            :style="typeFilter === t.key ? { borderColor: t.color, color: t.color, background: t.bg } : {}"
            @click="typeFilter = typeFilter === t.key ? '' : t.key"
          >{{ t.label }}</span>
        </div>
        <el-tag size="small" effect="plain" style="margin-left: auto;">{{ filteredData.length }} 条规则</el-tag>
      </div>
    </div>

    <!-- Table -->
    <div class="glass-card mt-16 table-card">
        <el-empty v-if="!loading && filteredData.length === 0" description="暂无告警规则" style="padding: 40px 0">
          <el-button type="primary" @click="openAddDialog">新增规则</el-button>
        </el-empty>
        <template v-else>
        <el-table :data="filteredData" stripe class="dark-table table-full" v-loading="loading">
          <el-table-column prop="ruleName" label="规则名称" width="180" />
          <el-table-column label="告警类型" width="100">
            <template #default="{ row }">
              <span class="type-badge" :style="{ color: alarmTypeColor(row.alarmType), borderColor: alarmTypeColor(row.alarmType, 0.3) }">
                {{ alarmTypeLabel(row.alarmType) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="条件" min-width="70">
            <template #default="{ row }">{{ conditionLabel(row.condition) }}</template>
          </el-table-column>
          <el-table-column label="阈值" width="130">
            <template #default="{ row }">
              <span class="threshold-val">{{ row.thresholdValue }}{{ row.condition === 'BETWEEN' ? ' ~ ' + row.thresholdValue2 : '' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="级别" min-width="60">
            <template #default="{ row }">
              <el-tag :type="row.alarmLevel >= 2 ? 'danger' : row.alarmLevel === 1 ? 'warning' : 'info'" size="small">
                {{ row.alarmLevel >= 2 ? '高' : row.alarmLevel === 1 ? '中' : '低' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="deviceType" label="设备类型" min-width="100">
            <template #default="{ row }">{{ row.deviceType || '全部' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="80">
            <template #default="{ row }">
              <span class="status-cell">
                <span class="status-dot" :class="row.status === 1 ? 'sd-on' : 'sd-off'"></span>
                {{ row.status === 1 ? '启用' : '禁用' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
              <el-popconfirm :title="`确定${row.status === 1 ? '禁用' : '启用'}该规则？`" @confirm="handleToggle(row)">
                <template #reference>
                  <el-button link :type="row.status === 1 ? 'warning' : 'success'" size="small">
                    {{ row.status === 1 ? '禁用' : '启用' }}
                  </el-button>
                </template>
              </el-popconfirm>
              <el-popconfirm title="确定删除该规则？" @confirm="handleDelete(row)">
                <template #reference>
                  <el-button link type="danger" size="small">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
        <div class="table-footer" v-if="total > pageSize">
          <el-pagination
            v-model:current-page="page" v-model:page-size="pageSize" :total="total"
            layout="total, sizes, prev, pager, next" @current-change="loadData" @size-change="loadData"
          />
        </div>
        </template>
    </div>

    <!-- Add/Edit dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑告警规则' : '新增告警规则'" width="550px" class="dark-dialog">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="规则名称" prop="ruleName">
          <el-input v-model="form.ruleName" placeholder="请输入规则名称" />
        </el-form-item>
        <el-form-item label="告警类型" prop="alarmType">
          <el-select v-model="form.alarmType" style="width: 100%">
            <el-option v-for="t in alarmTypes" :key="t.key" :label="t.label" :value="t.key" />
          </el-select>
        </el-form-item>
        <el-form-item label="条件" prop="condition">
          <el-select v-model="form.condition" style="width: 100%">
            <el-option label="大于 (GT)" value="GT" /><el-option label="小于 (LT)" value="LT" />
            <el-option label="等于 (EQ)" value="EQ" /><el-option label="区间 (BETWEEN)" value="BETWEEN" />
          </el-select>
        </el-form-item>
        <el-form-item label="阈值" prop="thresholdValue">
          <el-input-number v-model="form.thresholdValue" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="form.condition === 'BETWEEN'" label="第二阈值" prop="thresholdValue2">
          <el-input-number v-model="form.thresholdValue2" :precision="4" style="width: 100%" />
        </el-form-item>
        <el-form-item label="告警级别" prop="alarmLevel">
          <el-select v-model="form.alarmLevel" style="width: 100%">
            <el-option label="低" :value="0" /><el-option label="中" :value="1" /><el-option label="高" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="通知渠道">
          <el-checkbox-group v-model="form.notifyChannels">
            <el-checkbox label="SMS">短信</el-checkbox>
            <el-checkbox label="APP_PUSH">推送</el-checkbox>
            <el-checkbox label="IN_APP">站内信</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="设备类型">
          <el-input v-model="form.deviceType" placeholder="留空表示全部" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const saving = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const formRef = ref(null)
const typeFilter = ref('')
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const alarmTypes = [
  { key: 'TEMP', label: '温度', color: '#f59e0b', bg: 'rgba(245,158,11,0.08)' },
  { key: 'PRESSURE', label: '压力', color: '#ef4444', bg: 'rgba(239,68,68,0.08)' },
  { key: 'SPEED', label: '速度', color: '#3b82f6', bg: 'rgba(59,130,246,0.08)' },
  { key: 'GPS_DEVIATION', label: '偏航', color: '#8b5cf6', bg: 'rgba(139,92,246,0.08)' },
  { key: 'BOG', label: 'BOG', color: '#06b6d4', bg: 'rgba(6,182,212,0.08)' },
  { key: 'OTHER', label: '其他', color: '#94a3b8', bg: 'rgba(148,163,184,0.08)' },
]

const alarmTypeMap = {}
const alarmTypeColorMap = {}
alarmTypes.forEach(t => { alarmTypeMap[t.key] = t.label; alarmTypeColorMap[t.key] = t.color })
const conditionMap = { GT:'大于', LT:'小于', EQ:'等于', BETWEEN:'区间' }

function alarmTypeLabel(t) { return alarmTypeMap[t] || t }
function alarmTypeColor(t, alpha) {
  const c = alarmTypeColorMap[t] || '#94a3b8'
  if (!alpha || alpha >= 1) return c
  const hex = c.replace('#', '')
  const r = parseInt(hex.slice(0,2), 16), g = parseInt(hex.slice(2,4), 16), b = parseInt(hex.slice(4,6), 16)
  return `rgba(${r},${g},${b},${alpha})`
}
function conditionLabel(c) { return conditionMap[c] || c }

const form = ref({
  ruleName: '', alarmType: 'TEMP', condition: 'GT', thresholdValue: 50,
  thresholdValue2: null, alarmLevel: 1, notifyChannels: ['APP_PUSH','IN_APP'],
  deviceType: '', remark: ''
})

const formRules = {
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  alarmType: [{ required: true, message: '请选择告警类型', trigger: 'change' }],
  condition: [{ required: true, message: '请选择条件', trigger: 'change' }],
  thresholdValue: [{ required: true, message: '请输入阈值', trigger: 'blur' }],
  alarmLevel: [{ required: true, message: '请选择告警级别', trigger: 'change' }],
}

const filteredData = computed(() => {
  if (!typeFilter.value) return tableData.value
  return tableData.value.filter(d => d.alarmType === typeFilter.value)
})

async function loadData() {
  loading.value = true
  try {
    const res = await request.get('/alarm/rule/list', { params: { page: page.value, size: pageSize.value } })
    const data = res.data?.records || res.data || []
    tableData.value = Array.isArray(data) ? data : (data.records || [])
    total.value = data.total || tableData.value.length
  } catch {
    tableData.value = [
      { id:1, ruleName:'储罐温度上限', alarmType:'TEMP', condition:'GT', thresholdValue:50, thresholdValue2:null, alarmLevel:2, deviceType:'TANK', status:1, notifyChannels:['APP_PUSH','IN_APP'], remark:'固定储罐高温限制' },
      { id:2, ruleName:'移动罐超压', alarmType:'PRESSURE', condition:'GT', thresholdValue:1.6, thresholdValue2:null, alarmLevel:2, deviceType:'MOBILE_TANK', status:1, notifyChannels:['SMS','APP_PUSH','IN_APP'], remark:'' },
      { id:3, ruleName:'运输超速', alarmType:'SPEED', condition:'GT', thresholdValue:80, thresholdValue2:null, alarmLevel:1, deviceType:'VEHICLE', status:1, notifyChannels:['APP_PUSH','IN_APP'], remark:'' },
      { id:4, ruleName:'偏航告警', alarmType:'GPS_DEVIATION', condition:'GT', thresholdValue:500, thresholdValue2:null, alarmLevel:1, deviceType:'VEHICLE', status:1, notifyChannels:['APP_PUSH'], remark:'偏离路线500m' },
      { id:5, ruleName:'BOG蒸发率', alarmType:'BOG', condition:'GT', thresholdValue:0.5, thresholdValue2:null, alarmLevel:2, deviceType:'TANK', status:0, notifyChannels:['SMS','IN_APP'], remark:'' },
    ]
    total.value = 5
    ElMessage.error('获取规则列表失败')
  } finally { loading.value = false }
}

function openAddDialog() {
  isEdit.value = false; editId.value = null
  form.value = { ruleName:'', alarmType:'TEMP', condition:'GT', thresholdValue:50, thresholdValue2:null, alarmLevel:1, notifyChannels:['APP_PUSH','IN_APP'], deviceType:'', remark:'' }
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEdit.value = true; editId.value = row.id
  let notify = row.notifyChannels
  if (typeof notify === 'string') {
    try { notify = JSON.parse(notify) } catch { notify = ['APP_PUSH','IN_APP'] }
  }
  form.value = {
    ruleName: row.ruleName, alarmType: row.alarmType, condition: row.condition,
    thresholdValue: row.thresholdValue, thresholdValue2: row.thresholdValue2,
    alarmLevel: row.alarmLevel,
    notifyChannels: notify || ['APP_PUSH','IN_APP'],
    deviceType: row.deviceType || '', remark: row.remark || ''
  }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { ...form.value }
    if (isEdit.value) {
      await request.post(`/alarm/rule/update/${editId.value}`, payload)
    } else {
      await request.post('/alarm/rule/add', payload)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } catch { ElMessage.error('保存失败') }
  finally { saving.value = false }
}

async function handleToggle(row) {
  const newStatus = row.status === 1 ? 0 : 1
  try {
    await request.post(`/alarm/rule/toggle/${row.id}`, null, { params: { status: newStatus } })
    ElMessage.success('操作成功')
    loadData()
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(row) {
  try {
    await request.post(`/alarm/rule/delete/${row.id}`)
    ElMessage.success('删除成功')
    loadData()
  } catch { ElMessage.error('删除失败') }
}

onMounted(loadData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #f97316; }
.mt-16 { margin-top: 16px; }

.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; overflow: hidden; }
.table-footer { display: flex; justify-content: flex-end; padding: 12px 20px; border-top: 1px solid rgba(51,65,85,0.3); }

/* Filter bar */
.filter-bar { padding: 14px 20px; }
.filter-row { display: flex; align-items: center; gap: 12px; }
.filter-label { font-size: 13px; color: #94a3b8; white-space: nowrap; }
.chip-group { display: flex; gap: 6px; flex-wrap: wrap; }
.type-chip {
  padding: 4px 12px; border-radius: 16px; border: 1px solid rgba(51, 65, 85, 0.5);
  font-size: 12px; color: #94a3b8; cursor: pointer; transition: all 0.2s; white-space: nowrap;
}
.type-chip:hover { border-color: rgba(59, 130, 246, 0.4); color: #cbd5e1; }
.type-chip.active { border-color: #3b82f6; color: #60a5fa; background: rgba(59, 130, 246, 0.12); }

/* Type badge in table */
.type-badge {
  display: inline-block; padding: 2px 8px; border-radius: 4px;
  border: 1px solid; font-size: 12px; font-weight: 500;
}

.status-cell { display: flex; align-items: center; gap: 6px; color: #cbd5e1; font-size: 13px; }
.status-dot { width: 7px; height: 7px; border-radius: 50%; flex-shrink: 0; }
.sd-on { background: #34d399; box-shadow: 0 0 6px rgba(52, 211, 153, 0.5); }
.sd-off { background: #64748b; }

.threshold-val { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #fbbf24; }

/* Dark table — flush into card */
.dark-table.table-full {
  --el-table-border-color: rgba(51,65,85,0.5);
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(30,41,59,0.5);
  --el-table-text-color: #cbd5e1;
  --el-table-header-text-color: #94a3b8;
  --el-table-row-hover-bg-color: rgba(59,130,246,0.08);
  border: none; border-radius: 0;
}
.dark-table.table-full .el-table__header th:first-child { padding-left: 20px; }
.dark-table.table-full .el-table__body td:first-child { padding-left: 20px; }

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
:deep(.dark-dialog .el-input__wrapper.is-focus) {
  border-color: #3b82f6; box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
:deep(.dark-dialog .el-input__inner) { color: #e2e8f0; }
:deep(.dark-dialog .el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
:deep(.dark-dialog .el-input-number .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
</style>
