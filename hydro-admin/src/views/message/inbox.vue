<template>
  <div class="inbox-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Message /></el-icon>
        站内信
      </h2>
      <div class="header-actions">
        <span class="unread-badge" v-if="unreadCount > 0">
          未读 <el-badge :value="unreadCount" />
        </span>
        <el-button link type="primary" size="small" @click="markAllRead" :disabled="unreadCount === 0">全部已读</el-button>
        <el-button link type="danger" size="small" @click="batchDelete" :disabled="selectedIds.length === 0">批量删除</el-button>
        <el-button :icon="Refresh" @click="fetchData" size="small">刷新</el-button>
      </div>
    </div>

    <!-- Status strip -->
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

    <!-- Type filter chips -->
    <div class="filter-bar glass-card mb-16">
      <span class="filter-label">类型：</span>
      <div class="chip-group">
        <span class="chip" :class="{ active: activeType === '' }" @click="activeType = ''; fetchData()">全部</span>
        <span class="chip" v-for="t in msgTypes" :key="t.key" :class="{ active: activeType === t.key }" @click="activeType = t.key; fetchData()">
          {{ t.label }}
        </span>
      </div>
    </div>

    <!-- Table -->
    <div class="glass-card table-card">
      <div class="card-header">
        <span>消息列表</span>
        <el-tag size="small" effect="plain">共 {{ total }} 条</el-tag>
      </div>
      <div class="card-body no-padding">
        <el-table :data="tableData" v-loading="loading" class="inbox-table" :row-class-name="rowClass" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="40" />
          <el-table-column label="标题" min-width="260">
            <template #default="{ row }">
              <div class="title-cell" @click.stop="handleRowClick(row)">
                <el-tag size="small" effect="plain" :style="{ borderColor: msgTypeColor(row.msgType), color: msgTypeColor(row.msgType) }" class="type-tag">{{ msgTypeLabel(row.msgType) }}</el-tag>
                <span class="msg-title" :class="{ unread: !row.read }">{{ row.title }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="内容" min-width="300">
            <template #default="{ row }">
              <span class="content-text" :class="{ unread: !row.read }" @click.stop="handleRowClick(row)">{{ row.content }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="80">
            <template #default="{ row }">
              <div class="status-cell">
                <span class="status-dot" :class="row.read ? 'gray' : 'blue'"></span>
                <el-tag :type="row.read ? 'info' : 'success'" size="small" effect="light">{{ row.read ? '已读' : '未读' }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="180">
            <template #default="{ row }">
              <span class="time-text">{{ row.createTime }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="70" fixed="right" align="center">
            <template #default="{ row }">
              <el-popconfirm title="确认删除？" @confirm="deleteMessage(row.id)">
                <template #reference><el-button link type="danger" size="small" @click.stop>删除</el-button></template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card-footer">
        <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
          layout="total, prev, pager, next" @current-change="fetchData" />
      </div>
    </div>

    <!-- Message detail dialog -->
    <el-dialog v-model="showDetail" title="消息详情" width="500px">
      <div v-if="currentMsg" class="msg-detail">
        <h3>{{ currentMsg.title }}</h3>
        <div class="msg-meta">
          <span>{{ currentMsg.createTime }}</span>
          <el-tag size="small" :type="msgTypeStyle(currentMsg.msgType)">{{ msgTypeLabel(currentMsg.msgType) }}</el-tag>
        </div>
        <el-divider />
        <p class="msg-content">{{ currentMsg.content }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh, Message } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
const userStore = useUserStore()

const loading = ref(false)
const tableData = ref([])
const unreadCount = ref(0)
const activeType = ref('')
const selectedIds = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showDetail = ref(false)
const currentMsg = ref(null)

const msgTypes = [
  { key: 'ORDER', label: '订单' },
  { key: 'ALARM', label: '告警' },
  { key: 'SYSTEM', label: '系统' },
  { key: 'DEMAND', label: '需求' },
  { key: 'CERTIFICATE', label: '资质' },
]

function msgTypeLabel(t) { return { ORDER: '订单', ALARM: '告警', SYSTEM: '系统', DEMAND: '需求', CERTIFICATE: '资质' }[t] || '系统' }
function msgTypeStyle(t) { return { ORDER: '', ALARM: 'danger', SYSTEM: 'info', DEMAND: 'warning', CERTIFICATE: 'success' }[t] || 'info' }
function msgTypeColor(t) { return { ORDER: '#3b82f6', ALARM: '#ef4444', SYSTEM: '#94a3b8', DEMAND: '#f59e0b', CERTIFICATE: '#22c55e' }[t] || '#94a3b8' }
function rowClass({ row }) { return !row.read ? 'row-unread' : '' }

const stripStats = computed(() => {
  const total = tableData.value.length || 1
  return [
    { key: 'unread', label: '未读', count: tableData.value.filter(d => !d.read).length, color: '#3b82f6' },
    { key: 'read', label: '已读', count: tableData.value.filter(d => d.read).length, color: '#94a3b8' },
  ].map(s => ({ ...s, pct: Math.round(s.count / total * 100) }))
})

async function fetchData() {
  loading.value = true
  try {
    const params = { userId: userStore.userInfo?.id }
    if (activeType.value) params.type = activeType.value
    const res = await request.get('/notification/in-app', { params })
    let data = res.data || []
    tableData.value = data; total.value = data.length
    try {
      const countRes = await request.get('/notification/in-app/unread-count', { params: { userId: userStore.userInfo?.id } })
      unreadCount.value = countRes.data || 0
    } catch { unreadCount.value = tableData.value.filter(m => !m.read).length }
  } catch { ElMessage.error('获取消息列表失败') }
  finally { loading.value = false }
}

function handleSelectionChange(rows) { selectedIds.value = rows.map(r => r.id) }

async function handleRowClick(row) {
  if (!row.read) {
    try { await request.post(`/notification/in-app/read?userId=${userStore.userInfo?.id}&messageId=${row.id}`) } catch {}
    row.read = true; unreadCount.value = Math.max(0, unreadCount.value - 1)
  }
  currentMsg.value = row; showDetail.value = true
}

async function markAllRead() {
  try {
    await request.post('/notification/in-app/read-all')
    ElMessage.success('全部已读'); tableData.value.forEach(m => m.read = true); unreadCount.value = 0
  } catch { ElMessage.error('操作失败') }
}

async function deleteMessage(id) {
  try {
    await request.delete(`/notification/in-app/${id}`)
    ElMessage.success('已删除'); tableData.value = tableData.value.filter(m => m.id !== id); total.value = Math.max(0, total.value - 1)
  } catch { ElMessage.error('删除失败') }
}

async function batchDelete() {
  if (selectedIds.value.length === 0) return
  try {
    await request.delete('/notification/in-app/batch', { data: { messageIds: selectedIds.value } })
    ElMessage.success(`已删除 ${selectedIds.value.length} 条消息`)
    tableData.value = tableData.value.filter(m => !selectedIds.value.includes(m.id))
    total.value = Math.max(0, total.value - selectedIds.value.length); selectedIds.value = []
  } catch { ElMessage.error('批量删除失败') }
}

onMounted(fetchData)
</script>

<style scoped>
.inbox-page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.unread-badge { color: #94a3b8; font-size: 13px; }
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

/* Filter bar */
.filter-bar { padding: 12px 20px; display: flex; align-items: center; gap: 8px; }
.filter-label { font-size: 12px; color: #64748b; white-space: nowrap; }
.chip-group { display: flex; align-items: center; gap: 6px; }
.chip { padding: 4px 14px; border-radius: 16px; font-size: 12px; color: #94a3b8; background: rgba(30,41,59,0.6); cursor: pointer; transition: all 0.2s; }
.chip:hover { background: rgba(59,130,246,0.1); }
.chip.active { background: rgba(59,130,246,0.15); color: #60a5fa; font-weight: 600; }

/* Table */
.table-card { display: flex; flex-direction: column; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51,65,85,0.5); }
.no-padding :deep(.el-table) { --el-table-border-color: rgba(51,65,85,0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.06); }
.inbox-table { width: 100%; }
.inbox-table :deep(.el-table__body-wrapper) { overflow-y: auto; }
.inbox-table :deep(.el-table__row.row-unread) { background: rgba(59,130,246,0.03); }

.title-cell { display: flex; align-items: center; gap: 8px; }
.type-tag { font-size: 10px; flex-shrink: 0; }
.msg-title { font-size: 13px; color: #94a3b8; }
.msg-title.unread { font-weight: 600; color: #e2e8f0; }
.content-text { font-size: 12px; color: #64748b; }
.content-text.unread { color: #94a3b8; }
.time-text { color: #475569; font-size: 12px; }
.status-cell { display: flex; align-items: center; gap: 6px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; }
.status-dot.blue { background: #3b82f6; box-shadow: 0 0 6px rgba(59,130,246,0.4); }
.status-dot.gray { background: #64748b; }

.msg-detail h3 { color: #fff; margin: 0 0 8px; }
.msg-meta { display: flex; gap: 8px; align-items: center; color: #64748b; font-size: 12px; }
.msg-content { color: #cbd5e1; line-height: 1.7; font-size: 14px; }

:deep(.el-input__wrapper) { background: rgba(30,41,59,0.6); }
</style>
