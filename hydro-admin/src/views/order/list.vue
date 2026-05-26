<template>
  <div class="order-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><List /></el-icon>
        订单中心
      </h2>
      <p class="page-desc">氢储运订单全生命周期管理，实时追踪运输状态</p>
      <div class="header-right">
        <el-button type="success" @click="openInternalDispatch" v-if="userStore.userInfo?.enterpriseType === 'INTEGRATED'">
          <el-icon style="margin-right:4px"><Plus /></el-icon>内部派发
        </el-button>
      </div>
    </div>

    <!-- Status stat cards -->
    <el-row :gutter="16">
      <el-col :span="4" v-for="card in statusCards" :key="card.key">
        <div
          class="stat-card"
          :class="{ 'stat-active': card.key === statusFilter, 'stat-warning': card.key === 'LOADING', 'stat-danger': card.key === 'CANCELLED' }"
          @click="statusFilter = card.key; loadData()"
        >
          <div class="stat-icon" :style="{ background: card.iconBg }">
            <el-icon :size="20" :color="card.iconColor"><component :is="card.icon" /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value">
              <span class="count-num">{{ card.count }}</span>
              <span v-if="card.key === statusFilter" class="active-dot"></span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Search & filter bar -->
    <div class="filter-bar mt-16">
      <el-input
        v-model="query.orderNo"
        placeholder="搜索订单号"
        clearable
        prefix-icon="Search"
        style="width: 240px"
        @keyup.enter="loadData"
      />
      <el-select v-model="query.goodsType" placeholder="货物类型" clearable style="width: 160px">
        <el-option label="液氢" value="液氢" />
        <el-option label="高压气氢" value="高压气氢" />
      </el-select>
      <el-select v-model="query.plateNo" placeholder="车牌号" clearable style="width: 160px">
        <el-option v-for="p in plateOptions" :key="p" :label="p" :value="p" />
      </el-select>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        format="YYYY-MM-DD"
        value-format="YYYY-MM-DD"
        style="width: 260px"
      />
      <el-button type="primary" @click="loadData">查询</el-button>
      <el-button @click="resetFilter">重置</el-button>
    </div>

    <!-- Order cards -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span>订单列表</span>
        <div class="header-actions">
          <el-tag size="small" effect="plain">共 {{ total }} 条</el-tag>
          <el-button type="primary" size="small" @click="$router.push('/order/warehouse')">
            <el-icon style="margin-right: 4px"><Tickets /></el-icon>
            仓管待办
          </el-button>
        </div>
      </div>
      <div class="card-body">
        <div v-loading="loading" class="order-grid">
          <div
            v-for="order in tableData"
            :key="order.id"
            class="order-card"
            @click="viewDetail(order)"
          >
            <div class="order-top">
              <span class="order-no">{{ order.orderNo }}</span>
              <el-tag
                :type="statusType(order.stateMachine)"
                size="small"
                class="status-tag"
                :class="order.stateMachine === 'ON_WAY' ? 'status-pulse' : ''"
              >
                <span v-if="order.stateMachine === 'ON_WAY'" class="pulse-dot"></span>
                {{ stateLabel(order.stateMachine) }}
              </el-tag>
            </div>
            <div class="order-route">
              <div class="route-point start"><div class="route-dot"></div><span class="route-label">起点</span></div>
              <div class="route-line"><div class="route-track"></div></div>
              <div class="route-point end"><div class="route-dot"></div><span class="route-label">终点</span></div>
            </div>
            <div class="order-addresses">
              <span class="addr start-addr">{{ order.startAddress || '-' }}</span>
              <span class="addr end-addr">{{ order.endAddress || '-' }}</span>
            </div>
            <div class="order-meta">
              <div class="meta-left">
                <div class="meta-item" v-if="order.plateNo"><el-icon :size="14" color="#60a5fa"><Van /></el-icon><span>{{ order.plateNo }}</span></div>
                <div class="meta-item no-driver" v-else><span>未派车</span></div>
                <span class="goods-badge" :class="order.goodsType === '液氢' ? 'liquid' : 'gas'">{{ order.goodsType || '-' }}</span>
              </div>
              <div class="meta-right"><span class="fee-value">{{ order.totalFee ? '¥' + order.totalFee : '-' }}</span></div>
            </div>
            <div class="order-actions" v-if="order.stateMachine === 'CREATED' || order.stateMachine === 'DISPATCHED'">
              <el-button
                v-if="order.stateMachine === 'CREATED'"
                type="primary"
                size="small"
                @click.stop="openDispatch(order)"
              >派车</el-button>
              <el-popconfirm
                title="确定取消该订单？"
                @confirm="handleCancel(order)"
                @click.stop
              >
                <template #reference>
                  <el-button type="danger" size="small" @click.stop>取消订单</el-button>
                </template>
              </el-popconfirm>
            </div>
            <div class="order-time"><el-icon :size="12" color="#64748b"><Clock /></el-icon><span>{{ order.createTime }}</span></div>
          </div>
          <div v-if="!loading && tableData.length === 0" class="empty-state"><el-empty description="暂无订单数据" :image-size="120"><el-button type="primary" @click="$router.push('/market/hall')">前往供需大厅</el-button></el-empty></div>
        </div>

        <!-- Pagination -->
        <div class="pagination-wrap" v-if="total > 0">
          <el-pagination
            v-model:current-page="query.page"
            v-model:page-size="query.size"
            :total="total"
            :page-sizes="[8, 16, 24]"
            @current-change="loadData"
            @size-change="loadData"
            layout="total, sizes, prev, pager, next"
          />
        </div>
      </div>
    </div>

    <!-- Internal dispatch dialog -->
    <el-dialog v-model="internalVisible" title="储运一体内部派发" width="500px">
      <el-form :model="internalForm" label-width="100px">
        <el-form-item label="货物类型">
          <el-select v-model="internalForm.goodsType" style="width:100%">
            <el-option label="液氢" value="液氢" /><el-option label="高压气氢" value="高压气氢" /><el-option label="LNG" value="LNG" />
          </el-select>
        </el-form-item>
        <el-form-item label="数量(kg)"><el-input-number v-model="internalForm.quantity" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="起址"><el-input v-model="internalForm.startAddress" /></el-form-item>
        <el-form-item label="止址"><el-input v-model="internalForm.endAddress" /></el-form-item>
        <el-form-item label="预算(元)"><el-input-number v-model="internalForm.budgetAmount" :min="0" :step="1000" style="width:100%" /></el-form-item>
        <el-form-item label="选择车辆">
          <el-select v-model="internalForm.vehicleId" style="width:100%" placeholder="请选择">
            <el-option v-for="v in vehicleOptions" :key="v.id" :label="v.label" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="指派司机">
          <el-select v-model="internalForm.driverUserId" style="width:100%" placeholder="请选择">
            <el-option v-for="d in driverOptions" :key="d.id" :label="d.label" :value="d.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="internalVisible = false">取消</el-button>
        <el-button type="success" @click="submitInternal" :loading="internalLoading">生成订单并派车</el-button>
      </template>
    </el-dialog>

    <!-- Dispatch dialog -->
    <el-dialog v-model="dispatchVisible" title="派车调度" width="480px">
      <el-form label-width="100px">
        <el-form-item label="订单">
          <el-input :value="dispatchOrder?.orderNo" disabled />
        </el-form-item>
        <el-form-item label="选择车辆">
          <el-select v-model="dispatchForm.vehicleId" style="width:100%" placeholder="请选择车辆">
            <el-option v-for="v in vehicleOptions" :key="v.id" :label="v.label" :value="v.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="指派司机">
          <el-select v-model="dispatchForm.driverId" style="width:100%" placeholder="请选择司机">
            <el-option v-for="d in driverOptions" :key="d.id" :label="d.label" :value="d.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dispatchVisible = false">取消</el-button>
        <el-button type="primary" @click="submitDispatch" :loading="dispatching">确认派车</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus,
  List, Tickets, Van, Clock,
  Loading as LoadingIcon,
  Search
} from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const statusFilter = ref('')
const query = ref({ page: 1, size: 8, orderNo: '', goodsType: '', plateNo: '' })
const tableData = ref([])
const total = ref(0)
const loading = ref(false)
const dateRange = ref([])
const plateOptions = ref([])

