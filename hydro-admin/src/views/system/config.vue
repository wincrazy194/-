<template>
  <div class="config-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Setting /></el-icon>
        配置管理
      </h2>
    </div>

    <!-- Group stats strip -->
    <div class="status-strip glass-card mb-16" v-if="groupedData.length">
      <div class="strip-item" v-for="g in groupStats" :key="g.key">
        <div class="strip-bar">
          <div class="strip-fill" :style="{ width: g.pct + '%', background: g.color }"></div>
        </div>
        <div class="strip-info">
          <span class="strip-label">{{ g.label }}</span>
          <span class="strip-count" :style="{ color: g.color }">{{ g.count }}</span>
        </div>
      </div>
    </div>

    <!-- Config cards by group -->
    <div class="config-sections" v-if="groupedData.length">
      <div class="config-section glass-card" v-for="group in groupedData" :key="group.key">
        <div class="section-header">
          <div class="section-title">
            <span class="section-dot" :style="{ background: group.color }"></span>
            <span>{{ group.label }}</span>
            <el-tag size="small" effect="plain" class="section-count">{{ group.items.length }}</el-tag>
          </div>
        </div>
        <div class="section-body">
          <div class="config-item" v-for="item in group.items" :key="item.id || item.configKey">
            <div class="item-left">
              <span class="item-key">{{ item.configKey }}</span>
              <span class="item-desc">{{ item.description || item.configDesc || '-' }}</span>
            </div>
            <div class="item-right">
              <span class="item-value">{{ item.configValue }}</span>
              <el-button link type="primary" size="small" @click="handleEdit(item)">编辑</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div v-else class="empty-state glass-card">
      <el-icon :size="48" color="#334155"><Setting /></el-icon>
      <p>暂无配置数据</p>
    </div>

    <!-- Edit dialog -->
    <el-dialog v-model="dialogVisible" title="编辑配置" width="500px" class="dark-dialog">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="配置键"><el-input :value="editForm.configKey" disabled /></el-form-item>
        <el-form-item label="说明"><el-input :value="editForm.description || editForm.configDesc || '-'" disabled /></el-form-item>
        <el-form-item label="配置值"><el-input v-model="editForm.configValue" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Setting } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const tableData = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const editForm = ref({})

const groupColors = { amap: '#3b82f6', system: '#22c55e', security: '#ef4444', notification: '#f59e0b', default: '#94a3b8' }
const groupLabels = { amap: '地图配置', system: '系统配置', security: '安全配置', notification: '通知配置' }

async function loadData() {
  try {
    const res = await request.get('/config/list')
    const grouped = res.data || {}
    const list = []
    for (const [group, items] of Object.entries(grouped)) {
      for (const item of items) list.push({ ...item, configGroup: group })
    }
    tableData.value = list
  } catch {
    /* mock */ tableData.value = [
      { configGroup: 'amap', configKey: 'amap.key', configValue: 'your-amap-key', description: '高德地图API Key' },
      { configGroup: 'system', configKey: 'duty.phone', configValue: '400-000-0000', description: '值班电话' },
      { configGroup: 'system', configKey: 'system.name', configValue: '氢储运管理平台', description: '平台名称' },
      { configGroup: 'security', configKey: 'max.login.fail', configValue: '5', description: '最大登录失败次数' },
      { configGroup: 'notification', configKey: 'alarm.threshold', configValue: '3', description: '告警触发阈值' },
    ]
  }
}

const groupedData = computed(() => {
  const map = {}
  tableData.value.forEach(item => {
    const g = item.configGroup || 'other'
    if (!map[g]) map[g] = []
    map[g].push(item)
  })
  return Object.entries(map).map(([key, items]) => ({
    key,
    label: groupLabels[key] || key,
    color: groupColors[key] || groupColors.default,
    items,
  }))
})

const groupStats = computed(() => {
  const groups = groupedData.value
  const total = groups.length || 1
  return groups.map(g => ({ key: g.key, label: g.label, count: g.items.length, color: g.color, pct: Math.round(g.items.length / total * 100) }))
})

function handleEdit(row) { editForm.value = { ...row }; dialogVisible.value = true }

async function handleSave() {
  saving.value = true
  try {
    await request.post('/config/update', null, {
      params: { group: editForm.value.configGroup, key: editForm.value.configKey, newValue: editForm.value.configValue }
    })
    ElMessage.success('保存成功'); dialogVisible.value = false; loadData()
  } catch { ElMessage.error('保存失败') }
  finally { saving.value = false }
}

onMounted(loadData)
</script>

<style scoped>
.config-page { padding: 0; display: flex; flex-direction: column; min-height: 100vh; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; flex-shrink: 0; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #94a3b8; }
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

/* Config sections */
.config-sections { display: flex; flex-direction: column; gap: 16px; }
.config-section { overflow: hidden; }
.section-header { padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); }
.section-title { display: flex; align-items: center; gap: 8px; font-weight: 600; font-size: 14px; color: #fff; }
.section-dot { width: 8px; height: 8px; border-radius: 50%; }
.section-count { margin-left: 4px; }
.section-body { padding: 8px 0; }

/* Config items */
.config-item { display: flex; align-items: center; justify-content: space-between; padding: 10px 20px; border-bottom: 1px solid rgba(51,65,85,0.2); transition: background 0.2s; }
.config-item:last-child { border-bottom: none; }
.config-item:hover { background: rgba(59,130,246,0.04); }
.item-left { display: flex; flex-direction: column; gap: 2px; }
.item-key { font-family: 'JetBrains Mono', monospace; font-size: 13px; font-weight: 600; color: #e2e8f0; }
.item-desc { font-size: 11px; color: #64748b; }
.item-right { display: flex; align-items: center; gap: 12px; }
.item-value { font-size: 13px; color: #cbd5e1; font-family: 'JetBrains Mono', monospace; }

/* Empty */
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 80px 0; color: #475569; }
.empty-state p { margin-top: 12px; font-size: 14px; }

:deep(.el-input__wrapper) { background: rgba(30,41,59,0.6); }

/* Dark dialog */
:deep(.dark-dialog .el-dialog) { background: #1e293b; border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
:deep(.dark-dialog .el-dialog__title) { color: #e2e8f0; }
:deep(.dark-dialog .el-dialog__header) { border-bottom: 1px solid rgba(51, 65, 85, 0.3); padding: 20px 20px 16px; }
:deep(.dark-dialog .el-dialog__footer) { border-top: 1px solid rgba(51, 65, 85, 0.3); padding: 12px 20px 20px; }
:deep(.dark-dialog .el-form-item__label) { color: #cbd5e1; }
:deep(.dark-dialog .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); border-color: rgba(51, 65, 85, 0.5); box-shadow: none; }
:deep(.dark-dialog .el-input__wrapper:hover) { border-color: #3b82f6; }
</style>
