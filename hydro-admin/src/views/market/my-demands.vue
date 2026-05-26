<template>
  <div class="demands-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><List /></el-icon>
        我的需求
      </h2>
      <div class="header-actions">
        <el-button type="primary" size="small" @click="$router.push('/market/publish')"><el-icon style="margin-right:4px"><Plus /></el-icon> 发布新需求</el-button>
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
        <span>需求列表</span>
        <el-tag size="small" effect="plain">共 {{ total }} 条</el-tag>
      </div>
      <div class="card-body no-padding">
        <el-table :data="tableData" v-loading="loading" class="demand-table" :row-class-name="rowClass">
          <el-table-column label="需求单号" min-width="200">
            <template #default="{ row }">
              <div class="no-cell">
                <span class="demand-no">{{ row.demandNo }}</span>
                <span class="goods-tag">{{ row.goodsType }}</span>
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
          <el-table-column label="数量" width="90">
            <template #default="{ row }">
              <span class="mono">{{ row.quantity }}kg</span>
            </template>
          </el-table-column>
          <el-table-column label="预算" width="110">
            <template #default="{ row }">
              <span class="price">{{ formatPrice(row.budgetAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="报价数" width="80" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.bidCount" size="small" effect="plain" style="color:#f59e0b;border-color:rgba(245,158,11,0.3)">{{ row.bidCount }}</el-tag>
              <span v-else class="muted">0</span>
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
          <el-table-column label="操作" width="200" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="viewBids(row)">报价对比</el-button>
              <el-button v-if="row.status === 0" link type="warning" size="small" @click="handleWithdraw(row)">撤回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card-footer">
        <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
          :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @current-change="fetchData" />
      </div>
    </div>

    <!-- Bid comparison dialog -->
    <el-dialog v-model="showCompare" :title="`报价对比 — ${currentDemand?.demandNo || ''}`" width="750px">
      <el-table :data="compareData" stripe class="dark-table" highlight-current-row>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="bidderTenantId" label="竞标方ID" width="110" />
        <el-table-column prop="bidAmount" label="报价(元)" width="110" sortable>
          <template #default="{ row }">
            <span :style="{ fontWeight: row.isBest ? 700 : 400, color: row.isBest ? '#4ade80' : '#cbd5e1' }">{{ row.bidAmount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" show-overflow-tooltip />
        <el-table-column prop="statusLabel" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : ''" size="small">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="报价时间" width="160" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="primary" size="small" @click="handleAccept(row)">接受</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="compareData.length > 0" class="compare-footer">
        <el-tag type="info" size="small">共 {{ compareData.length }} 条报价 | 最低 {{ lowestBid }} 元 | 最高 {{ highestBid }} 元</el-tag>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { List, Plus, Right } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showCompare = ref(false)
const currentDemand = ref(null)
const compareData = ref([])

const statusMap = { '-1': '草稿', '0': '待匹配', '1': '选标中', '2': '已达成', '9': '已过期' }
const statusTypeMap = { '-1': 'info', '0': '', '1': 'warning', '2': 'success', '9': 'info' }
function statusLabel(s) { return statusMap[String(s)] || '未知' }
function statusType(s) { return statusTypeMap[String(s)] || 'info' }
function statusDot(s) { return { '-1': 'gray', '0': 'blue', '1': 'yellow', '2': 'green', '9': 'gray' }[String(s)] || 'gray' }
function rowClass({ row }) { return row.status === 2 ? 'row-done' : row.status === 0 ? 'row-active' : '' }

function formatPrice(v) { return v ? Number(v).toLocaleString() : '-' }
function shortAddr(addr) { if (!addr) return '-'; const match = addr.match(/([^\s]+?[市区县])/); return match ? match[1] : addr.slice(0, 8) }

const stripStats = computed(() => {
  const total = tableData.value.length || 1
  return [
    { key: 'pending', label: '待匹配', count: tableData.value.filter(d => d.status === 0).length, color: '#3b82f6' },
    { key: 'bidding', label: '选标中', count: tableData.value.filter(d => d.status === 1).length, color: '#fbbf24' },
    { key: 'done', label: '已达成', count: tableData.value.filter(d => d.status === 2).length, color: '#4ade80' },
    { key: 'expired', label: '已过期', count: tableData.value.filter(d => d.status === 9).length, color: '#94a3b8' },
  ].map(s => ({ ...s, pct: Math.round(s.count / total * 100) }))
})

const lowestBid = computed(() => { if (!compareData.value.length) return '-'; return Math.min(...compareData.value.map(b => Number(b.bidAmount))) })
const highestBid = computed(() => { if (!compareData.value.length) return '-'; return Math.max(...compareData.value.map(b => Number(b.bidAmount))) })

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/market/my-demands', { params: { page: page.value, size: pageSize.value } })
    const data = res.data?.records || res.data || []
    if (data.length) { tableData.value = data; total.value = res.data?.total || data.length }
    else { /* mock */ tableData.value = [
      { id: 1, demandNo: 'DM-20260420-001', goodsType: '液氢', quantity: 800, startAddress: '杭州市萧山区化工园区B座', endAddress: '上海市嘉定区氢能产业园', budgetAmount: 12000, status: 2, bidCount: 2 },
      { id: 2, demandNo: 'DM-20260421-002', goodsType: '高压气氢', quantity: 500, startAddress: '杭州市萧山区化工园区B座', endAddress: '苏州市工业园区', budgetAmount: 9500, status: 2, bidCount: 2 },
      { id: 3, demandNo: 'DM-20260422-003', goodsType: '液氢', quantity: 1200, startAddress: '杭州市萧山区化工园区B座', endAddress: '南京市江宁区氢能谷', budgetAmount: 18000, status: 1, bidCount: 3 },
      { id: 4, demandNo: 'DM-20260423-004', goodsType: '高压气氢', quantity: 350, startAddress: '杭州市萧山区化工园区B座', endAddress: '无锡市新吴区', budgetAmount: 7500, status: 0, bidCount: 1 },
    ]; total.value = 4 }
  } catch { ElMessage.error('获取需求列表失败') }
  finally { loading.value = false }
}

async function viewBids(row) {
  currentDemand.value = row
  try {
    const res = await request.get(`/market/bids/${row.id}/compare`)
    let data = res.data || []
    if (data.length > 0) {
      const minAmount = Math.min(...data.map(b => Number(b.bidAmount)))
      data = data.map(b => ({ ...b, isBest: Number(b.bidAmount) === minAmount }))
    }
    compareData.value = data
  } catch {
    try {
      const res2 = await request.get(`/market/bids/${row.id}`)
      const raw = res2.data?.records || res2.data || []
      compareData.value = raw.map(b => ({ ...b, statusLabel: b.status === 0 ? '待选' : b.status === 1 ? '已中标' : '未中标' }))
    } catch { compareData.value = [] }
  }
  showCompare.value = true
}

async function handleAccept(bid) {
  try {
    await ElMessageBox.confirm(`确定接受报价 ¥${bid.bidAmount}？`, '确认选标', { type: 'warning' })
    await request.post(`/market/accept/${bid.id}`)
    ElMessage.success('已接受报价，正在生成订单...'); showCompare.value = false; fetchData()
  } catch {}
}

async function handleWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤回需求 ${row.demandNo}？`)
    await request.post(`/market/withdraw/${row.id}`)
    ElMessage.success('已撤回'); fetchData()
  } catch {}
}

onMounted(fetchData)
</script>

<style scoped>
.demands-page { padding: 0; }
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

/* Table */
.table-card { display: flex; flex-direction: column; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51,65,85,0.5); }
.no-padding :deep(.el-table) { --el-table-border-color: rgba(51,65,85,0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.06); }
.demand-table { width: 100%; }
.demand-table :deep(.el-table__body-wrapper) { overflow-y: auto; }
.demand-table :deep(.el-table__row.row-active) { background: rgba(59,130,246,0.04); }
.demand-table :deep(.el-table__row.row-done) { opacity: 0.65; }

.no-cell { display: flex; align-items: center; gap: 10px; }
.demand-no { font-family: 'JetBrains Mono', monospace; font-size: 13px; font-weight: 600; color: #e2e8f0; }
.goods-tag { font-size: 11px; color: #64748b; }
.route-cell { display: flex; align-items: center; gap: 6px; }
.from, .to { font-size: 13px; color: #94a3b8; }
.mono { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #cbd5e1; }
.price { font-family: 'JetBrains Mono', monospace; font-size: 13px; font-weight: 600; color: #f59e0b; }
.muted { color: #475569; font-size: 12px; }
.status-cell { display: flex; align-items: center; gap: 8px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.sd-blue { background: #3b82f6; box-shadow: 0 0 6px rgba(59,130,246,0.4); }
.sd-yellow { background: #fbbf24; box-shadow: 0 0 6px rgba(251,191,36,0.4); }
.sd-green { background: #4ade80; box-shadow: 0 0 6px rgba(74,222,128,0.4); }
.sd-gray { background: #64748b; }

.compare-footer { margin-top: 12px; text-align: center; }
:deep(.el-input__wrapper) { background: rgba(30,41,59,0.6); }
</style>
