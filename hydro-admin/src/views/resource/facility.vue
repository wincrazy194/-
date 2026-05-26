<template>
  <div class="facility-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><OfficeBuilding /></el-icon>
        设施管理
      </h2>
      <div class="header-actions">
        <el-button type="primary" size="small" @click="handleAdd"><el-icon style="margin-right:4px"><Plus /></el-icon> 新增设施</el-button>
      </div>
    </div>

    <!-- Status distribution strip -->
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
    <el-form :inline="true" :model="searchForm" class="glass-card search-card mb-16">
      <el-form-item label="设施名称"><el-input v-model="searchForm.facilityName" placeholder="请输入" clearable @keyup.enter="handleSearch" /></el-form-item>
      <el-form-item label="设施类型">
        <el-select v-model="searchForm.facilityType" placeholder="全部" clearable :teleported="true" style="width:150px">
          <el-option label="储氢站" value="STORAGE_STATION" />
          <el-option label="加氢站" value="REFUELING_STATION" />
          <el-option label="中转站" value="TRANSFER_POINT" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchForm.status" placeholder="全部" clearable :teleported="true" style="width:120px">
          <el-option label="正常" :value="1" />
          <el-option label="停用" :value="0" />
          <el-option label="维护中" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- Table -->
    <div class="glass-card mb-16">
      <div class="card-header">
        <span>设施列表</span>
        <el-tag size="small" effect="plain">共 {{ pagination.total }} 个</el-tag>
      </div>
      <el-table :data="tableData" v-loading="loading" class="facility-table" :row-class-name="rowClass">
        <el-table-column label="设施信息" min-width="240">
          <template #default="{ row }">
            <div class="cell-info">
              <div class="info-icon" :class="'ftype-' + (row.facilityType || '').slice(0,1)">
                <el-icon :size="18"><component :is="facilityIcon(row.facilityType)" /></el-icon>
              </div>
              <div class="info-detail">
                <span class="info-name">{{ row.facilityName }}</span>
                <span class="info-no">{{ row.facilityNo }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :style="{ borderColor: typeColor(row.facilityType), color: typeColor(row.facilityType) }">
              {{ typeLabel(row.facilityType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="地址" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="addr-text">{{ row.location || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="容量" width="100">
          <template #default="{ row }">
            <span class="mono-text">{{ row.designCapacity ? row.designCapacity + 'kg' : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="压力" width="100">
          <template #default="{ row }">
            <span class="mono-text">{{ row.maxPressure ? row.maxPressure + 'MPa' : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <div class="status-cell">
              <span class="status-dot" :class="'sd-' + statusDot(row.status)"></span>
              <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="primary" size="small" @click="handleDetail(row)">详情</el-button>
            <el-popconfirm title="确认删除该设施？" @confirm="handleDelete(row)">
              <template #reference><el-button link type="danger" size="small">删除</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="card-footer">
        <el-pagination v-model:current-page="pagination.page" v-model:page-size="pagination.size" :total="pagination.total"
          :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @current-change="loadData" @size-change="loadData" />
      </div>
    </div>

    <!-- Add/Edit dialog -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="设施名称" prop="facilityName"><el-input v-model="form.facilityName" placeholder="请输入设施名称" /></el-form-item>
        <el-form-item label="设施类型" prop="facilityType">
          <el-select v-model="form.facilityType" placeholder="请选择" style="width:100%">
            <el-option label="储氢站" value="STORAGE_STATION" />
            <el-option label="加氢站" value="REFUELING_STATION" />
            <el-option label="中转站" value="TRANSFER_POINT" />
          </el-select>
        </el-form-item>
        <el-form-item label="设施地址"><el-input v-model="form.location" placeholder="请输入详细地址" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="经度"><el-input-number v-model="form.lng" :precision="6" :step="0.000001" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="纬度"><el-input-number v-model="form.lat" :precision="6" :step="0.000001" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="设计容量(kg)"><el-input-number v-model="form.designCapacity" :min="0" :precision="2" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="最大压力(MPa)"><el-input-number v-model="form.maxPressure" :min="0" :precision="2" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="负责人"><el-input v-model="form.contactName" placeholder="请输入" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="form.contactPhone" placeholder="请输入" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status"><el-radio :value="1">正常</el-radio><el-radio :value="0">停用</el-radio><el-radio :value="2">维护中</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- Detail dialog -->
    <el-dialog v-model="detailVisible" title="设施详情" width="600px">
      <el-descriptions :column="2" border v-if="detailData">
        <el-descriptions-item label="设施编号">{{ detailData.facilityNo }}</el-descriptions-item>
        <el-descriptions-item label="设施名称">{{ detailData.facilityName }}</el-descriptions-item>
        <el-descriptions-item label="设施类型">{{ typeLabel(detailData.facilityType) }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusLabel(detailData.status) }}</el-descriptions-item>
        <el-descriptions-item label="地址" :span="2">{{ detailData.location || '-' }}</el-descriptions-item>
        <el-descriptions-item label="坐标" :span="2">{{ detailData.lng && detailData.lat ? detailData.lng + ', ' + detailData.lat : '-' }}</el-descriptions-item>
        <el-descriptions-item label="设计容量">{{ detailData.designCapacity ? detailData.designCapacity + ' kg' : '-' }}</el-descriptions-item>
        <el-descriptions-item label="最大压力">{{ detailData.maxPressure ? detailData.maxPressure + ' MPa' : '-' }}</el-descriptions-item>
        <el-descriptions-item label="负责人">{{ detailData.contactName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detailData.contactPhone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { OfficeBuilding, Plus, Location, Van, Box } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const tableData = ref([])
const searchForm = reactive({ facilityName: '', facilityType: '', status: null })
const pagination = reactive({ page: 1, size: 20, total: 0 })
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formRef = ref(null)
const form = reactive({ id: null, facilityName: '', facilityType: '', location: '', lng: null, lat: null, designCapacity: null, maxPressure: null, contactName: '', contactPhone: '', status: 1, remark: '' })
const rules = {
  facilityName: [{ required: true, message: '请输入设施名称', trigger: 'blur' }],
  facilityType: [{ required: true, message: '请选择设施类型', trigger: 'change' }]
}
const detailVisible = ref(false)
const detailData = ref(null)

function facilityIcon(type) {
  if (type === 'STORAGE_STATION') return Box
  if (type === 'REFUELING_STATION') return Van
  return Location
}
function typeLabel(t) { return { STORAGE_STATION: '储氢站', REFUELING_STATION: '加氢站', TRANSFER_POINT: '中转站' }[t] || t || '-' }
function typeColor(t) { return { STORAGE_STATION: '#3b82f6', REFUELING_STATION: '#22c55e', TRANSFER_POINT: '#f59e0b' }[t] || '#94a3b8' }
function statusLabel(s) { return { 0: '停用', 1: '正常', 2: '维护中' }[s] || '未知' }
function statusType(s) { return { 0: 'info', 1: 'success', 2: 'warning' }[s] || 'info' }
function statusDot(s) { return { 0: 'red', 1: 'green', 2: 'yellow' }[s] || 'gray' }
function rowClass({ row }) { return row.status === 0 ? 'row-offline' : row.status === 2 ? 'row-maint' : '' }

const stripStats = computed(() => {
  const total = tableData.value.length || 1
  return [
    { key: 'normal', label: '正常', count: tableData.value.filter(d => d.status === 1).length, color: '#4ade80' },
    { key: 'maint', label: '维护中', count: tableData.value.filter(d => d.status === 2).length, color: '#fbbf24' },
    { key: 'offline', label: '停用', count: tableData.value.filter(d => d.status === 0).length, color: '#ef4444' },
  ].map(s => ({ ...s, pct: Math.round(s.count / total * 100) }))
})

async function loadData() {
  loading.value = true
  try {
    const res = await request.get('/resource/facility/list', {
      params: {
        page: pagination.page,
        size: pagination.size,
        facilityName: searchForm.facilityName || undefined,
        facilityType: searchForm.facilityType || undefined,
        status: searchForm.status
      }
    })
    const pageData = res.data
    tableData.value = pageData?.records || pageData?.data?.records || []
    pagination.total = pageData?.total || pageData?.data?.total || 0
  } catch {
    /* mock */ tableData.value = [
      { id:1, facilityNo:'FAC-001', facilityName:'杭州液氢储氢站', facilityType:'STORAGE_STATION', location:'杭州市萧山区化工园区A区', lng:120.25, lat:30.18, designCapacity:5000, maxPressure:45, contactName:'张工', contactPhone:'13800001111', status:1 },
      { id:2, facilityNo:'FAC-002', facilityName:'上海加氢站', facilityType:'REFUELING_STATION', location:'上海市嘉定区汽车城路', lng:121.25, lat:31.29, designCapacity:2000, maxPressure:35, contactName:'李工', contactPhone:'13800001112', status:1 },
      { id:3, facilityNo:'FAC-003', facilityName:'南京中转站', facilityType:'TRANSFER_POINT', location:'南京市六合区化工园', lng:118.78, lat:32.06, designCapacity:3000, maxPressure:40, contactName:'王工', contactPhone:'13800001113', status:2 },
      { id:4, facilityNo:'FAC-004', facilityName:'苏州备用储氢站', facilityType:'STORAGE_STATION', location:'苏州市吴江区', lng:120.62, lat:31.30, designCapacity:4000, maxPressure:50, contactName:'赵工', contactPhone:'13800001114', status:0 },
    ]
    pagination.total = 4
  } finally { loading.value = false }
}

function handleSearch() { pagination.page = 1; loadData() }
function handleReset() { searchForm.facilityName = ''; searchForm.facilityType = ''; searchForm.status = null; pagination.page = 1; loadData() }

function resetForm() {
  form.id = null; form.facilityName = ''; form.facilityType = ''; form.location = ''
  form.lng = null; form.lat = null; form.designCapacity = null; form.maxPressure = null
  form.contactName = ''; form.contactPhone = ''; form.status = 1; form.remark = ''
}

function handleAdd() { resetForm(); dialogTitle.value = '新增储氢设施'; dialogVisible.value = true }
function handleEdit(row) { resetForm(); Object.assign(form, { id: row.id, facilityName: row.facilityName, facilityType: row.facilityType, location: row.location, lng: row.lng, lat: row.lat, designCapacity: row.designCapacity, maxPressure: row.maxPressure, contactName: row.contactName, contactPhone: row.contactPhone, status: row.status, remark: row.remark }); dialogTitle.value = '编辑储氢设施'; dialogVisible.value = true }

async function handleSubmit() {
  try { await formRef.value.validate() } catch { return }
  try {
    if (form.id) await request.put(`/resource/facility/${form.id}`, form)
    else await request.post('/resource/facility', form)
    ElMessage.success('保存成功'); dialogVisible.value = false; loadData()
  } catch { ElMessage.error('操作失败') }
}

async function handleDelete(row) {
  try { await request.delete(`/resource/facility/${row.id}`); ElMessage.success('删除成功'); loadData() }
  catch { ElMessage.error('删除失败') }
}

async function handleDetail(row) {
  try {
    const res = await request.get(`/resource/facility/${row.id}`)
    detailData.value = res.data; detailVisible.value = true
  } catch { ElMessage.error('加载详情失败') }
}

onMounted(loadData)
</script>

<style scoped>
.facility-page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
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

/* Table card */
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51,65,85,0.5); }

/* Table */
.facility-table { --el-table-border-color: rgba(51,65,85,0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.06); }
.facility-table :deep(.el-table__row.row-offline) { opacity: 0.55; }
.facility-table :deep(.el-table__row.row-maint) { background: rgba(251,191,36,0.04); }

/* Cell info */
.cell-info { display: flex; align-items: center; gap: 12px; padding: 4px 0; }
.info-icon { width: 36px; height: 36px; border-radius: 8px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.ftype-S { background: rgba(59,130,246,0.12); color: #3b82f6; }
.ftype-R { background: rgba(34,197,94,0.12); color: #22c55e; }
.ftype-T { background: rgba(245,158,11,0.12); color: #f59e0b; }
.info-detail { display: flex; flex-direction: column; gap: 2px; }
.info-name { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.info-no { font-size: 11px; color: #64748b; font-family: 'JetBrains Mono', monospace; }

/* Status */
.status-cell { display: flex; align-items: center; gap: 8px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.sd-green { background: #4ade80; box-shadow: 0 0 6px rgba(74,222,128,0.4); }
.sd-yellow { background: #fbbf24; box-shadow: 0 0 6px rgba(251,191,36,0.4); }
.sd-red { background: #ef4444; }
.addr-text { color: #94a3b8; font-size: 13px; }
.mono-text { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #cbd5e1; }

/* Dialog */
.search-card :deep(.el-input__wrapper) { background: rgba(30,41,59,0.6); }
.search-card :deep(.el-select .el-input__wrapper) { background: rgba(30,41,59,0.6); }
</style>