const statusCounts = ref({
  CREATED: 0, DISPATCHED: 0, LOADING: 0,
  ON_WAY: 0, UNLOADING: 0, FINISHED: 0, CANCELLED: 0
})

const statusCards = ref([
  { key: '', label: '全部', count: 0, icon: List, iconBg: 'linear-gradient(135deg, rgba(96,165,250,0.15), rgba(96,165,250,0.05))', iconColor: '#60a5fa' },
  { key: 'CREATED', label: '已创建', count: 0, icon: Clock, iconBg: 'linear-gradient(135deg, rgba(100,116,139,0.15), rgba(100,116,139,0.05))', iconColor: '#94a3b8' },
  { key: 'DISPATCHED', label: '已派车', count: 0, icon: Van, iconBg: 'linear-gradient(135deg, rgba(96,165,250,0.15), rgba(96,165,250,0.05))', iconColor: '#60a5fa' },
  { key: 'LOADING', label: '装货中', count: 0, icon: LoadingIcon, iconBg: 'linear-gradient(135deg, rgba(251,191,36,0.15), rgba(251,191,36,0.05))', iconColor: '#fbbf24' },
  { key: 'ON_WAY', label: '运输中', count: 0, icon: Van, iconBg: 'linear-gradient(135deg, rgba(52,211,153,0.15), rgba(52,211,153,0.05))', iconColor: '#34d399' },
  { key: 'UNLOADING', label: '待签收', count: 0, icon: LoadingIcon, iconBg: 'linear-gradient(135deg, rgba(251,146,60,0.15), rgba(251,146,60,0.05))', iconColor: '#fb923c' },
])

