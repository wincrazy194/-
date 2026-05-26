<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Tickets /></el-icon> 我的任务</h2>
      <el-button :icon="Refresh" @click="fetchData" :loading="loading">刷新</el-button>
    </div>

    <!-- Stats -->
    <el-row :gutter="16" class="mb-16">
      <el-col :span="6">
        <div class="stat-card" :class="{ active: activeFilter === 'pending' }" @click="activeFilter = activeFilter === 'pending' ? '' : 'pending'">
          <div class="stat-value pending">待执行<span class="active-dot" v-if="activeFilter === 'pending'"></span></div>
          <div class="stat-label">{{ stats.pending }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" :class="{ active: activeFilter === 'inProgress' }" @click="activeFilter = activeFilter === 'inProgress' ? '' : 'inProgress'">
          <div class="stat-value in-progress">执行中<span class="active-dot" v-if="activeFilter === 'inProgress'"></span></div>
          <div class="stat-label">{{ stats.inProgress }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" :class="{ active: activeFilter === 'completed' }" @click="activeFilter = activeFilter === 'completed' ? '' : 'completed'">
          <div class="stat-value completed">已完成<span class="active-dot" v-if="activeFilter === 'completed'"></span></div>
          <div class="stat-label">{{ stats.completed }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" :class="{ active: activeFilter === 'all' }" @click="activeFilter = activeFilter === 'all' ? '' : 'all'">
          <div class="stat-value all">全部<span class="active-dot" v-if="activeFilter === 'all'"></span></div>
          <div class="stat-label">{{ stats.total }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- Task card grid -->
    <div class="glass-card">
      <div class="card-header">
        <span>任务列表</span>
        <el-tag size="small" effect="plain">{{ filteredData.length }} 项</el-tag>
      </div>
      <div class="card-body">
        <el-empty v-if="!loading && filteredData.length === 0" description="暂无任务">
          <el-button type="primary" @click="$router.push('/market/hall')">去市场大厅接单</el-button>
        </el-empty>
        <div v-else class="task-grid" v-loading="loading">
          <div
            class="task-card"
            v-for="row in filteredData"
            :key="row.id"
            :class="'card-' + stateCardClass(row.stateMachine)"
            @click="viewDetail(row)"
          >
            <!-- Left accent border -->
            <div class="card-accent" :class="'accent-' + stateCardClass(row.stateMachine)"></div>

            <div class="task-card-header">
              <span class="task-no">{{ row.orderNo }}</span>
              <el-tag :type="stateType(row.stateMachine)" size="small" effect="dark">
                {{ stateLabel(row.stateMachine) }}
              </el-tag>
            </div>

            <!-- Route visualization -->
            <div class="task-route">
              <div class="route-point start">
                <span class="route-dot"></span>
                <span class="route-label">{{ shortAddr(row.startAddress) }}</span>
              </div>
              <div class="route-line">
                <div class="route-track"></div>
              </div>
              <div class="route-point end">
                <span class="route-dot"></span>
                <span class="route-label">{{ shortAddr(row.endAddress) }}</span>
              </div>
            </div>

            <div class="task-card-body">
              <div class="task-meta">
                <span class="goods-badge" :class="isLiquid(row.cargoDesc) ? 'liquid' : 'gas'">
                  {{ isLiquid(row.cargoDesc) ? '液氢' : '气氢' }}
                </span>
                <span class="task-cargo">{{ row.cargoDesc }}</span>
              </div>
            </div>

            <div class="task-card-footer">
              <div class="task-info">
                <span class="task-plate" v-if="row.plateNo">
                  <el-icon :size="13"><Van /></el-icon>
                  {{ row.plateNo }}
                </span>
                <span class="task-time">{{ formatTime(row.updateTime) }}</span>
              </div>
              <div class="task-actions" @click.stop>
                <el-button
                  v-if="canAct(row.stateMachine)"
                  type="primary"
                  size="small"
                  @click="handleAction(row)"
                >
                  {{ actionLabel(row.stateMachine) }}
                </el-button>
                <el-button size="small" @click="viewDetail(row)">详情</el-button>
              </div>
            </div>
          </div>
        </div>

        <div class="pagination-wrap" v-if="total > pageSize">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="total"
            layout="total, sizes, prev, pager, next"
            @current-change="fetchData"
            @size-change="fetchData"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, Tickets, Van } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()

const loading = ref(false)
const rawData = ref([])
const page = ref(1)
const pageSize = ref(12)
const total = ref(0)
const activeFilter = ref('')

const stateMap = {
  'CREATED': ['已创建', 'info'], 'DISPATCHED': ['已调度', ''], 'LOADING': ['装货中', 'warning'],
  'ON_WAY': ['运输中', ''], 'UNLOADING': ['卸货中', 'warning'], 'FINISHED': ['已完成', 'success'], 'CANCELLED': ['已取消', 'danger']
}

function stateType(s) { return stateMap[s]?.[1] || 'info' }
function stateLabel(s) { return stateMap[s]?.[0] || s || '未知' }
function stateCardClass(s) {
  const m = { 'CREATED': 'default', 'DISPATCHED': 'default', 'LOADING': 'loading', 'ON_WAY': 'onway', 'UNLOADING': 'unloading', 'FINISHED': 'done', 'CANCELLED': 'cancelled' }
  return m[s] || 'default'
}
function canAct(s) {
  return ['DISPATCHED', 'LOADING', 'ON_WAY', 'UNLOADING'].includes((s || '').trim().toUpperCase())
}
function actionLabel(s) {
  return s === 'DISPATCHED' ? '开始装货' : s === 'LOADING' ? '确认出发' : s === 'ON_WAY' ? '开始卸货' : '确认签收'
}
function formatTime(t) {
  if (!t) return '-'
  const d = new Date(t)
  return `${d.getMonth() + 1}/${d.getDate()} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}
function shortAddr(addr) {
  if (!addr) return '-'
  const m = addr.match(/([^\s]+?[市区县])/)
  return m ? m[1] : addr.slice(0, 8)
}
function isLiquid(desc) {
  return desc && (desc.includes('液氢') || desc.includes('液') || desc.includes('LNG'))
}

const stats = computed(() => {
  const data = rawData.value
  return {
    pending: data.filter(d => ['CREATED','DISPATCHED'].includes(d.stateMachine)).length,
    inProgress: data.filter(d => ['LOADING','ON_WAY','UNLOADING'].includes(d.stateMachine)).length,
    completed: data.filter(d => d.stateMachine === 'FINISHED').length,
    total: data.length
  }
})

const filteredData = computed(() => {
  if (!activeFilter.value) return rawData.value
  const filterMap = {
    pending: d => ['CREATED','DISPATCHED'].includes(d.stateMachine),
    inProgress: d => ['LOADING','ON_WAY','UNLOADING'].includes(d.stateMachine),
    completed: d => d.stateMachine === 'FINISHED',
    all: () => true
  }
  return rawData.value.filter(filterMap[activeFilter.value] || (() => true))
})

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/order/my-tasks', { params: { page: page.value, size: pageSize.value } })
    const data = res.data?.records || res.data || []
    if (Array.isArray(data) && data.length) {
      rawData.value = data
      total.value = res.data?.total || data.length
    } else if (!data.length) {
      /* mock */ rawData.value = [
        { id: 1, orderNo: 'HY-ORD-20260418-001', cargoDesc: '液氢 300kg，广州黄埔至深圳南山', plateNo: '京C00003', stateMachine: 'ON_WAY', startAddress: '广州市黄埔区', endAddress: '深圳市南山区', updateTime: '2026-04-18 09:30' },
        { id: 2, orderNo: 'HY-ORD-20260425-004', cargoDesc: '液氢 500kg，北京至天津定期配送', plateNo: '京A00001', stateMachine: 'LOADING', startAddress: '北京市朝阳区', endAddress: '天津市滨海新区', updateTime: '2026-04-25 08:00' },
        { id: 3, orderNo: 'HY-ORD-20260417-002', cargoDesc: '高压气氢 150kg，内部派发', plateNo: '京C00003', stateMachine: 'FINISHED', startAddress: '天津市滨海新区', endAddress: '河北省石家庄市', updateTime: '2026-04-17 18:00' },
      ]
      total.value = 3
    }
  } catch {
    /* mock */ rawData.value = [
      { id: 1, orderNo: 'HY-ORD-20260418-001', cargoDesc: '液氢 300kg，广州黄埔至深圳南山', plateNo: '京C00003', stateMachine: 'ON_WAY', startAddress: '广州市黄埔区', endAddress: '深圳市南山区', updateTime: '2026-04-18 09:30' },
      { id: 2, orderNo: 'HY-ORD-20260425-004', cargoDesc: '液氢 500kg，北京至天津定期配送', plateNo: '京A00001', stateMachine: 'LOADING', startAddress: '北京市朝阳区', endAddress: '天津市滨海新区', updateTime: '2026-04-25 08:00' },
      { id: 3, orderNo: 'HY-ORD-20260417-002', cargoDesc: '高压气氢 150kg，内部派发', plateNo: '京C00003', stateMachine: 'FINISHED', startAddress: '天津市滨海新区', endAddress: '河北省石家庄市', updateTime: '2026-04-17 18:00' },
    ]; total.value = 3
  } finally { loading.value = false }
}

function viewDetail(row) {
  router.push(`/order/detail/${row.id}`)
}

async function handleAction(row) {
  const currentStatus = (row.stateMachine || '').trim().toUpperCase()
  if (!canAct(currentStatus)) {
    ElMessage.warning(`订单已${stateLabel(row.stateMachine)}，不可再操作`)
    return
  }
  const location = '当前位置'
  const endpointMap = {
    'DISPATCHED': 'loading/confirm',
    'LOADING': 'depart/confirm',
    'ON_WAY': 'unloading/start',
    'UNLOADING': 'sign',
  }
  const endpoint = endpointMap[currentStatus]
  if (!endpoint) {
    ElMessage.warning('当前状态不可操作')
    return
  }
  const params = [`orderId=${row.id}`, `location=${encodeURIComponent(location)}`]
  if (endpoint === 'sign') {
    params.push(`signatureUrl=${encodeURIComponent('driver_signature_placeholder')}`)
  }
  try {
    await request.post(`/order/${endpoint}?${params.join('&')}`)
    ElMessage.success('操作成功')
    fetchData()
  } catch { /* interceptor */ }
}

onMounted(fetchData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #4ade80; }
.mb-16 { margin-bottom: 16px; }

/* Stat cards */
.stat-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; padding: 16px; text-align: center;
  cursor: pointer; transition: all 0.2s ease; position: relative;
}
.stat-card:hover { border-color: rgba(59, 130, 246, 0.3); transform: translateY(-2px); }
.stat-card.active { border-color: rgba(59, 130, 246, 0.5); background: rgba(59, 130, 246, 0.08); }
.stat-label { font-size: 24px; font-weight: 700; color: #fff; }
.stat-value { color: #94a3b8; font-size: 12px; margin-top: 4px; }
.stat-value.pending { color: #fff; }
.stat-value.in-progress { color: #fbbf24; }
.stat-value.completed { color: #4ade80; }
.stat-value.all { color: #94a3b8; }

.active-dot {
  display: inline-block; width: 6px; height: 6px; border-radius: 50%;
  background: #3b82f6; margin-left: 6px; vertical-align: middle;
  animation: pulse-dot 1.5s infinite;
}
@keyframes pulse-dot {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(1.3); }
}

/* Glass card */
.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
}
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px;
}
.card-body { padding: 20px; }

/* Task card grid */
.task-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 16px;
}

.task-card {
  background: rgba(30, 41, 59, 0.5);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 10px;
  padding: 16px;
  cursor: pointer; position: relative; overflow: hidden;
  transition: all 0.2s ease;
}
.task-card:hover { border-color: rgba(59, 130, 246, 0.4); transform: translateY(-2px); }

/* Left accent border */
.card-accent {
  position: absolute; top: 0; left: 0; width: 3px; height: 100%;
  opacity: 0; transition: opacity 0.25s;
}
.task-card:hover .card-accent { opacity: 1; }
.card-onway .card-accent { opacity: 1; }
.accent-loading { background: #fbbf24; }
.accent-onway { background: #34d399; }
.accent-unloading { background: #fb923c; }
.accent-done { background: #3b82f6; }
.accent-cancelled { background: #64748b; }
.accent-default { background: #475569; }

/* ON_WAY glow */
.card-onway {
  animation: card-glow 2s ease-in-out infinite;
  border-color: rgba(52, 211, 153, 0.3);
}
@keyframes card-glow {
  0%, 100% { box-shadow: 0 0 0 rgba(52, 211, 153, 0); }
  50% { box-shadow: 0 0 12px rgba(52, 211, 153, 0.15); }
}

.task-card-header {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px;
}
.task-no {
  font-family: 'JetBrains Mono', monospace;
  font-size: 13px; font-weight: 600; color: #e2e8f0;
}

/* Route visualization */
.task-route {
  display: flex; align-items: center; gap: 0; margin-bottom: 14px;
}
.route-point { display: flex; flex-direction: column; align-items: center; gap: 3px; }
.route-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.route-point.start .route-dot {
  border: 2px solid #34d399; background: transparent;
}
.route-point.end .route-dot { background: #f87171; }
.route-label { font-size: 10px; color: #64748b; white-space: nowrap; max-width: 70px; overflow: hidden; text-overflow: ellipsis; }
.route-line { flex: 1; padding: 0 8px; }
.route-track {
  height: 2px;
  background: linear-gradient(90deg, #34d399 0%, rgba(59, 130, 246, 0.3) 50%, #f87171 100%);
  position: relative;
}
.route-track::after {
  content: ''; position: absolute; right: -3px; top: -3px;
  width: 0; height: 0;
  border-left: 6px solid #f87171;
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
}

.task-card-body { margin-bottom: 12px; }
.task-meta { display: flex; align-items: center; gap: 10px; }
.task-cargo { font-size: 13px; color: #94a3b8; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* Goods badge */
.goods-badge {
  padding: 2px 8px; border-radius: 4px; font-size: 11px; font-weight: 600; flex-shrink: 0;
}
.goods-badge.liquid {
  background: rgba(59, 130, 246, 0.12); border: 1px solid rgba(59, 130, 246, 0.25); color: #60a5fa;
}
.goods-badge.gas {
  background: rgba(52, 211, 153, 0.12); border: 1px solid rgba(52, 211, 153, 0.25); color: #34d399;
}

.task-card-footer {
  display: flex; justify-content: space-between; align-items: center;
  border-top: 1px solid rgba(51, 65, 85, 0.4); padding-top: 10px;
}
.task-info { display: flex; flex-direction: column; gap: 4px; }
.task-plate {
  font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #94a3b8;
  display: flex; align-items: center; gap: 4px;
}
.task-time { font-size: 11px; color: #64748b; }
.task-actions { display: flex; gap: 6px; }

.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 20px; }
</style>
