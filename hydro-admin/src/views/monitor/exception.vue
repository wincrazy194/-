<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Warning /></el-icon> 异常报告管理</h2>
      <el-button :icon="Refresh" @click="fetchData" :loading="loading">刷新</el-button>
    </div>

    <!-- Stats cards -->
    <el-row :gutter="16" class="mb-16">
      <el-col :span="6">
        <div class="stat-card stat-pending">
          <div class="stat-value">{{ stats.totalPending || 0 }}</div>
          <div class="stat-label">待处理</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-processing">
          <div class="stat-value">{{ stats.totalProcessing || 0 }}</div>
          <div class="stat-label">处理中</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-resolved">
          <div class="stat-value">{{ stats.totalResolved || 0 }}</div>
          <div class="stat-label">已解决</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-ignored">
          <div class="stat-value">{{ stats.totalIgnored || 0 }}</div>
          <div class="stat-label">已忽略</div>
        </div>
      </el-col>
    </el-row>

    <!-- Filters + Table -->
    <div class="glass-card">
      <div class="card-body">
        <el-form :inline="true" :model="query">
          <el-form-item label="异常类型">
            <el-select v-model="query.exceptionType" placeholder="全部" clearable style="width:130px">
              <el-option label="交通事故" value="ACCIDENT" />
              <el-option label="道路阻塞" value="BLOCK" />
              <el-option label="设备异常" value="DEVICE" />
              <el-option label="其他" value="OTHER" />
            </el-select>
          </el-form-item>
          <el-form-item label="处理状态">
            <el-select v-model="query.status" placeholder="全部" clearable style="width:120px">
              <el-option label="待处理" :value="0" />
              <el-option label="处理中" :value="1" />
              <el-option label="已解决" :value="2" />
              <el-option label="已忽略" :value="3" />
            </el-select>
          </el-form-item>
          <el-form-item><el-button type="primary" @click="fetchData">查询</el-button></el-form-item>
        </el-form>

        <el-table :data="tableData" stripe class="dark-table" v-loading="loading">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="orderId" label="关联订单" width="100" />
          <el-table-column prop="exceptionType" label="类型" width="100">
            <template #default="{ row }">
              <el-tag :type="typeTag(row.exceptionType)" size="small">{{ typeLabel(row.exceptionType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="描述" show-overflow-tooltip />
          <el-table-column prop="reportTime" label="上报时间" width="160" />
          <el-table-column prop="status" label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="handleRemark" label="处理备注" width="160" show-overflow-tooltip />
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button v-if="!row.status || row.status < 2" link type="primary" size="small" @click="handleReport(row)">处理</el-button>
              <el-button v-else link type="info" size="small" @click="viewDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap">
          <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
            :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @current-change="fetchData" />
        </div>
      </div>
    </div>

    <!-- Handle dialog -->
    <el-dialog v-model="showHandle" :title="`处理异常报告 #${currentReport?.id}`" width="500px">
      <el-form label-width="80px">
        <el-form-item label="异常类型">
          <el-tag :type="typeTag(currentReport?.exceptionType)" size="small">{{ typeLabel(currentReport?.exceptionType) }}</el-tag>
        </el-form-item>
        <el-form-item label="描述">{{ currentReport?.description }}</el-form-item>
        <el-form-item label="处理结果">
          <el-radio-group v-model="handleForm.status">
            <el-radio :label="1">处理中</el-radio>
            <el-radio :label="2">已解决</el-radio>
            <el-radio :label="3">已忽略</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="handleForm.remark" type="textarea" :rows="3" placeholder="处理说明..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showHandle = false">取消</el-button>
        <el-button type="primary" @click="submitHandle" :loading="handleLoading">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Warning, Refresh } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const tableData = ref([])
const stats = ref({})
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const query = reactive({ exceptionType: null, status: null })
const showHandle = ref(false)
const currentReport = ref(null)
const handleForm = reactive({ status: 2, remark: '' })
const handleLoading = ref(false)

const typeMap = { ACCIDENT: ['交通事故', 'danger'], BLOCK: ['道路阻塞', 'warning'], DEVICE: ['设备异常', 'info'], OTHER: ['其他', ''] }
const statusMap = { 0: ['待处理', ''], 1: ['处理中', 'warning'], 2: ['已解决', 'success'], 3: ['已忽略', 'info'] }
function typeLabel(t) { return typeMap[t]?.[0] || t || '-' }
function typeTag(t) { return typeMap[t]?.[1] || 'info' }
function statusLabel(s) { return statusMap[s]?.[0] || '-' }
function statusTag(s) { return statusMap[s]?.[1] || 'info' }

async function loadStats() {
  try {
    const res = await request.get('/order/exception/statistics')
    stats.value = res.data || {}
  } catch {}
}

async function fetchData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value, ...query }
    const res = await request.get('/order/exception/list', { params })
    const data = res.data || {}
    tableData.value = data.records || []
    total.value = data.total || 0
  } catch {
    ElMessage.error('加载异常报告失败')
  } finally { loading.value = false }
}

function handleReport(row) {
  currentReport.value = row
  handleForm.status = 2
  handleForm.remark = ''
  showHandle.value = true
}

function viewDetail(row) {
  currentReport.value = row
  handleForm.status = row.status
  handleForm.remark = row.handleRemark || ''
  showHandle.value = true
}

async function submitHandle() {
  handleLoading.value = true
  try {
    await request.post(`/order/exception/handle/${currentReport.value.id}`, handleForm)
    ElMessage.success('处理成功')
    showHandle.value = false
    fetchData()
    loadStats()
  } catch {
    ElMessage.error('处理失败')
  } finally { handleLoading.value = false }
}

onMounted(() => { fetchData(); loadStats() })
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #f59e0b; }
.stat-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; padding: 20px; text-align: center; transition: all 0.2s; }
.stat-card:hover { transform: translateY(-2px); }
.stat-value { font-size: 28px; font-weight: 700; }
.stat-label { color: #94a3b8; font-size: 13px; margin-top: 4px; }
.stat-pending { border-color: rgba(239,68,68,0.3); } .stat-pending .stat-value { color: #f87171; }
.stat-processing { border-color: rgba(245,158,11,0.3); } .stat-processing .stat-value { color: #fbbf24; }
.stat-resolved { border-color: rgba(74,222,128,0.3); } .stat-resolved .stat-value { color: #4ade80; }
.stat-ignored { border-color: rgba(100,116,139,0.3); } .stat-ignored .stat-value { color: #94a3b8; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-body { padding: 16px 20px; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
.dark-table { --el-table-border-color: rgba(51,65,85,0.5); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.08); }
.mb-16 { margin-bottom: 16px; }
</style>
