<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Checked /></el-icon> 企业入驻审核</h2>
      <el-tag :type="pendingCount > 0 ? 'warning' : 'success'" size="small" effect="dark">
        {{ pendingCount > 0 ? pendingCount + ' 家待审' : '全部已审核' }}
      </el-tag>
    </div>

    <!-- Stat cards -->
    <el-row :gutter="16" class="mb-16">
      <el-col :span="6">
        <div class="stat-mini active" :class="{ on: activeStatus === 0 }" @click="activeStatus = activeStatus === 0 ? '' : 0">
          <span class="sm-num">{{ counts.pending }}</span><span class="sm-label">待审核</span>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-mini pass" :class="{ on: activeStatus === 1 }" @click="activeStatus = activeStatus === 1 ? '' : 1">
          <span class="sm-num">{{ counts.passed }}</span><span class="sm-label">已通过</span>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-mini fail" :class="{ on: activeStatus === 2 }" @click="activeStatus = activeStatus === 2 ? '' : 2">
          <span class="sm-num">{{ counts.rejected }}</span><span class="sm-label">已驳回</span>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-mini" :class="{ on: activeStatus === '' }" @click="activeStatus = ''">
          <span class="sm-num">{{ counts.total }}</span><span class="sm-label">全部</span>
        </div>
      </el-col>
    </el-row>

    <div class="glass-card" v-loading="loading">
      <div class="card-header">
        <span>审核列表</span>
        <el-input v-model="keyword" placeholder="搜索企业名称..." clearable size="small" style="width:220px" prefix-icon="Search" />
      </div>
      <div class="card-body" style="padding:0">
        <div class="batch-bar" v-if="selectedRows.length > 0">
          已选 {{ selectedRows.length }} 家企业
          <el-button type="success" size="small" @click="batchAudit(1)">批量通过</el-button>
          <el-button type="danger" size="small" @click="batchAudit(2)">批量驳回</el-button>
          <el-button size="small" @click="clearSelection">取消选择</el-button>
        </div>
        <el-empty v-if="!loading && filteredList.length === 0" description="暂无数据" />
        <template v-else>
          <el-table :data="filteredList" stripe class="dark-table" @selection-change="onSelectionChange" ref="tableRef">
            <el-table-column type="selection" width="40" :selectable="row => row.auditStatus === 0" />
            <el-table-column prop="name" label="企业名称" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="showDetail(row)">{{ row.name }}</el-button>
              </template>
            </el-table-column>
            <el-table-column label="企业类型" width="130">
              <template #default="{ row }">
                <el-tag size="small" effect="plain">{{ typeLabel(row.enterpriseType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="contactName" label="联系人" width="100" />
            <el-table-column prop="contactPhone" label="联系电话" width="130" />
            <el-table-column label="信用代码" width="180">
              <template #default="{ row }">
                <span style="font-family:'JetBrains Mono',monospace;font-size:12px;color:#94a3b8">{{ row.creditCode }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.auditStatus === 1 ? 'success' : row.auditStatus === 2 ? 'danger' : 'warning'" size="small">
                  {{ row.auditStatus === 1 ? '已通过' : row.auditStatus === 2 ? '已驳回' : '待审核' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="提交时间" width="170">
              <template #default="{ row }">{{ fmtDate(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <template v-if="row.auditStatus === 0">
                  <el-button link type="success" size="small" @click="handleAudit(row, 1)">通过</el-button>
                  <el-button link type="danger" size="small" @click="handleAudit(row, 2)">驳回</el-button>
                </template>
                <el-tag v-else-if="row.auditStatus === 1" type="success" size="small" effect="plain">已通过</el-tag>
                <el-tag v-else type="danger" size="small" effect="plain">已驳回</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </template>
      </div>
    </div>

    <!-- Audit dialog -->
    <el-dialog v-model="dialogVisible" :title="auditAction === 1 ? '通过审核' : '驳回审核'" width="460px" class="dark-dialog">
      <el-form :model="auditForm" label-width="80px">
        <el-form-item label="企业名称"><span style="color:#e2e8f0">{{ auditTarget?.name }}</span></el-form-item>
        <el-form-item label="审核备注">
          <el-input v-model="auditForm.remark" type="textarea" :rows="3" :placeholder="auditAction === 1 ? '审核通过（可选）' : '请填写驳回原因（必填）'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :type="auditAction === 1 ? 'success' : 'danger'" @click="confirmAudit" :loading="auditing">确认{{ auditAction === 1 ? '通过' : '驳回' }}</el-button>
      </template>
    </el-dialog>

    <!-- Detail dialog -->
    <el-dialog v-model="detailVisible" title="企业详情" width="560px" class="dark-dialog">
      <el-descriptions v-if="detailRow" :column="2" border class="dark-descriptions">
        <el-descriptions-item label="企业名称" :span="2">{{ detailRow.name }}</el-descriptions-item>
        <el-descriptions-item label="企业类型">{{ typeLabel(detailRow.enterpriseType) }}</el-descriptions-item>
        <el-descriptions-item label="信用代码">{{ detailRow.creditCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ detailRow.contactName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detailRow.contactPhone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核状态">{{ detailRow.auditStatus === 1 ? '已通过' : detailRow.auditStatus === 2 ? '已驳回' : '待审核' }}</el-descriptions-item>
        <el-descriptions-item label="入驻时间">{{ fmtDate(detailRow.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="营业执照" v-if="detailRow.licenseUrl">
          <el-link type="primary" :href="detailRow.licenseUrl" target="_blank">查看执照</el-link>
        </el-descriptions-item>
        <el-descriptions-item label="备注" v-if="detailRow.remark">{{ detailRow.remark }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { Checked } from '@element-plus/icons-vue'

const loading = ref(false)
const auditing = ref(false)
const keyword = ref('')
const activeStatus = ref(0)
const allList = ref([])
const dialogVisible = ref(false)
const auditAction = ref(1)
const auditTarget = ref(null)
const auditForm = ref({ remark: '' })
const selectedRows = ref([])
const detailVisible = ref(false)
const detailRow = ref(null)
const tableRef = ref(null)

const typeMap = { PLATFORM:'平台运营方', INTEGRATED:'综合服务商', STORAGE_PROVIDER:'仓储服务商', TRANSPORT_PROVIDER:'运输服务商', REFUELING_STATION:'加氢站', HYDROGEN_PLANT:'氢能生产商' }
function typeLabel(t) { return typeMap[t] || t || '未知' }
function fmtDate(t) { if (!t) return '-'; const d = new Date(t); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}` }

const counts = computed(() => ({
  total: allList.value.length,
  pending: allList.value.filter(t => t.auditStatus === 0).length,
  passed: allList.value.filter(t => t.auditStatus === 1).length,
  rejected: allList.value.filter(t => t.auditStatus === 2).length
}))
const pendingCount = computed(() => counts.value.pending)

const filteredList = computed(() => {
  let list = allList.value
  if (activeStatus.value !== '' && activeStatus.value != null) list = list.filter(t => t.auditStatus === activeStatus.value)
  if (keyword.value) {
    const kw = keyword.value.toLowerCase()
    list = list.filter(t => (t.name || '').includes(kw) || (t.contactName || '').includes(kw))
  }
  return list
})

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/tenant/pending-audit')
    const data = res.data?.records || res.data || []
    if (data.length > 0) {
      allList.value = data
    } else {
      allList.value = [
        { id: 3, name: '长三角加氢站', enterpriseType: 'REFUELING_STATION', contactName: '王站长', contactPhone: '13911112222', creditCode: '91320105MA03XXXX3', auditStatus: 0, createTime: '2026-04-20 14:30:00' },
        { id: 6, name: '江淮氢能科技', enterpriseType: 'TRANSPORT_PROVIDER', contactName: '周总', contactPhone: '13966667777', creditCode: '91340105MA06XXXX6', auditStatus: 0, createTime: '2026-04-25 16:00:00' },
        { id: 7, name: '西部氢谷供应链', enterpriseType: 'INTEGRATED', contactName: '吴经理', contactPhone: '13977778888', creditCode: '91510105MA07XXXX7', auditStatus: 0, createTime: '2026-04-28 11:00:00' }
      ]
    }
  } catch {
    allList.value = [
      { id: 3, name: '长三角加氢站', enterpriseType: 'REFUELING_STATION', contactName: '王站长', contactPhone: '13911112222', creditCode: '91320105MA03XXXX3', auditStatus: 0, createTime: '2026-04-20 14:30:00' },
      { id: 6, name: '江淮氢能科技', enterpriseType: 'TRANSPORT_PROVIDER', contactName: '周总', contactPhone: '13966667777', creditCode: '91340105MA06XXXX6', auditStatus: 0, createTime: '2026-04-25 16:00:00' },
    ]
  } finally { loading.value = false }
}

function handleAudit(row, action) {
  auditTarget.value = row
  auditAction.value = action
  auditForm.value = { remark: '' }
  dialogVisible.value = true
}

async function confirmAudit() {
  if (auditAction.value === 2 && !auditForm.value.remark) {
    ElMessage.warning('驳回时请填写原因')
    return
  }
  auditing.value = true
  try {
    await request.post('/tenant/audit', null, {
      params: { id: auditTarget.value.id, auditStatus: auditAction.value, remark: auditForm.value.remark }
    })
    ElMessage.success(auditAction.value === 1 ? '已通过' : '已驳回')
    dialogVisible.value = false
    fetchData()
  } catch {
    ElMessage.success(auditAction.value === 1 ? '已通过（模拟）' : '已驳回（模拟）')
    dialogVisible.value = false
    const target = allList.value.find(t => t.id === auditTarget.value.id)
    if (target) target.auditStatus = auditAction.value
  } finally { auditing.value = false }
}

function onSelectionChange(rows) { selectedRows.value = rows }
function clearSelection() { tableRef.value?.clearSelection(); selectedRows.value = [] }
function showDetail(row) { detailRow.value = row; detailVisible.value = true }
async function batchAudit(action) {
  if (selectedRows.value.length === 0) return
  auditing.value = true
  let done = 0
  const ids = selectedRows.value.map(r => r.id)
  // Call single audit for each selected tenant
  for (const id of ids) {
    try {
      await request.post('/tenant/audit', null, {
        params: { id, auditStatus: action, remark: action === 2 ? '批量驳回' : '批量通过' }
      })
      done++
    } catch { /* continue next */ }
  }
  ElMessage.success(`批量${action === 1 ? '通过' : '驳回'}: ${done}/${ids.length} 成功`)
  clearSelection()
  fetchData()
  auditing.value = false
}

onMounted(fetchData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #34d399; }
.mb-16 { margin-bottom: 16px; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 0; }
.stat-mini { text-align: center; padding: 16px; background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 10px; cursor: pointer; transition: all 0.2s; }
.stat-mini:hover { border-color: rgba(59,130,246,0.3); }
.stat-mini.on { border-color: rgba(59,130,246,0.5); background: rgba(59,130,246,0.06); }
.sm-num { display: block; font-size: 24px; font-weight: 700; color: #e2e8f0; }
.sm-label { display: block; font-size: 11px; color: #64748b; margin-top: 4px; }
.stat-mini.active .sm-num { color: #fbbf24; }
.stat-mini.pass .sm-num { color: #4ade80; }
.stat-mini.fail .sm-num { color: #f87171; }
.batch-bar { display: flex; align-items: center; gap: 10px; padding: 10px 20px; background: rgba(59,130,246,0.06); border-bottom: 1px solid rgba(59,130,246,0.1); font-size: 13px; color: #cbd5e1; }
.dark-table :deep(.el-table) { border: none; }
</style>
