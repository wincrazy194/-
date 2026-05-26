<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><OfficeBuilding /></el-icon>
        企业信息
      </h2>
      <el-button type="primary" :icon="Edit" @click="openEdit" :loading="saving">编辑信息</el-button>
    </div>

    <!-- 企业概况卡片 -->
    <div class="glass-card">
      <div class="card-header">
        <span>企业概况</span>
        <el-tag :type="info.auditStatus === 1 ? 'success' : 'warning'" size="small">
          {{ info.auditStatus === 1 ? '已认证' : '待审核' }}
        </el-tag>
      </div>
      <div class="card-body">
        <el-empty v-if="!info.name && !loading" description="暂无企业信息" />
        <el-descriptions v-else :column="2" border class="dark-descriptions">
          <el-descriptions-item label="企业名称" :span="2">
            <span class="company-name">{{ info.name || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="企业类型">
            <el-tag size="small" :type="enterpriseTypeTag(info.enterpriseType)">
              {{ enterpriseTypeLabel(info.enterpriseType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="统一社会信用代码">
            <code class="credit-code">{{ info.creditCode || '-' }}</code>
          </el-descriptions-item>
          <el-descriptions-item label="联系人">{{ info.contactPerson || info.contactName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ info.contactPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ info.email || '-' }}</el-descriptions-item>
          <el-descriptions-item label="注册地址" :span="2">{{ info.address || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <!-- 企业统计 -->
    <el-row :gutter="16" class="mt-16">
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(96,165,250,0.15), rgba(96,165,250,0.05))">
            <el-icon :size="22" color="#60a5fa"><Van /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">车辆总数</div>
            <div class="stat-value">{{ stats.vehicleCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(52,211,153,0.15), rgba(52,211,153,0.05))">
            <el-icon :size="22" color="#34d399"><UserFilled /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">人员总数</div>
            <div class="stat-value">{{ stats.personnelCount }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(251,191,36,0.15), rgba(251,191,36,0.05))">
            <el-icon :size="22" color="#fbbf24"><Tickets /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">本月订单</div>
            <div class="stat-value">{{ stats.monthlyOrders }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background: linear-gradient(135deg, rgba(34,211,238,0.15), rgba(34,211,238,0.05))">
            <el-icon :size="22" color="#22d3ee"><TrendCharts /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">安全评分</div>
            <div class="stat-value" :style="{ color: stats.safetyScore >= 80 ? '#4ade80' : stats.safetyScore >= 60 ? '#fbbf24' : '#f87171' }">
              {{ stats.safetyScore }}
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 资质文件 -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>资质文件</span>
        <div style="display:flex;align-items:center;gap:8px">
          <el-tag size="small" :type="qualifications.length > 0 ? 'success' : 'warning'">
            {{ qualifications.length }} 项
          </el-tag>
          <el-button type="primary" size="small" @click="qualVisible = true">上传</el-button>
        </div>
      </div>
      <div class="card-body">
        <el-empty v-if="qualifications.length === 0" description="暂无资质文件" />
        <el-table v-else :data="qualifications" class="dark-table">
          <el-table-column label="资质名称" prop="certType">
            <template #default="{ row }">
              <div class="cert-cell">
                <el-icon :size="16" color="#60a5fa"><Document /></el-icon>
                <span>{{ certTypeLabel(row.certType) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="certType" label="类型" width="160" />
          <el-table-column prop="expireDate" label="到期日期" width="120" />
          <el-table-column label="剩余天数" width="100">
            <template #default="{ row }">
              <span v-if="row.daysLeft === undefined">-</span>
              <span v-else :style="{ color: row.daysLeft <= 0 ? '#f87171' : row.daysLeft <= 30 ? '#fbbf24' : '#4ade80' }">
                {{ row.daysLeft > 0 ? row.daysLeft + '天' : '已过期' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
                {{ row.status === 1 ? '有效' : '已过期' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="60">
            <template #default="{ row }">
              <el-popconfirm title="确定删除？" @confirm="deleteQualification(row.id)">
                <template #reference>
                  <el-button link type="danger" size="small">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="editVisible" title="编辑企业信息" width="600px" class="dark-dialog">
      <el-form :model="editForm" label-width="120px" class="dark-form">
        <el-form-item label="企业名称">
          <el-input v-model="editForm.name" />
        </el-form-item>
        <el-form-item label="企业类型">
          <el-select v-model="editForm.enterpriseType" style="width:100%">
            <el-option label="综合型" value="INTEGRATED" />
            <el-option label="运输型" value="TRANSPORT_PROVIDER" />
            <el-option label="仓储型" value="STORAGE_PROVIDER" />
            <el-option label="加氢站" value="REFUELING_STATION" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人"><el-input v-model="editForm.contactPerson" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="editForm.contactPhone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="editForm.email" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="editForm.address" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    <!-- 资质上传弹窗 -->
    <el-dialog v-model="qualVisible" title="上传资质" width="500px" class="dark-dialog">
      <el-form :model="qualForm" label-width="100px">
        <el-form-item label="资质类型">
          <el-select v-model="qualForm.certType" style="width:100%">
            <el-option label="营业执照" value="BUSINESS_LICENSE" />
            <el-option label="危化经营许可" value="DANGEROUS_BUSINESS" />
            <el-option label="危化运输许可" value="DANGEROUS_TRANSPORT" />
            <el-option label="安全生产许可" value="SAFETY_PRODUCTION" />
          </el-select>
        </el-form-item>
        <el-form-item label="发证日期">
          <el-date-picker v-model="qualForm.issueDate" type="date" style="width:100%" placeholder="选填" />
        </el-form-item>
        <el-form-item label="到期日期">
          <el-date-picker v-model="qualForm.expireDate" type="date" style="width:100%" />
        </el-form-item>
        <el-form-item label="上传文件">
          <el-upload
            class="qual-upload"
            :action="uploadAction"
            :headers="uploadHeaders"
            :on-success="onFileSuccess"
            :on-error="onFileError"
            :before-upload="beforeFileUpload"
            :file-list="fileList"
            :limit="1"
            accept=".pdf,.jpg,.jpeg,.png"
            list-type="text"
          >
            <el-button type="primary" :loading="uploading">
              <el-icon style="margin-right:4px"><UploadFilled /></el-icon>
              {{ uploading ? '上传中...' : '选择文件' }}
            </el-button>
            <template #tip>
              <div class="upload-tip">支持 PDF / JPG / PNG，不超过 10MB</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item label="或文件URL">
          <el-input v-model="qualForm.certUrl" placeholder="直接输入文件地址（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="qualVisible = false">取消</el-button>
        <el-button type="primary" @click="uploadQualification" :disabled="!qualForm.certUrl">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { OfficeBuilding, Edit, Van, UserFilled, Tickets, TrendCharts, Document, UploadFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const loading = ref(false)
const info = ref({})
const qualifications = ref([])
const stats = ref({ vehicleCount: 0, personnelCount: 0, monthlyOrders: 0, safetyScore: 0 })
const editVisible = ref(false)
const editForm = ref({})
const saving = ref(false)
const qualVisible = ref(false)
const uploading = ref(false)
const fileList = ref([])
const qualForm = ref({ certType: '', issueDate: null, expireDate: null, certUrl: '' })
const uploadAction = '/file/upload'
const uploadHeaders = computed(() => ({ Authorization: `Bearer ${localStorage.getItem('token')}` }))

function auditType(s) { return s === 1 ? 'success' : 'warning' }

function enterpriseTypeLabel(t) {
  const map = {
    'INTEGRATED': '综合型', 'TRANSPORT_PROVIDER': '运输型',
    'STORAGE_PROVIDER': '仓储型', 'REFUELING_STATION': '加氢站'
  }
  return map[t] || t || '-'
}

function enterpriseTypeTag(t) {
  const map = { 'INTEGRATED': '', 'TRANSPORT_PROVIDER': 'success', 'STORAGE_PROVIDER': 'warning', 'REFUELING_STATION': 'info' }
  return map[t] || 'info'
}

function certTypeLabel(t) {
  const map = {
    'BUSINESS_LICENSE': '营业执照', 'DANGEROUS_BUSINESS': '危化经营许可证',
    'DANGEROUS_TRANSPORT': '危化运输许可证', 'SAFETY_PRODUCTION': '安全生产许可证'
  }
  return map[t] || t
}

function openEdit() {
  editForm.value = { ...info.value }
  editVisible.value = true
}

async function submitEdit() {
  saving.value = true
  try {
    await request.post('/tenant/update', editForm.value)
    ElMessage.success('企业信息已更新')
    editVisible.value = false
    fetchData()
  } catch {
    ElMessage.error('更新失败，请稍后重试')
  } finally {
    saving.value = false
  }
}

function beforeFileUpload(file) {
  const maxSize = 10 * 1024 * 1024
  if (file.size > maxSize) { ElMessage.warning('文件不能超过 10MB'); return false }
  return true
}
function onFileSuccess(response) {
  uploading.value = false
  fileList.value = []
  if (response.code === 200 && response.data) {
    qualForm.value.certUrl = response.data
    ElMessage.success('文件上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}
function onFileError() {
  uploading.value = false
  ElMessage.error('文件上传失败，请检查网络')
}

async function loadQualifications() {
  const tenantId = userStore.userInfo?.tenantId
  if (!tenantId) return
  try {
    const res = await request.get(`/tenant/${tenantId}/qualifications`)
    qualifications.value = (res.data || []).map(q => ({
      ...q,
      daysLeft: q.expireDate ? Math.ceil((new Date(q.expireDate) - new Date()) / (1000 * 60 * 60 * 24)) : undefined
    }))
  } catch { /* silent */ }
}

async function uploadQualification() {
  const tenantId = userStore.userInfo?.tenantId
  try {
    await request.post(`/tenant/${tenantId}/qualification`, {
      certType: qualForm.value.certType,
      certUrl: qualForm.value.certUrl,
      issueDate: qualForm.value.issueDate ? qualForm.value.issueDate.toISOString().substring(0, 10) : '',
      expireDate: qualForm.value.expireDate ? qualForm.value.expireDate.toISOString().substring(0, 10) : ''
    })
    ElMessage.success('资质上传成功')
    qualVisible.value = false
    qualForm.value = { certType: '', issueDate: null, expireDate: null, certUrl: '' }
    fileList.value = []
    loadQualifications()
  } catch { ElMessage.error('上传失败') }
}

async function deleteQualification(qid) {
  try {
    await request.delete(`/tenant/qualification/${qid}`)
    ElMessage.success('资质已删除')
    loadQualifications()
  } catch { ElMessage.error('删除资质失败') }
}

async function fetchData() {
  loading.value = true
  const tenantId = userStore.userInfo.tenantId
  try {
    const res = await request.get('/tenant/detail', { params: { id: tenantId } })
    info.value = res.data || {}
  } catch {
    info.value = { name: '示例企业', enterpriseType: 'INTEGRATED', creditCode: '91110000MA00XXXX', contactPerson: '张三', contactPhone: '13800000001', auditStatus: 1 }
  }

  try {
    const res = await request.get(`/tenant/${tenantId}/qualifications`)
    qualifications.value = (res.data || []).map(q => ({
      ...q,
      daysLeft: q.expireDate ? Math.ceil((new Date(q.expireDate) - new Date()) / (1000 * 60 * 60 * 24)) : undefined
    }))
  } catch {
    qualifications.value = []
  }

  // 企业统计
  try {
    const res = await request.get('/dashboard/enterprise')
    if (res.data) {
      stats.value = {
        vehicleCount: res.data.totalVehicles || 0,
        personnelCount: 0,       // backend does not return this
        monthlyOrders: res.data.totalOrders || 0,
        safetyScore: res.data.onTimeRate || 0  // use onTimeRate as safety proxy
      }
    }
  } catch { /* silent */ }

  loading.value = false
}

onMounted(() => { fetchData(); loadQualifications() })
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title {
  font-size: 22px; font-weight: 700; color: #fff;
  display: flex; align-items: center; gap: 10px; margin: 0;
}
.page-title .el-icon { color: #3b82f6; }
.mt-16 { margin-top: 16px; }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px; gap: 8px;
}
.card-body { padding: 16px 20px; }

.company-name { font-size: 16px; font-weight: 600; color: #e2e8f0; }
.credit-code { font-family: 'JetBrains Mono', monospace; color: #94a3b8; font-size: 12px; }
.cert-cell { display: flex; align-items: center; gap: 8px; color: #cbd5e1; }

/* Stat cards */
.stat-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  padding: 20px;
  display: flex; align-items: flex-start; gap: 14px;
  transition: all 0.2s ease;
}
.stat-card:hover {
  border-color: rgba(59, 130, 246, 0.3);
  transform: translateY(-2px);
}
.stat-icon {
  width: 44px; height: 44px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.stat-body { flex: 1; }
.stat-label { font-size: 12px; color: #94a3b8; margin-bottom: 6px; }
.stat-value { font-size: 26px; font-weight: 700; color: #fff; line-height: 1; }

/* Dark descriptions */
.dark-descriptions :deep(.el-descriptions__label) {
  background: rgba(30, 41, 59, 0.5);
  color: #94a3b8 !important;
}
.dark-descriptions :deep(.el-descriptions__content) {
  background: rgba(15, 23, 42, 0.6);
  color: #e2e8f0 !important;
}
.dark-descriptions :deep(.el-descriptions__body), :deep(.el-descriptions__cell) {
  border-color: rgba(51, 65, 85, 0.5) !important;
}

/* Dark table */
.dark-table {
  --el-table-border-color: rgba(51, 65, 85, 0.5);
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(30, 41, 59, 0.5);
  --el-table-text-color: #cbd5e1;
  --el-table-header-text-color: #94a3b8;
  --el-table-row-hover-bg-color: rgba(59, 130, 246, 0.08);
}

/* Dark form in dialog */
.dark-form :deep(.el-form-item__label) { color: #cbd5e1; }
.dark-form :deep(.el-input__wrapper) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: none;
}
.dark-form :deep(.el-input__wrapper:hover) { border-color: #3b82f6; }
.dark-form :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
.dark-form :deep(.el-input__inner) { color: #e2e8f0; }
.dark-form :deep(.el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }

/* Dark dialog */
:deep(.dark-dialog .el-dialog) { background: #1e293b; border: 1px solid rgba(51, 65, 85, 0.5); }
:deep(.dark-dialog .el-dialog__title) { color: #e2e8f0; }
:deep(.dark-dialog .el-dialog__header) { border-bottom: 1px solid rgba(51, 65, 85, 0.3); }
:deep(.dark-dialog .el-dialog__footer) { border-top: 1px solid rgba(51, 65, 85, 0.3); }

/* Upload */
.upload-tip { color: #64748b; font-size: 11px; margin-top: 6px; }
.qual-upload :deep(.el-upload-list__item-name) { color: #94a3b8; }
.qual-upload :deep(.el-icon--close) { color: #94a3b8; }
.qual-upload :deep(.el-upload-list__item) { border-color: rgba(51, 65, 85, 0.3); }
</style>
