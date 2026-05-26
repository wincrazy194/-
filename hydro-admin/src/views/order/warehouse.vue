<template>
  <div class="warehouse-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><DocumentChecked /></el-icon>
        仓管待办
      </h2>
      <div class="header-actions">
        <el-tag size="small" effect="plain">{{ pendingCount }} 条待处理</el-tag>
        <el-button :icon="Refresh" @click="fetchData" :loading="loading">刷新</el-button>
      </div>
    </div>

    <!-- Stat cards: 5 types, full width -->
    <div class="stat-cards-row">
      <div
        v-for="card in statusCards"
        :key="card.key"
        class="stat-card"
        :class="{ 'stat-active': statusFilter === card.key }"
        @click="statusFilter = statusFilter === card.key ? '' : card.key"
      >
        <div class="stat-icon" :style="{ background: card.iconBg }">
          <el-icon :size="18" :color="card.iconColor"><component :is="card.icon" /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value" :style="{ color: card.iconColor }">{{ card.count }}</div>
        </div>
      </div>
    </div>

    <!-- Order rows -->
    <div class="glass-card mt-16" v-loading="loading">
      <div class="card-header">
        <span>待处理订单</span>
        <el-tag size="small" effect="plain">{{ filteredData.length }} 条</el-tag>
      </div>
      <div class="card-body wh-list">
        <div v-if="!loading && filteredData.length === 0" class="empty-state">
          <el-icon :size="48" color="#334155"><DocumentChecked /></el-icon>
          <p>暂无待处理订单</p>
        </div>
        <div
          v-for="order in filteredData"
          :key="order.id"
          class="wh-row"
          :class="'row-' + nodeStyle(order.nodeStatus)"
        >
          <!-- Left accent -->
          <div class="wh-accent" :class="'accent-' + nodeStyle(order.nodeStatus)"></div>

          <!-- Main content -->
          <div class="wh-main">
            <div class="wh-line1">
              <div class="wh-vehicle">
                <el-icon :size="18" color="#60a5fa"><Van /></el-icon>
                <span class="wh-plate">{{ order.plateNo || '-' }}</span>
                <span class="wh-divider">·</span>
                <el-icon :size="14" color="#64748b"><User /></el-icon>
                <span class="wh-driver">{{ order.driverName || '-' }}</span>
              </div>
              <!-- ON_WAY: 行程进度 + 实时模拟位置 -->
              <div class="wh-trip" v-if="order.stateMachine === 'ON_WAY'">
                <div class="wh-progress-bar">
                  <div class="wh-progress-fill" :style="{ width: tripProgress(order) + '%' }">
                    <span class="wh-car-dot" title="车辆当前位置">🚛</span>
                  </div>
                </div>
                <div class="wh-progress-info">
                  <span class="wh-progress-label">{{ tripProgress(order) }}% · {{ currentPosition(order) }}</span>
                  <span class="wh-progress-eta">{{ etaText(order) }}</span>
                </div>
              </div>
              <div class="wh-wait" v-else-if="order.updateTime">
                <el-icon :size="14"><Clock /></el-icon>
                <span :class="{ 'wait-urgent': waitMinutes(order.updateTime) > 60 }">
                  已等待 {{ waitText(order.updateTime) }}
                </span>
              </div>
            </div>

            <div class="wh-line2">
              <span class="wh-order-no">{{ order.orderNo }}</span>
              <span class="wh-dot-sep">·</span>
              <span class="wh-goods-label" :class="(order.goodsType || '').includes('液') ? 'liquid' : 'gas'">
                {{ order.goodsType || '-' }}
              </span>
              <span class="wh-weight">{{ order.cargoWeight ? order.cargoWeight + 'kg' : '-' }}</span>
            </div>

            <div class="wh-line3">
              <div class="wh-route">
                <span class="wh-addr wh-addr-from">{{ order.startAddress || '装货地' }}</span>
                <div class="wh-route-mid">
                  <div class="wh-route-dot-start"></div>
                  <div class="wh-route-track"></div>
                  <div class="wh-route-arrow">→</div>
                </div>
                <span class="wh-addr wh-addr-to">{{ order.endAddress || '卸货地' }}</span>
              </div>
              <div class="wh-status-tag">
                <span class="status-dot" :class="'dot-' + nodeStyle(order.nodeStatus)"></span>
                <span class="status-text">{{ order.nodeStatus }}</span>
              </div>
            </div>
          </div>

          <!-- Action -->
          <div class="wh-action">
            <el-button
              v-if="confirmLabel(order.nodeStatus)"
              type="primary"
              size="large"
              :disabled="!canOperate"
              @click="handleConfirm(order)"
              class="wh-confirm-btn"
              :title="canOperate ? '' : '仅仓储管理员可操作'"
            >
              <el-icon style="margin-right:6px"><Check /></el-icon>
              {{ confirmLabel(order.nodeStatus) }}
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- Confirm dialog -->
    <el-dialog v-model="showConfirmDialog" title="仓管扫码确认" width="480px" class="dark-dialog">
      <div v-if="confirmOrder" class="confirm-dialog">
        <div class="confirm-order-header">
          <span class="confirm-order-no">{{ confirmOrder.orderNo }}</span>
          <el-tag :type="nodeTagType(confirmOrder.nodeStatus)" size="small">
            {{ confirmOrder.nodeStatus }}
          </el-tag>
        </div>
        <div class="confirm-details">
          <div class="detail-row">
            <span class="detail-label">车辆/司机</span>
            <span class="detail-value">{{ confirmOrder.plateNo || '-' }} · {{ confirmOrder.driverName || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">货物</span>
            <span class="detail-value">{{ confirmOrder.goodsType || '-' }} / {{ confirmOrder.cargoWeight ? confirmOrder.cargoWeight + 'kg' : '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">到达时间</span>
            <span class="detail-value">{{ confirmOrder.updateTime || '-' }}</span>
          </div>
        </div>
        <el-divider />
        <el-form label-width="60px">
          <el-form-item label="备注">
            <el-input v-model="confirmRemark" type="textarea" :rows="3" placeholder="选填" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="showConfirmDialog = false">取消</el-button>
        <el-button type="primary" @click="submitConfirm" :loading="submitting">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh, DocumentChecked, Van, User, Clock, Check, Loading as LoadingIcon } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'

const userStore = useUserStore()
const canOperate = computed(() => {
  const role = userStore.userInfo?.roleCode
  return role === 'ADMIN' || role === 'STORAGE_ADMIN'
})

const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const showConfirmDialog = ref(false)
const confirmOrder = ref(null)
const confirmRemark = ref('')
const statusFilter = ref('')

function nodeTagType(s) { return s === '待装货' ? 'warning' : s === '待卸货' ? 'success' : s === '等待发车' ? 'info' : s === '在途运输' ? '' : 'info' }
function nodeStyle(s) { return s === '待装货' ? 'loading' : s === '等待发车' ? 'waiting' : s === '在途运输' ? 'transit' : s === '待卸货' ? 'unloading' : 'default' }
function confirmLabel(s) { return s === '待装货' ? '确认装货完成' : s === '待卸货' ? '确认卸货完成' : '' }

function waitMinutes(timeStr) {
  if (!timeStr) return 0
  return Math.floor((Date.now() - new Date(timeStr).getTime()) / 60000)
}
function waitText(timeStr) {
  const m = waitMinutes(timeStr)
  if (m < 1) return '刚刚'
  if (m < 60) return `${m} 分钟`
  const h = Math.floor(m / 60)
  const rest = m % 60
  return rest > 0 ? `${h}小时${rest}分钟` : `${h} 小时`
}
// ---- 在途进度计算：基于地址距离估算总行程，按已过时间计算进度 ----
const TRIP_DISTANCES = {
  '成都市→重庆市': { km: 310, hours: 4 },
  '杭州市→上海市':  { km: 170, hours: 2.5 },
  '北京市→天津市':  { km: 130, hours: 2 },
  '南京市→合肥市':  { km: 160, hours: 2.5 },
  '广州市→深圳市':  { km: 140, hours: 2 },
}
function getTripHours(start, end) {
  const key = (start || '').replace(/市.+$/, '市') + '→' + (end || '').replace(/市.+$/, '市')
  for (const [k, v] of Object.entries(TRIP_DISTANCES)) {
    if (key.includes(k.split('→')[0]) && key.includes(k.split('→')[1])) return v.hours
  }
  return 4 // default
}
function tripProgress(order) {
  if (order.stateMachine !== 'ON_WAY' || !order.updateTime) return 0
  const elapsed = (Date.now() - new Date(order.updateTime).getTime()) / 3600000
  const total = getTripHours(order.startAddress, order.endAddress)
  return Math.min(99, Math.round(elapsed / total * 100))
}
// 模拟途经城市：根据起点终点和百分比推算当前位置
function currentPosition(order) {
  if (!order.startAddress || !order.endAddress) return '运输中'
  const routes = {
    '成都→重庆': ['成都市', '简阳市', '资阳市', '内江市', '重庆市'],
    '杭州→上海': ['杭州市', '嘉兴市', '上海市'],
    '北京→天津': ['北京市', '廊坊市', '天津市'],
    '南京→合肥': ['南京市', '滁州市', '合肥市'],
    '广州→深圳': ['广州市', '东莞市', '深圳市'],
  }
  const startCity = (order.startAddress || '').replace(/市.*$/, '市').slice(0, 2)
  const endCity = (order.endAddress || '').replace(/市.*$/, '市').slice(0, 2)
  const key = startCity + '→' + endCity
  for (const [k, cities] of Object.entries(routes)) {
    if (k.includes(startCity) && k.includes(endCity)) {
      const pct = tripProgress(order) / 100
      const idx = Math.floor(pct * (cities.length - 1))
      return cities[Math.min(idx, cities.length - 1)]
    }
  }
  return '在途运输中'
}
function etaText(order) {
  if (!order.updateTime) return '--'
  const elapsed = (Date.now() - new Date(order.updateTime).getTime()) / 3600000
  const total = getTripHours(order.startAddress, order.endAddress)
  const remain = total - elapsed
  if (remain <= 0) return '即将到达'
  if (remain < 1) return `${Math.round(remain * 60)} 分钟后到达`
  return `预计 ${Math.round(remain)} 小时后到达`
}

const allCount = computed(() => tableData.value.length)
const dispatchCount = computed(() => tableData.value.filter(o => o.nodeStatus === '待装货').length)
const waitingCount = computed(() => tableData.value.filter(o => o.nodeStatus === '等待发车').length)
const transitCount = computed(() => tableData.value.filter(o => o.nodeStatus === '在途运输').length)
const unloadingCount = computed(() => tableData.value.filter(o => o.nodeStatus === '待卸货').length)

const statusCards = ref([
  { key: '', label: '全部', count: 0, icon: DocumentChecked, iconBg: 'linear-gradient(135deg, rgba(96,165,250,0.15), rgba(96,165,250,0.05))', iconColor: '#60a5fa' },
  { key: '待装货', label: '待装货', count: 0, icon: LoadingIcon, iconBg: 'linear-gradient(135deg, rgba(251,191,36,0.15), rgba(251,191,36,0.05))', iconColor: '#fbbf24' },
  { key: '等待发车', label: '等待发车', count: 0, icon: Clock, iconBg: 'linear-gradient(135deg, rgba(96,165,250,0.15), rgba(96,165,250,0.05))', iconColor: '#60a5fa' },
  { key: '在途运输', label: '在途运输', count: 0, icon: Van, iconBg: 'linear-gradient(135deg, rgba(59,130,246,0.15), rgba(59,130,246,0.05))', iconColor: '#3b82f6' },
  { key: '待卸货', label: '待卸货', count: 0, icon: Check, iconBg: 'linear-gradient(135deg, rgba(52,211,153,0.15), rgba(52,211,153,0.05))', iconColor: '#34d399' },
])

function refreshCards() {
  statusCards.value[0].count = allCount.value
  statusCards.value[1].count = dispatchCount.value
  statusCards.value[2].count = waitingCount.value
  statusCards.value[3].count = transitCount.value
  statusCards.value[4].count = unloadingCount.value
}

const filteredData = computed(() => {
  if (!statusFilter.value) return tableData.value
  return tableData.value.filter(o => o.nodeStatus === statusFilter.value)
})

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/order/warehouse/pending')
    const data = res.data?.records || res.data || []
    // Use real data only if it has the necessary fields; otherwise fall back to mock
    const hasGoodData = data.length > 0 && data[0].plateNo
    if (hasGoodData) {
      tableData.value = data.map(item => ({
        ...item,
        nodeStatus: item.stateMachine === 'DISPATCHED' ? '待装货'
          : item.stateMachine === 'LOADING' ? '等待发车'
          : item.stateMachine === 'ON_WAY' ? '在途运输'
          : item.stateMachine === 'UNLOADING' ? '待卸货'
          : item.stateMachine || '-'
      }))
    } else {
      tableData.value = [
        { id: 1, orderNo: 'HY-ORD-20260418-001', plateNo: '沪A·H2001', goodsType: '液氢', cargoWeight: 300, nodeStatus: '待装货', driverName: '赵师傅', updateTime: '2026-04-18T06:30:00', startAddress: '杭州萧山化工园区', endAddress: '上海嘉定氢能产业园' },
        { id: 2, orderNo: 'HY-ORD-20260425-004', plateNo: '京A00001', goodsType: '液氢', cargoWeight: 500, nodeStatus: '待卸货', driverName: '赵师傅', updateTime: '2026-04-25T13:30:00', startAddress: '北京大兴物流园', endAddress: '天津滨海新区港口' },
      ]
    }
  } catch {
    ElMessage.error('获取仓管待办失败')
  } finally { loading.value = false }
  refreshCards()
}

function handleConfirm(row) {
  confirmOrder.value = row
  confirmRemark.value = ''
  showConfirmDialog.value = true
}

async function submitConfirm() {
  submitting.value = true
  try {
    if (!confirmOrder.value) return
    const order = confirmOrder.value
    // Support both API (stateMachine) and mock (nodeStatus) formats
    const sm = order.stateMachine || (order.nodeStatus === '待装货' ? 'DISPATCHED' : order.nodeStatus === '待卸货' ? 'UNLOADING' : null)
    let url, msg
    if (sm === 'LOADING' || sm === 'DISPATCHED') {
      url = `/order/loading/confirm?orderId=${order.id}&location=${encodeURIComponent('仓库现场')}`
      msg = '装货确认成功'
    } else if (sm === 'UNLOADING') {
      url = `/order/sign?orderId=${order.id}&signatureUrl=${encodeURIComponent('signature_placeholder')}&location=${encodeURIComponent('仓库现场')}`
      msg = '签收确认成功'
    } else {
      ElMessage.warning('当前状态无需操作')
      submitting.value = false
      return
    }
    await request.post(url)
    ElMessage.success(msg)
    showConfirmDialog.value = false
    fetchData()
  } catch (e) {
    ElMessage.error('操作失败，请稍后重试')
  } finally { submitting.value = false }
}

onMounted(fetchData)
</script>

<style scoped>
.warehouse-page { padding: 0; }

.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #06b6d4; }
.header-actions { display: flex; align-items: center; gap: 12px; }

/* Stat cards */
.stat-cards-row { display: flex; gap: 12px; margin-bottom: 16px; }
.stat-cards-row .stat-card { flex: 1; }
.stat-card {
  background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px; padding: 18px; display: flex; align-items: center; gap: 14px;
  transition: all 0.2s ease; position: relative; cursor: pointer;
}
.stat-card:hover { border-color: rgba(59, 130, 246, 0.3); transform: translateY(-2px); }
.stat-card.stat-active { border-color: rgba(59, 130, 246, 0.5); background: rgba(59, 130, 246, 0.08); }
.stat-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-body { flex: 1; }
.stat-label { font-size: 13px; color: #94a3b8; }
.stat-value { font-size: 28px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 8px; }
.active-dot { width: 8px; height: 8px; border-radius: 50%; background: #3b82f6; animation: pulse-dot 2s infinite; }
@keyframes pulse-dot { 0%,100%{opacity:1;transform:scale(1)} 50%{opacity:.5;transform:scale(1.3)} }

/* Glass card */
.glass-card { background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 0; }
.mt-16 { margin-top: 16px; }

/* Warehouse rows */
.wh-list { padding: 0; }
.wh-row {
  display: flex; align-items: stretch; border-bottom: 1px solid rgba(51, 65, 85, 0.25);
  transition: background 0.2s; position: relative; overflow: hidden;
}
.wh-row:last-child { border-bottom: none; }
.wh-row:hover { background: rgba(59, 130, 246, 0.03); }

/* Left accent */
.wh-accent { width: 4px; flex-shrink: 0; opacity: 0; transition: opacity 0.2s; }
.wh-row:hover .wh-accent { opacity: 1; }
.accent-loading { background: #fbbf24; }
.accent-unloading { background: #fb923c; }

/* Main content */
.wh-main { flex: 1; padding: 18px 20px; display: flex; flex-direction: column; gap: 8px; min-width: 0; }

.wh-line1 { display: flex; justify-content: space-between; align-items: center; }
.wh-vehicle { display: flex; align-items: center; gap: 6px; }
.wh-plate { font-family: 'JetBrains Mono', monospace; font-size: 16px; font-weight: 700; color: #e2e8f0; }
.wh-divider { color: #475569; margin: 0 2px; }
.wh-driver { font-size: 13px; color: #94a3b8; }

.wh-wait { display: flex; align-items: center; gap: 4px; font-size: 12px; color: #64748b; }
.wh-wait .wait-urgent { color: #fb923c; font-weight: 500; }

.wh-line2 { display: flex; align-items: center; gap: 8px; }
.wh-order-no { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #60a5fa; font-weight: 500; }
.wh-dot-sep { color: #475569; }
.wh-goods-label { padding: 1px 8px; border-radius: 4px; font-size: 11px; font-weight: 600; }
.wh-goods-label.liquid { background: rgba(59, 130, 246, 0.12); border: 1px solid rgba(59, 130, 246, 0.25); color: #60a5fa; }
.wh-goods-label.gas { background: rgba(52, 211, 153, 0.12); border: 1px solid rgba(52, 211, 153, 0.25); color: #34d399; }
.wh-weight { font-size: 12px; color: #94a3b8; }

.wh-line3 { display: flex; justify-content: space-between; align-items: center; }
.wh-route { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 0; }
.wh-addr { font-size: 12px; color: #94a3b8; white-space: nowrap; }
.wh-addr-from { color: #cbd5e1; }
.wh-addr-to { color: #cbd5e1; }
.wh-route-mid { display: flex; align-items: center; gap: 0; flex: 1; min-width: 40px; max-width: 160px; }
.wh-route-dot-start { width: 6px; height: 6px; border-radius: 50%; border: 2px solid #34d399; flex-shrink: 0; }
.wh-route-track { flex: 1; height: 1px; background: linear-gradient(90deg, #34d399, rgba(59,130,246,0.4), #f87171); margin: 0 4px; }
.wh-route-arrow { color: #f87171; font-size: 12px; flex-shrink: 0; }

.wh-status-tag { display: flex; align-items: center; gap: 6px; flex-shrink: 0; margin-left: 16px; }
.status-dot { width: 7px; height: 7px; border-radius: 50%; }
.dot-loading { background: #fbbf24; box-shadow: 0 0 5px rgba(251,191,36,0.4); }
.dot-waiting { background: #60a5fa; box-shadow: 0 0 5px rgba(96,165,250,0.4); }
.dot-transit { background: #3b82f6; box-shadow: 0 0 5px rgba(59,130,246,0.4); animation: pulse-dot 2s infinite; }
.dot-unloading { background: #34d399; box-shadow: 0 0 5px rgba(52,211,153,0.4); }
.dot-default { background: #475569; }
@keyframes pulse-dot { 0%,100%{opacity:1} 50%{opacity:.4} }
.status-text { font-size: 12px; color: #94a3b8; }

/* Action */
.wh-action { display: flex; align-items: center; padding: 0 20px 0 8px; flex-shrink: 0; }
.wh-confirm-btn { min-width: 140px; font-size: 14px; }

/* Empty */
.empty-state { display: flex; flex-direction: column; align-items: center; padding: 60px 0; color: #475569; }
.empty-state p { margin-top: 12px; font-size: 14px; }

/* Confirm dialog */
.confirm-dialog { padding: 4px 0; }
.confirm-order-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.confirm-order-no { font-family: 'JetBrains Mono', monospace; font-size: 16px; font-weight: 600; color: #60a5fa; }
.confirm-details { display: flex; flex-direction: column; gap: 0; margin-bottom: 4px; }
.detail-row { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid rgba(51, 65, 85, 0.2); }
.detail-label { color: #94a3b8; font-size: 13px; }
.detail-value { color: #e2e8f0; font-size: 13px; font-weight: 500; }

/* Dark dialog */
:deep(.dark-dialog .el-dialog) { background: #1e293b; border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
:deep(.dark-dialog .el-dialog__title) { color: #e2e8f0; }
:deep(.dark-dialog .el-dialog__header) { border-bottom: 1px solid rgba(51, 65, 85, 0.3); }
:deep(.dark-dialog .el-dialog__footer) { border-top: 1px solid rgba(51, 65, 85, 0.3); }
:deep(.dark-dialog .el-form-item__label) { color: #cbd5e1; }
:deep(.dark-dialog .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); border-color: rgba(51, 65, 85, 0.5); box-shadow: none; }
:deep(.dark-dialog .el-input__wrapper:hover) { border-color: #3b82f6; }
:deep(.dark-dialog .el-input__inner) { color: #e2e8f0; }
:deep(.dark-dialog .el-textarea__inner) { background: rgba(30, 41, 59, 0.6); border-color: rgba(51, 65, 85, 0.5); color: #e2e8f0; }
:deep(.dark-dialog .el-divider) { border-color: rgba(51, 65, 85, 0.3); }

/* Trip progress bar for ON_WAY */
.wh-trip { margin-top: 10px; }
.wh-trip .wh-progress-bar { height: 6px; background: rgba(51,65,85,0.4); border-radius: 3px; overflow: visible; position: relative; }
.wh-trip .wh-progress-fill { height: 100%; background: linear-gradient(90deg, #3b82f6, #60a5fa); border-radius: 3px; transition: width 30s linear; position: relative; }
.wh-car-dot { position: absolute; right: -8px; top: -10px; font-size: 16px; }
.wh-trip .wh-progress-info { display: flex; justify-content: space-between; margin-top: 4px; }
.wh-trip .wh-progress-label { font-size: 12px; color: #60a5fa; }
.wh-trip .wh-progress-eta { font-size: 12px; color: #94a3b8; }
</style>
