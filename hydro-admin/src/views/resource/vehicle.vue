<template>
  <div class="vehicle-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Van /></el-icon>
        车辆管理
      </h2>
      <div class="header-actions">
        <el-button type="primary" size="small" @click="openAddDialog"><el-icon style="margin-right:4px"><Plus /></el-icon> 新增车辆</el-button>
      </div>
    </div>

    <!-- Status distribution strip -->
    <div class="status-strip glass-card mb-16">
      <div class="strip-item" v-for="item in statusStrip" :key="item.key">
        <div class="strip-bar">
          <div class="strip-fill" :style="{ width: item.pct + '%', background: item.color }"></div>
        </div>
        <div class="strip-info">
          <span class="strip-label">{{ item.label }}</span>
          <span class="strip-count" :style="{ color: item.color }">{{ item.count }}</span>
        </div>
      </div>
    </div>

    <!-- Search bar -->
    <el-form :inline="true" :model="query" class="glass-card search-card mb-16">
      <el-form-item label="车牌号"><el-input v-model="query.plateNo" placeholder="请输入车牌号" clearable @keyup.enter="loadData" /></el-form-item>
      <el-form-item label="车辆类型">
        <el-select v-model="query.vehicleType" placeholder="全部类型" clearable :teleported="true" style="width: 180px">
          <el-option v-for="t in vehicleTypes" :key="t" :label="t" :value="t" />
        </el-select>
      </el-form-item>
      <el-form-item label="车辆状态">
        <el-select v-model="query.status" placeholder="全部状态" clearable :teleported="true" style="width: 140px">
          <el-option label="空闲" :value="1" />
          <el-option label="交接中" :value="2" />
          <el-option label="长途运输中" :value="3" />
          <el-option label="维修" :value="4" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- Vehicle table -->
    <div class="glass-card table-card">
      <div class="card-header">
        <span>车辆列表</span>
        <el-tag size="small" effect="plain">共 {{ total }} 辆</el-tag>
      </div>
      <div class="card-body no-padding">
        <el-table :data="tableData" v-loading="loading" class="vehicle-table" :row-class-name="rowClass">
          <el-table-column label="车辆信息" min-width="260">
            <template #default="{ row }">
              <div class="vehicle-cell">
                <div class="vehicle-icon" :class="'vtype-' + (row.vehicleType || '').slice(0,1)">
                  <el-icon :size="20"><component :is="vehicleIcon(row.vehicleType)" /></el-icon>
                </div>
                <div class="vehicle-detail">
                  <span class="vehicle-plate">{{ row.plateNo }}</span>
                  <span class="vehicle-type">{{ row.vehicleType || '-' }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="载重" min-width="90">
            <template #default="{ row }">
              <span class="load-value">{{ row.maxLoad ? row.maxLoad + 't' : '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="绑定储罐" min-width="120">
            <template #default="{ row }">
              <el-tag v-if="row.bindTankId && tankMap[row.bindTankId]" size="small" effect="plain">{{ tankMap[row.bindTankId] }}</el-tag>
              <span v-else class="no-bind">未绑定</span>
            </template>
          </el-table-column>
          <el-table-column label="GPS坐标" min-width="180">
            <template #default="{ row }">
              <span v-if="row.lng && row.lat" class="gps-coords">
                <el-icon :size="12" color="#60a5fa"><Location /></el-icon>
                {{ Number(row.lng).toFixed(2) }}, {{ Number(row.lat).toFixed(2) }}
              </span>
              <span v-else class="no-gps">无GPS信号</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <div class="status-cell">
                <span class="status-dot" :class="'sd-' + statusDotClass(row.status)"></span>
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
              <el-button link type="success" size="small" @click="openCertDialog(row)">证书</el-button>
              <el-popconfirm v-if="row.bindTankId" title="确定解除罐体绑定？" @confirm="handleUnbind(row)">
                <template #reference>
                  <el-button link type="warning" size="small">解绑</el-button>
                </template>
              </el-popconfirm>
              <el-button link type="danger" size="small" @click="handleDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card-footer">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="loadData"
        />
      </div>
    </div>

    <!-- Add/Edit dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑车辆' : '新增车辆'" width="550px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="车牌号"><el-input v-model="form.plateNo" placeholder="如：沪A·H2001" /></el-form-item>
        <el-form-item label="车架号"><el-input v-model="form.vin" placeholder="可选" /></el-form-item>
        <el-form-item label="车辆类型">
          <el-select v-model="form.vehicleType" style="width:100%">
            <el-option v-for="t in vehicleTypes" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="载重(吨)"><el-input-number v-model="form.maxLoad" :min="1" :max="100" /></el-form-item>
        <el-form-item label="绑定储罐">
          <el-select v-model="form.bindTankId" style="width:100%" clearable>
            <el-option v-for="t in tankList" :key="t.id" :label="t.tankNo" :value="t.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>

    <!-- Certificate dialog -->
    <el-dialog v-model="certVisible" :title="`车辆证书 — ${certVehicle?.plateNo || ''}`" width="550px">
      <el-table :data="certList" size="small">
        <el-table-column prop="certType" label="证书类型" width="120" />
        <el-table-column prop="certNo" label="编号" min-width="140" />
        <el-table-column label="有效期" width="140">
          <template #default="{ row }"> {{ row.issueDate?.substring(0,10) || '-' }} ~ {{ row.expireDate?.substring(0,10) || '-' }} </template>
        </el-table-column>
        <el-table-column label="操作" width="60">
          <template #default="{ row }">
            <el-button link type="danger" size="small" @click="deleteCert(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="cert-upload mt-16">
        <el-input v-model="certForm.certType" placeholder="证书类型（如：道路运输证）" style="margin-right:8px;width:140px" size="small" />
        <el-input v-model="certForm.certNo" placeholder="编号" style="margin-right:8px;width:120px" size="small" />
        <el-button type="primary" size="small" @click="uploadCert">上传证书</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Van, Plus, Location, Van as VanIcon, Box, Files } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const vehicleTypes = ['氢燃料电池重卡', '液氢运输槽车', '管束车']

const statusMap = { 0: '停用', 1: '空闲', 2: '交接中', 3: '长途运输中', 4: '维修' }
const statusTypeMap = { 0: 'danger', 1: 'success', 2: 'warning', 3: '', 4: 'info' }
function statusLabel(s) { return statusMap[s] ?? '-' }
function statusType(s) { return statusTypeMap[s] ?? 'info' }
function statusDotClass(s) {
  const m = { 0: 'red', 1: 'green', 2: 'yellow', 3: 'blue', 4: 'gray' }
  return m[s] || 'gray'
}

const query = ref({ page: 1, size: 10, plateNo: '', vehicleType: '', status: '' })
const tableData = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const form = ref({ plateNo: '', vin: '', vehicleType: '氢燃料电池重卡', maxLoad: 20, bindTankId: null })

const tankMap = ref({})
const tankList = ref([])

const statusStrip = ref([])

function vehicleIcon(type) {
  if (type === '氢燃料电池重卡') return Van
  if (type === '液氢运输槽车') return Box
  return Files
}

function rowClass({ row }) {
  if (row.status === 3) return 'row-onway'
  if (row.status === 0) return 'row-offline'
  return ''
}

function buildStatusStrip(data) {
  const total = data.length || 1
  statusStrip.value = [
    { key: 'idle', label: '空闲', count: data.filter(d => d.status === 1).length, color: '#34d399' },
    { key: 'handover', label: '交接中', count: data.filter(d => d.status === 2).length, color: '#fbbf24' },
    { key: 'transport', label: '运输中', count: data.filter(d => d.status === 3).length, color: '#60a5fa' },
    { key: 'repair', label: '维修', count: data.filter(d => d.status === 4).length, color: '#94a3b8' },
    { key: 'disabled', label: '停用', count: data.filter(d => d.status === 0).length, color: '#ef4444' },
  ].map(s => ({ ...s, pct: Math.round(s.count / total * 100) }))
}

async function loadTanks() {
  try {
    const res = await request.get('/resource/tank/list', { params: { page: 1, size: 100 } })
    const tanks = res.data?.records || res.data || []
    tanks.forEach(t => { tankMap.value[t.id] = t.tankNo })
    tankList.value = tanks
  } catch { /* ignore */ }
}

async function loadData() {
  loading.value = true
  try {
    const res = await request.get('/resource/vehicle/list', { params: query.value })
    const data = res.data?.records || res.data || []
    if (data.length) {
      tableData.value = data
      total.value = res.data?.total || data.length
    } else {
      /* mock */ tableData.value = [
        { id:1, plateNo:'沪A·H2001', vehicleType:'氢燃料电池重卡', maxLoad:30, bindTankId:1, status:1, lng:121.25, lat:31.29 },
        { id:2, plateNo:'沪A·H2002', vehicleType:'液氢运输槽车', maxLoad:25, bindTankId:2, status:2, lng:120.27, lat:30.18 },
        { id:3, plateNo:'沪A·H2003', vehicleType:'管束车', maxLoad:20, bindTankId:9, status:3, lng:119.82, lat:31.35 },
        { id:4, plateNo:'沪A·H2004', vehicleType:'管束车', maxLoad:18, bindTankId:null, status:4, lng:121.45, lat:31.22 },
      ]
      total.value = 4
    }
    buildStatusStrip(tableData.value)
  } catch { ElMessage.error('获取车辆列表失败') }
  finally { loading.value = false }
}

function resetQuery() {
  query.value = { page: 1, size: 10, plateNo: '', vehicleType: '', status: '' }
  loadData()
}

function openAddDialog() {
  isEdit.value = false; editId.value = null
  form.value = { plateNo:'', vin:'', vehicleType:'氢燃料电池重卡', maxLoad:20, bindTankId:null }
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEdit.value = true; editId.value = row.id
  form.value = { plateNo: row.plateNo, vin: row.vin || '', vehicleType: row.vehicleType, maxLoad: row.maxLoad || row.loadCapacity, bindTankId: row.bindTankId || null }
  dialogVisible.value = true
}

async function handleSave() {
  if (!form.value.plateNo) { ElMessage.warning('请输入车牌号'); return }
  saving.value = true
  try {
    if (isEdit.value) {
      await request.put(`/resource/vehicle/${editId.value}`, form.value)
    } else {
      await request.post('/resource/vehicle/register', form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } catch { ElMessage.error('保存失败') }
  finally { saving.value = false }
}

async function handleUnbind(row) {
  try {
    await request.post(`/resource/vehicle/${row.id}/unbind-tank`)
    ElMessage.success('已解除罐体绑定')
    row.bindTankId = null
  } catch { ElMessage.error('解绑失败') }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除车辆 ${row.plateNo}？`)
    await request.delete(`/resource/vehicle/${row.id}`)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('删除失败')
  }
}

// Certificate
const certVisible = ref(false); const certVehicle = ref(null); const certList = ref([])
const certForm = ref({ certType: '', certNo: '' })
async function openCertDialog(row) {
  certVehicle.value = row; certVisible.value = true
  try { const r = await request.get(`/resource/vehicle/${row.id}/certificates`); certList.value = r.data || [] } catch { certList.value = [] }
}
async function uploadCert() {
  if (!certForm.value.certType || !certForm.value.certNo) { ElMessage.warning('请填写证书类型和编号'); return }
  try {
    await request.post(`/resource/vehicle/${certVehicle.value.id}/certificate`, certForm.value)
    ElMessage.success('证书上传成功'); certForm.value = { certType: '', certNo: '' }
    const r = await request.get(`/resource/vehicle/${certVehicle.value.id}/certificates`); certList.value = r.data || []
  } catch { ElMessage.error('上传失败') }
}
async function deleteCert(certId) {
  try { await request.delete(`/resource/vehicle/certificate/${certId}`); ElMessage.success('已删除'); certList.value = certList.value.filter(c => c.id !== certId) } catch { ElMessage.error('删除证书失败') }
}

onMounted(async () => {
  await loadTanks()
  loadData()
})
</script>

<style scoped>
.vehicle-page { padding: 0; display: flex; flex-direction: column; min-height: 100vh; }

.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; flex-shrink: 0; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.header-actions { display: flex; align-items: center; gap: 12px; }

.glass-card { background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; flex-shrink: 0; }
.mb-16 { margin-bottom: 16px; }

/* ====== Status strip ====== */
.status-strip { padding: 16px 20px; display: flex; align-items: center; gap: 20px; }
.strip-item { display: flex; align-items: center; gap: 10px; flex: 1; }
.strip-bar { flex: 1; height: 8px; background: rgba(30, 41, 59, 0.8); border-radius: 4px; overflow: hidden; min-width: 60px; }
.strip-fill { height: 100%; border-radius: 4px; transition: width 0.6s ease; }
.strip-info { display: flex; flex-direction: column; align-items: flex-start; min-width: 40px; }
.strip-label { font-size: 11px; color: #64748b; }
.strip-count { font-size: 16px; font-weight: 700; font-variant-numeric: tabular-nums; }

/* ====== Search card ====== */
.search-card { padding: 16px 20px; display: flex; flex-wrap: wrap; gap: 8px 16px; align-items: flex-end; }
.search-card :deep(.el-form-item) { margin-bottom: 0; margin-right: 0; }
.search-card :deep(.el-form-item__label) { color: #94a3b8; font-size: 13px; }

/* ====== Table card - fill remaining space ====== */
.table-card { flex: 1; display: flex; flex-direction: column; min-height: 0; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5); color: #fff; font-weight: 600; font-size: 14px; flex-shrink: 0; }
.card-body { flex: 1; min-height: 0; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51, 65, 85, 0.5); flex-shrink: 0; }
.no-padding :deep(.el-table) { --el-table-border-color: rgba(51, 65, 85, 0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30, 41, 59, 0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59, 130, 246, 0.06); }
.vehicle-table { width: 100%; height: 100%; }
.vehicle-table :deep(.el-table__inner-wrapper) { height: 100%; }
.vehicle-table :deep(.el-table__body-wrapper) { overflow-y: auto; }

.vehicle-table :deep(.el-table__row.row-onway) { background: rgba(52, 211, 153, 0.04); }
.vehicle-table :deep(.el-table__row.row-offline) { opacity: 0.55; }

/* Vehicle info cell */
.vehicle-cell { display: flex; align-items: center; gap: 12px; padding: 4px 0; }
.vehicle-icon { width: 36px; height: 36px; border-radius: 8px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.vtype-氢 { background: rgba(96, 165, 250, 0.12); color: #60a5fa; }
.vtype-液 { background: rgba(52, 211, 153, 0.12); color: #34d399; }
.vtype-管 { background: rgba(251, 146, 60, 0.12); color: #fb923c; }
.vehicle-detail { display: flex; flex-direction: column; gap: 2px; }
.vehicle-plate { font-family: 'JetBrains Mono', monospace; font-size: 14px; font-weight: 600; color: #e2e8f0; }
.vehicle-type { font-size: 11px; color: #64748b; }

/* Status cell */
.status-cell { display: flex; align-items: center; gap: 8px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.sd-green { background: #34d399; box-shadow: 0 0 6px rgba(52, 211, 153, 0.4); }
.sd-yellow { background: #fbbf24; box-shadow: 0 0 6px rgba(251, 191, 36, 0.4); }
.sd-blue { background: #60a5fa; box-shadow: 0 0 6px rgba(96, 165, 250, 0.4); animation: pulse-status 2s ease-in-out infinite; }
.sd-gray { background: #94a3b8; }
.sd-red { background: #ef4444; box-shadow: 0 0 6px rgba(239, 68, 68, 0.4); }
@keyframes pulse-status { 0%, 100% { opacity: 1; } 50% { opacity: 0.4; } }

/* Values */
.load-value { font-family: 'JetBrains Mono', monospace; font-size: 13px; color: #cbd5e1; }
.no-bind { color: #475569; font-size: 12px; }
.gps-coords { display: flex; align-items: center; gap: 4px; font-family: 'JetBrains Mono', monospace; font-size: 11px; color: #94a3b8; }
.no-gps { color: #475569; font-size: 12px; }

/* Dialog */
.search-card :deep(.el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
.search-card :deep(.el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
</style>