// Dynamically compute "all" count + finished/cancelled cards
function refreshCards() {
  const c = statusCounts.value
  statusCards.value[0].count = Object.values(c).reduce((a, b) => a + b, 0)
  statusCards.value[1].count = c.CREATED || 0
  statusCards.value[2].count = c.DISPATCHED || 0
  statusCards.value[3].count = c.LOADING || 0
  statusCards.value[4].count = c.ON_WAY || 0
  statusCards.value[5].count = c.UNLOADING || 0
}

const stateMap = {
  'CREATED': '已创建', 'DISPATCHED': '已派车', 'LOADING': '装货中',
  'ON_WAY': '运输中', 'UNLOADING': '待签收', 'FINISHED': '已完成', 'CANCELLED': '已取消'
}
const stateTypeMap = {
  'CREATED': 'info', 'DISPATCHED': '', 'LOADING': 'warning',
  'ON_WAY': 'success', 'UNLOADING': 'warning', 'FINISHED': 'success', 'CANCELLED': 'danger'
}
function stateLabel(s) { return stateMap[s] || s || '-' }
function statusType(s) { return stateTypeMap[s] || 'info' }

async function loadData() {
  loading.value = true
  try {
    const params = { ...query.value }
    if (statusFilter.value) params.state = statusFilter.value
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    // Clean empty params
    Object.keys(params).forEach(k => { if (params[k] === '') delete params[k] })
    const res = await request.get('/order/list', { params })
    const data = res.data || {}
    tableData.value = data.records || []
    total.value = data.total || 0
  } catch {
    ElMessage.warning('订单列表加载失败，请检查后端服务')
    tableData.value = []
    total.value = 0
  }
  loading.value = false
}

async function fetchStatusCounts() {
  try {
    const res = await request.get('/order/status-counts')
    statusCounts.value = res.data || statusCounts.value
  } catch {
    // 后端未实现时静默跳过，卡片显示0
  }
  refreshCards()
}

async function fetchPlateOptions() {
  try {
    const res = await request.get('/order/plate-options')
    plateOptions.value = res.data || []
  } catch {
    // 后端未实现时静默跳过
  }
}

function resetFilter() {
  query.value = { page: 1, size: 8, orderNo: '', goodsType: '', plateNo: '' }
  dateRange.value = []
  statusFilter.value = ''
  loadData()
}

function viewDetail(row) {
  router.push(`/order/detail/${row.id}`)
}

// ---- Dispatch ----
const dispatchVisible = ref(false)
const dispatching = ref(false)
const dispatchOrder = ref(null)
const dispatchForm = ref({ vehicleId: null, driverId: null })
const vehicleOptions = ref([])
const driverOptions = ref([])

async function openDispatch(order) {
  dispatchOrder.value = order
  dispatchForm.value = { vehicleId: null, driverId: null }
  dispatchVisible.value = true
  // Load vehicle and driver options
  try {
    const [vRes, dRes] = await Promise.all([
      request.get('/resource/fleet/available').catch(() => ({ data: null })),
      request.get('/user/list', { params: { page: 1, size: 100 } }).catch(() => ({ data: {} }))
    ])
    const fleet = vRes.data || []
    const users = dRes.data?.records || dRes.data || []
    vehicleOptions.value = fleet.map(v => ({
      id: v.vehicleId,
      label: `${v.plateNo || '未知'} (${v.vehicleType || ''})${v.tankNo ? ' · 罐:' + v.tankNo : ''}`
    }))
    driverOptions.value = users.filter(u => u.roleId === 3).map(u => ({ id: u.id, label: `${u.realName || u.username} ${u.phone ? '· ' + u.phone : ''}` }))
  } catch { /* use defaults */ }
}

