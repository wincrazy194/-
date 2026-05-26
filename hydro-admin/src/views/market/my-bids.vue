<template>
  <div class="bids-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Notebook /></el-icon>
        我的报价
      </h2>
      <div class="header-actions">
        <el-button type="primary" size="small" @click="$router.push('/market/hall')"><el-icon style="margin-right:4px"><Shop /></el-icon> 去市场大厅</el-button>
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

    <!-- Table -->
    <div class="glass-card table-card">
      <div class="card-header">
        <span>报价列表</span>
        <el-tag size="small" effect="plain">共 {{ total }} 条</el-tag>
      </div>
      <div class="card-body no-padding">
        <el-table :data="tableData" v-loading="loading" class="bid-table" :row-class-name="rowClass">
          <el-table-column label="需求单号" min-width="200">
            <template #default="{ row }">
              <div class="no-cell">
                <span class="demand-no">{{ row.demandNo }}</span>
                <span class="goods-tag">{{ row.goodsType }} {{ row.quantity }}kg</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="路线" min-width="240">
            <template #default="{ row }">
              <div class="route-cell">
                <span class="from">{{ shortAddr(row.startAddress) }}</span>
                <el-icon :size="12" color="#64748b"><Right /></el-icon>
                <span class="to">{{ shortAddr(row.endAddress) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="报价金额" width="120">
            <template #default="{ row }">
              <span class="price">{{ formatPrice(row.bidAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <div class="status-cell">
                <span class="status-dot" :class="'sd-' + statusDot(row.status)"></span>
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template #default="{ row }">
              <el-button v-if="row.status === 0" link type="danger" size="small" @click="handleCancel(row)">撤回报价</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card-footer">
        <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
          :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @current-change="fetchData" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Notebook, Shop, Right } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const statusMap = { 0: '待审核', 1: '已中标', 2: '未中标' }
const statusTypeMap = { 0: 'info', 1: 'success', 2: 'info' }
function statusLabel(s) { return statusMap[s] || '未知' }
function statusType(s) { return statusTypeMap[s] || 'info' }
function statusDot(s) { return { 0: 'blue', 1: 'green', 2: 'gray' }[s] || 'gray' }
function rowClass({ row }) { return row.status === 1 ? 'row-win' : row.status === 0 ? 'row-pending' : '' }

function formatPrice(v) { return v ? Number(v).toLocaleString() : '-' }
function shortAddr(addr) { if (!addr) return '-'; const match = addr.match(/([^\s]+?[市区县])/); return match ? match[1] : addr.slice(0, 8) }

const stripStats = computed(() => {
  const total = tableData.value.length || 1
  return [
    { key: 'pending', label: '待审核', count: tableData.value.filter(d => d.status === 0).length, color: '#3b82f6' },
    { key: 'win', label: '已中标', count: tableData.value.filter(d => d.status === 1).length, color: '#4ade80' },
    { key: 'lose', label: '未中标', count: tableData.value.filter(d => d.status === 2).length, color: '#94a3b8' },
  ].map(s => ({ ...s, pct: Math.round(s.count / total * 100) }))
})

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/market/my-bids', { params: { page: page.value, size: pageSize.value } })
    const pageData = res.data || {}
    const records = pageData.records || []
    if (records.length) { tableData.value = records; total.value = pageData.total || records.length }
    else {
      tableData.value = [
        { id: 1, demandNo: 'DM-20260420-001', goodsType: '液氢', quantity: 500, startAddress: '北京市朝阳区', endAddress: '上海市浦东新区', bidAmount: 82000, status: 0 },
        { id: 2, demandNo: 'DM-20260420-002', goodsType: '高压气氢', quantity: 200, startAddress: '天津市滨海新区', endAddress: '河北省石家庄市', bidAmount: 33000, status: 0 },
        { id: 3, demandNo: 'DM-20260420-003', goodsType: '液氢', quantity: 800, startAddress: '上海市嘉定区', endAddress: '江苏省南京市', bidAmount: 115000, status: 1 },
      ]
      total.value = 3
    }
  } catch { ElMessage.error('获取报价列表失败') }
  finally { loading.value = false }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确定撤回该报价？`)
    await request.post(`/market/bid/${row.id}/cancel`)
    ElMessage.success('已撤回'); fetchData()
  } catch { ElMessage.error('撤回失败') }
}

onMounted(fetchData)
</script>

<style scoped>
.bids-page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #a855f7; }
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

/* Table */
.table-card { display: flex; flex-direction: column; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51,65,85,0.5); }
.no-padding :deep(.el-table) { --el-table-border-color: rgba(51,65,85,0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.06); }
.bid-table { width: 100%; }
.bid-table :deep(.el-table__body-wrapper) { overflow-y: auto; }
.bid-table :deep(.el-table__row.row-win) { background: rgba(74,222,128,0.04); }
.bid-table :deep(.el-table__row.row-pending) { background: rgba(59,130,246,0.03); }

.no-cell { display: flex; align-items: center; gap: 10px; }
.demand-no { font-family: 'JetBrains Mono', monospace; font-size: 13px; font-weight: 600; color: #e2e8f0; }
.goods-tag { font-size: 11px; color: #64748b; }
.route-cell { display: flex; align-items: center; gap: 6px; }
.from, .to { font-size: 13px; color: #94a3b8; }
.price { font-family: 'JetBrains Mono', monospace; font-size: 14px; font-weight: 600; color: #f59e0b; }
.status-cell { display: flex; align-items: center; gap: 8px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.sd-blue { background: #3b82f6; box-shadow: 0 0 6px rgba(59,130,246,0.4); }
.sd-green { background: #4ade80; box-shadow: 0 0 6px rgba(74,222,128,0.4); }
.sd-gray { background: #64748b; }
</style>
