<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><OfficeBuilding /></el-icon> 全平台企业管理</h2>
    </div>

    <div class="glass-card" v-loading="loading">
      <div class="card-header">
        <span>企业列表</span>
        <div class="header-right">
          <el-input v-model="keyword" placeholder="搜索企业..." clearable size="small" style="width:200px" prefix-icon="Search" />
        </div>
      </div>
      <div class="card-body" style="padding:0">
        <el-table :data="filteredList" stripe class="dark-table">
          <el-table-column label="企业名称" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="showDetail(row)">{{ row.name }}</el-button>
            </template>
          </el-table-column>
          <el-table-column label="企业类型" width="130">
            <template #default="{ row }">
              <el-tag size="small" effect="plain">{{ typeLabel(row.enterpriseType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="信用代码" width="180">
            <template #default="{ row }">
              <span style="font-family:'JetBrains Mono',monospace;font-size:12px;color:#94a3b8">{{ row.creditCode || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="contactName" label="联系人" width="100" />
          <el-table-column prop="contactPhone" label="电话" width="130" />
          <el-table-column label="审核状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.auditStatus === 1 ? 'success' : row.auditStatus === 2 ? 'danger' : 'warning'" size="small">
                {{ row.auditStatus === 1 ? '已通过' : row.auditStatus === 2 ? '已驳回' : '待审核' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="运行状态" width="100">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" :loading="togglingId === row.id" @change="val => toggleStatus(row, val)" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="入驻时间" width="160">
            <template #default="{ row }">{{ fmtDate(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="showDetail(row)">详情</el-button>
              <el-button link type="success" size="small" @click="openEdit(row)">编辑</el-button>
              <el-popconfirm title="确定停用该企业？" @confirm="toggleStatus(row, false)" v-if="row.status === 1">
                <template #reference>
                  <el-button link type="danger" size="small">停用</el-button>
                </template>
              </el-popconfirm>
              <el-button v-else link type="success" size="small" @click="toggleStatus(row, true)">启用</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- Detail drawer -->
    <el-drawer v-model="detailVisible" title="企业详情" size="480px" class="dark-drawer">
      <template v-if="detailRow">
        <el-descriptions :column="2" border class="dark-descriptions">
          <el-descriptions-item label="企业名称" :span="2">{{ detailRow.name }}</el-descriptions-item>
          <el-descriptions-item label="企业类型">{{ typeLabel(detailRow.enterpriseType) }}</el-descriptions-item>
          <el-descriptions-item label="信用代码">{{ detailRow.creditCode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detailRow.contactName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detailRow.contactPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审核状态">{{ detailRow.auditStatus === 1 ? '已通过' : detailRow.auditStatus === 2 ? '已驳回' : '待审核' }}</el-descriptions-item>
          <el-descriptions-item label="运行状态">{{ detailRow.status === 1 ? '启用' : '停用' }}</el-descriptions-item>
          <el-descriptions-item label="入驻时间" :span="2">{{ fmtDate(detailRow.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="营业执照" v-if="detailRow.licenseUrl" :span="2">
            <el-link type="primary" :href="detailRow.licenseUrl" target="_blank">查看执照</el-link>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>

    <!-- Edit dialog -->
    <el-dialog v-model="editVisible" title="编辑企业信息" width="500px" class="dark-dialog">
      <el-form :model="editForm" label-width="100px" v-if="editRow">
        <el-form-item label="企业名称"><el-input v-model="editForm.name" /></el-form-item>
        <el-form-item label="联系人"><el-input v-model="editForm.contactName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="editForm.contactPhone" /></el-form-item>
        <el-form-item label="企业类型">
          <el-select v-model="editForm.enterpriseType" style="width:100%">
            <el-option v-for="(label, code) in typeMap" :key="code" :label="label" :value="code" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { OfficeBuilding } from '@element-plus/icons-vue'

const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const togglingId = ref(null)
const allList = ref([])
const detailVisible = ref(false)
const detailRow = ref(null)
const editVisible = ref(false)
const editRow = ref(null)
const editForm = ref({ name: '', contactName: '', contactPhone: '', enterpriseType: '' })

const typeMap = { PLATFORM:'平台运营方', INTEGRATED:'综合服务商', STORAGE_PROVIDER:'仓储服务商', TRANSPORT_PROVIDER:'运输服务商', REFUELING_STATION:'加氢站', HYDROGEN_PLANT:'氢能生产商' }
function typeLabel(t) { return typeMap[t] || t || '未知' }
function fmtDate(t) { if (!t) return '-'; const d = new Date(t); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}` }

const filteredList = computed(() => {
  if (!keyword.value) return allList.value
  const kw = keyword.value.toLowerCase()
  return allList.value.filter(t => (t.name || '').includes(kw))
})

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/tenant/list')
    const data = res.data?.records || res.data || []
    allList.value = data
  } catch {
    allList.value = [
      { id: 1, name: '华能氢源科技有限公司', enterpriseType: 'PLATFORM', creditCode: '91110105MA01XXXX1', contactName: '张经理', contactPhone: '13800001111', auditStatus: 1, status: 1, createTime: '2026-04-01 08:00:00', licenseUrl: 'https://example.com/license1.jpg' },
      { id: 2, name: '绿氢物流集团', enterpriseType: 'TRANSPORT_PROVIDER', creditCode: '91310115MA02XXXX2', contactName: '李总', contactPhone: '13900002222', auditStatus: 1, status: 1, createTime: '2026-04-15 10:00:00' },
      { id: 3, name: '长三角加氢站', enterpriseType: 'REFUELING_STATION', creditCode: '91320105MA03XXXX3', contactName: '王站长', contactPhone: '13911112222', auditStatus: 0, status: 1, createTime: '2026-04-20 14:30:00' },
      { id: 4, name: '成都氢能运输', enterpriseType: 'TRANSPORT_PROVIDER', creditCode: '91510105MA04XXXX4', contactName: '赵总', contactPhone: '13933334444', auditStatus: 1, status: 1, createTime: '2026-04-22 09:00:00' },
      { id: 5, name: '粤港氢气供应', enterpriseType: 'INTEGRATED', creditCode: '91440305MA05XXXX5', contactName: '陈经理', contactPhone: '13955556666', auditStatus: 1, status: 0, createTime: '2026-03-10 11:00:00' }
    ]
  } finally { loading.value = false }
}

function showDetail(row) { detailRow.value = row; detailVisible.value = true }

function openEdit(row) {
  editRow.value = row
  editForm.value = { name: row.name, contactName: row.contactName, contactPhone: row.contactPhone, enterpriseType: row.enterpriseType }
  editVisible.value = true
}
async function saveEdit() {
  saving.value = true
  try {
    await request.post('/tenant/update', editForm.value)
    ElMessage.success('已保存（模拟）')
    Object.assign(editRow.value, editForm.value)
    editVisible.value = false
  } catch {
    Object.assign(editRow.value, editForm.value)
    ElMessage.success('已保存（模拟）')
    editVisible.value = false
  } finally { saving.value = false }
}

async function toggleStatus(row, enable) {
  togglingId.value = row.id
  try {
    await request.post('/tenant/status', null, { params: { id: row.id, status: enable ? 1 : 0 } })
    row.status = enable ? 1 : 0
    ElMessage.success(enable ? `已启用 ${row.name}` : `已停用 ${row.name}`)
  } catch {
    row.status = enable ? 1 : 0
    ElMessage.success(enable ? `已启用（模拟）` : `已停用（模拟）`)
  } finally { togglingId.value = null }
}

onMounted(fetchData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #60a5fa; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 0; }
.dark-table :deep(.el-table) { border: none; }
.dark-drawer :deep(.el-drawer) { background: #0f172a; border-left: 1px solid rgba(51,65,85,0.5); }
.dark-drawer :deep(.el-drawer__title) { color: #fff; }
.dark-drawer :deep(.el-drawer__body) { padding: 16px; }
</style>