// ---- Internal dispatch ----
const internalVisible = ref(false)
const internalLoading = ref(false)
const internalForm = ref({ goodsType: '液氢', quantity: 100, startAddress: '', endAddress: '', budgetAmount: 0, vehicleId: null, driverUserId: null })

async function openInternalDispatch() {
  internalVisible.value = true
  // Load fleet and drivers
  try {
    const [vRes, dRes] = await Promise.all([
      request.get('/resource/fleet/available').catch(() => ({ data: null })),
      request.get('/user/list', { params: { page: 1, size: 100 } }).catch(() => ({ data: {} }))
    ])
    const fleet = vRes.data || []
    const users = dRes.data?.records || dRes.data || []
    vehicleOptions.value = fleet.map(v => ({
      id: v.vehicleId,
      label: `${v.plateNo || '未知'} (${v.vehicleType || ''})${v.tankNo ? ' · 罐:' + v.tankNo : ''}`
    }))
    driverOptions.value = users.filter(u => u.roleId === 3).map(u => ({ id: u.id, label: `${u.realName || u.username} ${u.phone ? '· ' + u.phone : ''}` }))
  } catch { /* use defaults */ }
}

async function submitInternal() {
  if (!internalForm.value.goodsType || !internalForm.value.startAddress || !internalForm.value.endAddress) {
    ElMessage.warning('请填写货物类型和地址'); return
  }
  if (!internalForm.value.vehicleId || !internalForm.value.driverUserId) {
    ElMessage.warning('请选择车辆和司机'); return
  }
  internalLoading.value = true
  try {
    await request.post('/market/internal/dispatch', internalForm.value)
    ElMessage.success('内部派发成功，订单已生成并指派运力')
    internalVisible.value = false
    loadData()
  } catch { ElMessage.error('派发失败') }
  internalLoading.value = false
}

async function submitDispatch() {
  if (!dispatchForm.value.vehicleId || !dispatchForm.value.driverId) {
    ElMessage.warning('请选择车辆和司机')
    return
  }
  dispatching.value = true
  try {
    await request.post('/order/dispatch', null, { params: {
      orderId: dispatchOrder.value.id,
      vehicleId: dispatchForm.value.vehicleId,
      driverUserId: dispatchForm.value.driverId
    }})
    ElMessage.success('派车成功')
    dispatchVisible.value = false
    loadData()
    fetchStatusCounts()
  } catch {
    ElMessage.error('派车失败')
  } finally { dispatching.value = false }
}

async function handleCancel(order) {
  try {
    await request.post(`/order/cancel/${order.id}`)
    ElMessage.success('订单已取消')
    loadData()
    fetchStatusCounts()
  } catch {
    ElMessage.error('取消失败')
  }
}

onMounted(async () => {
  await Promise.all([loadData(), fetchStatusCounts(), fetchPlateOptions()])
})
</script>

<script>
import { ElMessage } from 'element-plus'
</script>

<style scoped>
.order-page { padding: 0; }

.page-header { margin-bottom: 24px; }
.page-title {
  font-size: 22px; font-weight: 700; color: #fff;
  display: flex; align-items: center; gap: 10px; margin: 0;
}
.page-title .el-icon { color: #3b82f6; }
.page-desc { color: #64748b; font-size: 13px; margin-top: 6px; }

/* Stat cards */
.stat-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  padding: 16px;
  display: flex; align-items: center; gap: 12px;
  transition: all 0.2s ease;
  cursor: pointer;
  position: relative;
}
.stat-card:hover {
  border-color: rgba(59, 130, 246, 0.3);
  transform: translateY(-2px);
}
.stat-card.stat-active {
  border-color: rgba(59, 130, 246, 0.5);
  background: rgba(59, 130, 246, 0.08);
}
.stat-icon {
  width: 40px; height: 40px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.stat-body { flex: 1; }
.stat-label { font-size: 12px; color: #94a3b8; }
.stat-value {
  font-size: 24px; font-weight: 700; color: #fff;
  display: flex; align-items: center; gap: 6px;
}
.count-num { font-variant-numeric: tabular-nums; }
.active-dot {
  width: 8px; height: 8px; border-radius: 50%;
  background: #3b82f6;
  animation: pulse-dot 2s ease-in-out infinite;
}
@keyframes pulse-dot {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(1.3); }
}

/* Filter bar */
.filter-bar {
  display: flex; align-items: center; gap: 12px;
  padding: 16px 20px;
  background: rgba(15, 23, 42, 0.6);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  flex-wrap: wrap;
}

/* Glass card */
.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px;
}
.card-body { padding: 16px 20px; }
.header-actions { display: flex; align-items: center; gap: 10px; }
.mt-16 { margin-top: 16px; }

/* Order card grid */
.order-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 16px;
  min-height: 200px;
}

.order-card {
  background: rgba(30, 41, 59, 0.4);
  border: 1px solid rgba(51, 65, 85, 0.4);
  border-radius: 12px;
  padding: 16px 20px;
  cursor: pointer;
  transition: all 0.25s ease;
  position: relative;
  overflow: hidden;
}
.order-card::before {
  content: '';
  position: absolute;
  top: 0; left: 0;
  width: 3px; height: 100%;
  border-radius: 0 2px 2px 0;
  background: #3b82f6;
  opacity: 0;
  transition: opacity 0.25s;
}
.order-card:hover {
  border-color: rgba(59, 130, 246, 0.4);
  background: rgba(30, 41, 59, 0.7);
  transform: translateY(-2px);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.3);
}
.order-card:hover::before {
  opacity: 1;
}

/* Card top: order no + status */
.order-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.order-no {
  font-family: 'JetBrains Mono', 'SF Mono', 'Consolas', monospace;
  font-size: 14px;
  font-weight: 600;
  color: #60a5fa;
  letter-spacing: 0.5px;
}
.status-tag {
  font-weight: 500;
}
.status-pulse {
  animation: card-glow 2s ease-in-out infinite;
}
@keyframes card-glow {
  0%, 100% { box-shadow: 0 0 0 rgba(52, 211, 153, 0); }
  50% { box-shadow: 0 0 8px rgba(52, 211, 153, 0.2); }
}

/* Route visualization */
.order-route {
  display: flex;
  align-items: center;
  gap: 0;
  margin-bottom: 8px;
  padding: 0 4px;
}
.route-point {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
}
.route-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  border: 2px solid #3b82f6;
  background: transparent;
}
.route-point.end .route-dot {
  background: #3b82f6;
}
.route-label {
  font-size: 10px;
  color: #64748b;
}
.route-line {
  flex: 1;
  padding: 0 8px;
  display: flex;
  align-items: center;
}
.route-track {
  width: 100%;
  height: 2px;
  background: linear-gradient(90deg, #3b82f6 0%, rgba(59, 130, 246, 0.2) 100%);
  border-radius: 1px;
  position: relative;
}
.route-track::after {
  content: '';
  position: absolute;
  right: -2px;
  top: -3px;
  width: 0; height: 0;
  border-left: 6px solid rgba(59, 130, 246, 0.5);
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
}

.order-addresses {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}
.addr {
  font-size: 12px;
  color: #94a3b8;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 50%;
}

/* Bottom meta */
.order-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid rgba(51, 65, 85, 0.3);
}
.meta-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #cbd5e1;
}
.meta-item.no-driver {
  color: #64748b;
}
.meta-right {
  display: flex;
  align-items: center;
}
.goods-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
}
.goods-badge.liquid {
  background: rgba(59, 130, 246, 0.12);
  border: 1px solid rgba(59, 130, 246, 0.25);
  color: #60a5fa;
}
.goods-badge.gas {
  background: rgba(52, 211, 153, 0.12);
  border: 1px solid rgba(52, 211, 153, 0.25);
  color: #34d399;
}

.fee-value {
  font-family: 'JetBrains Mono', 'SF Mono', 'Consolas', monospace;
  font-weight: 700;
  font-size: 16px;
  color: #e2e8f0;
}

/* Time footer */
.order-time {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 10px;
  font-size: 11px;
  color: #64748b;
}

/* Empty state */
.empty-state {
  grid-column: 1 / -1;
  display: flex;
  justify-content: center;
  padding: 40px 0;
}

/* Pagination */
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
