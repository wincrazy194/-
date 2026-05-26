<template>
  <div class="detail-page">
    <div class="page-header">
      <div class="header-left">
        <el-button @click="$router.back()" class="btn-back"><el-icon><ArrowLeft /></el-icon> 返回</el-button>
        <span class="order-no-big">{{ order?.orderNo || '加载中...' }}</span>
      </div>
      <el-tag
        :type="stateTypeMap[order?.stateMachine] || 'info'"
        size="large"
        effect="dark"
        class="header-status-tag"
      >
        <span v-if="order?.stateMachine === 'ON_WAY'" class="pulse-dot"></span>
        {{ stateLabel(order?.stateMachine) }}
      </el-tag>
    </div>

    <!-- Action bar -->
    <div class="action-bar glass-card mb-16 sticky-footer" v-if="order && order.stateMachine">
      <div class="action-bar-inner">
        <span class="action-hint">{{ actionHint(order.stateMachine) }}</span>
        <div class="action-btns">
          <el-button v-if="order.stateMachine === 'CREATED'" type="primary" @click="openDispatch">派车调度</el-button>
          <el-button v-if="order.stateMachine === 'CREATED' || order.stateMachine === 'DISPATCHED'" type="danger" @click="handleCancel">取消订单</el-button>
          <el-button v-if="order.stateMachine === 'ON_WAY'" type="warning" @click="openRoutePlan">路径规划</el-button>
          <el-button v-if="order.stateMachine === 'FINISHED'" type="primary" @click="downloadContract">电子合同</el-button>
          <el-button v-if="order.stateMachine === 'FINISHED'" type="success" @click="downloadReceipt">电子回单</el-button>
        </div>
      </div>
    </div>

    <!-- Dispatch dialog -->
    <el-dialog v-model="dispatchVisible" title="派车调度" width="480px" class="dark-dialog">
      <el-form label-width="100px">
        <el-form-item label="订单"><el-input :value="order?.orderNo" disabled /></el-form-item>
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

    <!-- Order steps -->
    <div class="glass-card mb-16">
      <div class="card-body">
        <el-steps :active="currentStepIndex" align-center finish-status="success" simple class="order-steps">
          <el-step
            v-for="(s, i) in stepList"
            :key="i"
            :status="getStepStatus(i)"
            :title="s.title"
          >
            <template #icon>
              <el-icon :size="18"><component :is="s.icon" /></el-icon>
            </template>
          </el-step>
        </el-steps>
      </div>
    </div>

    <!-- Info cards row -->
    <el-row :gutter="16" class="mb-16">
      <el-col :span="12">
        <div class="info-card">
          <div class="info-card-header"><el-icon :size="16" color="#60a5fa"><Location /></el-icon> 路线信息</div>
          <div class="info-card-body">
            <div class="info-row info-row-clickable" @click="focusMap('start')">
              <span class="info-label">提货地</span>
              <span class="info-value click-link">{{ order?.startAddress || '-' }} <el-icon :size="12"><TopRight /></el-icon></span>
            </div>
            <div class="info-row info-row-clickable" @click="focusMap('end')">
              <span class="info-label">卸货地</span>
              <span class="info-value click-link">{{ order?.endAddress || '-' }} <el-icon :size="12"><TopRight /></el-icon></span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="info-card">
          <div class="info-card-header"><el-icon :size="16" color="#34d399"><Box /></el-icon> 货物信息</div>
          <div class="info-card-body">
            <div class="info-row">
              <span class="info-label">类型</span>
              <span class="info-value">
                <span class="goods-badge" :class="order?.goodsType === '液氢' ? 'liquid' : 'gas'">
                  {{ order?.goodsType || '-' }}
                </span>
              </span>
            </div>
            <div class="info-row">
              <span class="info-label">重量</span>
              <span class="info-value">{{ order?.cargoWeight ? order.cargoWeight + ' kg' : '-' }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">描述</span>
              <span class="info-value">{{ order?.cargoDesc || '-' }}</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mb-16">
      <el-col :span="8">
        <div class="info-card">
          <div class="info-card-header"><el-icon :size="16" color="#f59e0b"><Van /></el-icon> 运输信息</div>
          <div class="info-card-body">
            <div class="info-row">
              <span class="info-label">驾驶员</span>
              <span class="info-value">{{ order?.driverName || '-' }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">车牌号</span>
              <span class="info-value">{{ order?.plateNo || '-' }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">运费</span>
              <span class="info-value fee-value">{{ order?.totalFee ? '¥' + order.totalFee : '-' }}</span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="info-card">
          <div class="info-card-header"><el-icon :size="16" color="#8b5cf6"><Clock /></el-icon> 时间信息</div>
          <div class="info-card-body">
            <div class="info-row">
              <span class="info-label">创建时间</span>
              <span class="info-value time-value">{{ formatTime(order?.createTime) }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">更新时间</span>
              <span class="info-value time-value">{{ formatTime(order?.updateTime) }}</span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="info-card">
          <div class="info-card-header"><el-icon :size="16" color="#06b6d4"><Document /></el-icon> 订单标识</div>
          <div class="info-card-body">
            <div class="info-row">
              <span class="info-label">订单号</span>
              <span class="info-value mono-value">{{ order?.orderNo || '-' }}</span>
            </div>
            <div class="info-row">
              <span class="info-label">状态</span>
              <span class="info-value">
                <el-tag :type="stateTypeMap[order?.stateMachine] || 'info'" size="small">
                  {{ stateLabel(order?.stateMachine) }}
                </el-tag>
              </span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Map -->
    <div v-if="order && (order.startAddress || order.endAddress)" class="glass-card mb-16">
      <div class="card-header">
        <span><el-icon :size="14" color="#60a5fa" style="margin-right:6px"><Location /></el-icon> 运输路线</span>
      </div>
      <div class="card-body" style="position:relative">
        <div v-if="!mapReady" class="map-loading-overlay">
          <el-icon :size="24" color="#64748b"><LoadingIcon /></el-icon>
          <span>地图加载中...</span>
        </div>
        <div id="order-map" class="route-map"></div>
      </div>
    </div>

    <!-- Timeline -->
    <div class="glass-card mb-16">
      <div class="card-header">
        <span><el-icon :size="14" color="#8b5cf6" style="margin-right:6px"><Clock /></el-icon> 状态时间轴</span>
      </div>
      <div class="card-body">
        <div v-if="nodeLogs && nodeLogs.length > 0" class="timeline-wrap">
          <div
            v-for="(log, idx) in nodeLogs"
            :key="log.id"
            class="tl-item"
          >
            <div class="tl-time">
              <span>{{ formatTime(log.createTime) }}</span>
            </div>
            <div class="tl-center">
              <div class="tl-dot" :class="'tl-' + nodeTypeClass(log.nodeType)"></div>
              <div v-if="idx < nodeLogs.length - 1" class="tl-line"></div>
            </div>
            <div class="tl-content">
              <div class="tl-top">
                <span class="tl-title">{{ stateLabel(log.nodeType) }}</span>
                <el-tag :type="nodeElType(log.nodeType)" size="small">{{ stateLabel(log.nodeType) }}</el-tag>
              </div>
              <div v-if="log.locationLngLat" class="tl-location">
                <el-icon :size="12" color="#60a5fa"><Location /></el-icon>
                <span>{{ log.locationLngLat }}</span>
              </div>
              <img v-if="log.snapshotImgs" :src="log.snapshotImgs" class="snapshot-thumb" @error="e => e.target.style.display='none'" />
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无状态记录" :image-size="100" />
      </div>
    </div>

    <el-empty v-if="!order && !loading" description="订单不存在" :image-size="140" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, Location, Box, Van, Clock, Document, TopRight,
  DocumentChecked, Van as VanIcon, Loading as LoadingIcon,
  CircleCheckFilled, CircleCloseFilled
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const order = ref(null)
const nodeLogs = ref([])
let map = null
let initComplete = false
let initCancelled = false
const mapReady = ref(false)

function waitForInit(maxMs = 10000) {
  if (initComplete) return Promise.resolve()
  const start = Date.now()
  return new Promise(resolve => {
    const check = () => {
      if (initComplete || initCancelled) { resolve(); return }
      if (Date.now() - start > maxMs) { resolve(); return }
      setTimeout(check, 50)
    }
    check()
  })
}

// Order state machine steps
const stepList = [
  { key: 'CREATED', title: '已创建', icon: DocumentChecked },
  { key: 'DISPATCHED', title: '已派车', icon: VanIcon },
  { key: 'LOADING', title: '装货中', icon: LoadingIcon },
  { key: 'ON_WAY', title: '运输中', icon: Van },
  { key: 'UNLOADING', title: '卸货中', icon: Location },
  { key: 'FINISHED', title: '已完成', icon: CircleCheckFilled },
]

const stateStepOrder = ['CREATED', 'DISPATCHED', 'LOADING', 'ON_WAY', 'UNLOADING', 'FINISHED', 'CANCELLED']

const currentStepIndex = computed(() => {
  if (!order.value) return 0
  const idx = stateStepOrder.indexOf(order.value.stateMachine)
  return idx >= 0 ? idx : 0
})

function getStepStatus(i) {
  const orderIdx = currentStepIndex.value
  if (i < orderIdx) return 'success'
  if (i === orderIdx) return 'process'
  return 'wait'
}

const stateMap = {
  'CREATED': '已创建', 'DISPATCHED': '已派车', 'LOADING': '装货中',
  'ON_WAY': '运输中', 'UNLOADING': '卸货中', 'FINISHED': '已完成', 'CANCELLED': '已取消',
  'ON_ROAD_REPORT': '在途上报', 'SCAN_CONFIRM': '扫码确认'
}
const stateTypeMap = {
  'CREATED': 'info', 'DISPATCHED': '', 'LOADING': 'warning',
  'ON_WAY': 'success', 'UNLOADING': 'warning', 'FINISHED': 'success', 'CANCELLED': 'danger'
}
const nodeColorMap = {
  'CREATED': '#94a3b8', 'DISPATCHED': '#60a5fa', 'LOADING': '#fbbf24',
  'ON_WAY': '#34d399', 'UNLOADING': '#fb923c', 'FINISHED': '#67C23A', 'CANCELLED': '#F56C6C'
}
function stateLabel(s) { return stateMap[s] || s || '-' }
function nodeTypeClass(s) {
  const m = { CREATED: 'info', DISPATCHED: 'blue', LOADING: 'yellow', ON_WAY: 'green', UNLOADING: 'orange', FINISHED: 'green', CANCELLED: 'red', ON_ROAD_REPORT: 'blue' }
  return m[s] || 'info'
}
function nodeElType(s) {
  const m = { CREATED: 'info', DISPATCHED: '', LOADING: 'warning', ON_WAY: 'success', UNLOADING: 'warning', FINISHED: 'success', CANCELLED: 'danger', ON_ROAD_REPORT: '' }
  return m[s] || 'info'
}
function formatTime(t) { return t ? t.replace('T', ' ').substring(0, 19) : '-' }
function actionHint(sm) {
  const hints = { CREATED: '订单已创建，请指派车辆和司机', DISPATCHED: '等待装货确认中', LOADING: '装货进行中', ON_WAY: '运输中 — 实时监控中', UNLOADING: '等待签收确认', FINISHED: '订单已完成', CANCELLED: '订单已取消' }
  return hints[sm] || ''
}

// ---- Dispatch (same as list.vue) ----
const dispatchVisible = ref(false)
const dispatching = ref(false)
const dispatchForm = ref({ vehicleId: null, driverId: null })
const vehicleOptions = ref([])
const driverOptions = ref([])

async function openDispatch() {
  dispatchForm.value = { vehicleId: null, driverId: null }
  dispatchVisible.value = true
  try {
    const [vRes, dRes] = await Promise.all([
      request.get('/resource/vehicle/list', { params: { page: 1, size: 100 } }).catch(() => ({ data: {} })),
      request.get('/user/list', { params: { page: 1, size: 100 } }).catch(() => ({ data: {} }))
    ])
    const vehicles = vRes.data?.records || vRes.data || []
    const users = dRes.data?.records || dRes.data || []
    vehicleOptions.value = vehicles.map(v => ({ id: v.id, label: `${v.plateNo || '未知'} (${v.vehicleType || ''})` }))
    driverOptions.value = users.filter(u => u.roleId === 3).map(u => ({ id: u.id, label: `${u.realName || u.username} ${u.phone ? '· ' + u.phone : ''}` }))
  } catch { /* use defaults */ }
}

async function submitDispatch() {
  if (!dispatchForm.value.vehicleId || !dispatchForm.value.driverId) {
    ElMessage.warning('请选择车辆和司机')
    return
  }
  dispatching.value = true
  try {
    await request.post('/order/dispatch', null, { params: { orderId: order.value.id, vehicleId: dispatchForm.value.vehicleId, driverUserId: dispatchForm.value.driverId } })
    ElMessage.success('派车成功')
    dispatchVisible.value = false
    loadDetail()
  } catch { ElMessage.error('派车失败') }
  finally { dispatching.value = false }
}

async function handleCancel() {
  try {
    await ElMessageBox.confirm('确定取消该订单？', '取消订单', { type: 'warning' })
    await request.post(`/order/cancel/${order.value.id}`)
    ElMessage.success('订单已取消')
    loadDetail()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('取消订单失败')
  }
}

function openRoutePlan() {
  router.push({ name: 'RoutePlan', query: { orderId: order.value.id } })
}

async function downloadContract() {
  try {
    const res = await request.get(`/order/contract/${order.value.id}`, {
      responseType: 'blob'
    })
    if (res.status === 204) { ElMessage.warning('合同尚未生成'); return }
    const url = URL.createObjectURL(res.data)
    const a = document.createElement('a'); a.href = url; a.download = `${order.value.orderNo}_合同.pdf`; a.click()
    URL.revokeObjectURL(url)
  } catch { ElMessage.error('合同下载失败') }
}

async function downloadReceipt() {
  try {
    const res = await request.get(`/order/receipt/${order.value.id}`, {
      responseType: 'blob'
    })
    if (res.status === 204) { ElMessage.warning('回单尚未生成'); return }
    const url = URL.createObjectURL(res.data)
    const a = document.createElement('a'); a.href = url; a.download = `${order.value.orderNo}_回单.pdf`; a.click()
    URL.revokeObjectURL(url)
  } catch { ElMessage.error('回单下载失败') }
}

async function loadDetail() {
  loading.value = true
  try {
    const res = await request.get(`/order/${route.params.id}/detail`)
    const data = res.data || {}
    order.value = data.order || {}
    nodeLogs.value = data.nodeLogs || []
  } catch {
    ElMessage.error('加载订单详情失败')
  } finally {
    loading.value = false
  }
}

// ====== 地图：加载 AMap SDK ======
function loadAMap() {
  return new Promise((resolve, reject) => {
    if (window.AMap && window.AMap.Geocoder) return resolve()
    if (window.AMap) delete window.AMap
    const s = document.createElement('script')
    s.src = `https://webapi.amap.com/maps?v=2.0&key=${import.meta.env.VITE_AMAP_KEY}&plugin=AMap.Geocoder,AMap.Scale`
    s.onload = resolve
    s.onerror = () => reject(new Error('AMap script load failed'))
    document.head.appendChild(s)
  })
}

// ====== 坐标解析 ======
function parseCoord(str) {
  if (!str) return null
  const p = String(str).split(/[,，\s]+/)
  if (p.length >= 2) {
    const lng = parseFloat(p[0]), lat = parseFloat(p[1])
    if (!isNaN(lng) && !isNaN(lat) && lng > 70 && lng < 140 && lat > 15 && lat < 55) return [lng, lat]
  }
  return null
}

async function geocode(addr) {
  if (!addr) return null
  try {
    const res = await request.get('/common/geocode', { params: { address: addr } })
    if (res.code === 200 && res.data?.length === 2) return res.data
  } catch {}
  return null
}

// 解析订单的起/终点坐标：优先 startLngLat 字段 → geocode startAddress
async function resolveCoords(order) {
  let start = parseCoord(order.startLngLat) || [parseFloat(order.startLng), parseFloat(order.startLat)]
  if (start.some(isNaN)) start = null
  let end = parseCoord(order.endLngLat) || [parseFloat(order.endLng), parseFloat(order.endLat)]
  if (end.some(isNaN)) end = null
  if (!start) start = await geocode(order.startAddress)
  if (!end) end = await geocode(order.endAddress)
  return { start, end }
}

// ====== 地图初始化 ======
async function initOrderMap() {
  if (!order.value) return
  try {
    await loadAMap()
    await nextTick()
    if (!document.getElementById('order-map')) { console.warn('[OrderMap] container not found'); return }

    console.log('[OrderMap] resolving coordinates...')
    const { start, end } = await resolveCoords(order.value)
    console.log('[OrderMap] coords resolved:', { start, end })

    const center = start || [108.94, 34.26]
    map = new window.AMap.Map('order-map', { zoom: 7, center, features: ['bg', 'road', 'building', 'point'] })
    map.addControl(new window.AMap.Scale())

    if (start && end) {
      const startAddr = order.value.startAddress
      const endAddr = order.value.endAddress

      const startMarker = new window.AMap.Marker({
        position: start,
        content: '<div style="background:#34d399;color:#fff;padding:5px 12px;border-radius:4px;font-size:13px;font-weight:700;cursor:pointer;box-shadow:0 2px 10px rgba(52,211,153,.4)">起</div>',
        offset: new window.AMap.Pixel(-20, -18)
      })
      startMarker.setMap(map)
      startMarker.on('click', async (e) => {
        await waitForInit()
        new window.AMap.InfoWindow({
          content: `<div style="padding:8px 12px;font-size:13px;color:#333">${startAddr}</div>`,
          offset: new window.AMap.Pixel(0, -20)
        }).open(map, start)
        map.setZoomAndCenter(15, start)
        // 修正 AMap 自动 panTo 的偏移：moveend 后再置一次
        const fix = () => { map.setZoomAndCenter(15, start); map.off('moveend', fix) }
        map.on('moveend', fix)
      })

      const endMarker = new window.AMap.Marker({
        position: end,
        content: '<div style="background:#ef4444;color:#fff;padding:5px 12px;border-radius:4px;font-size:13px;font-weight:700;cursor:pointer;box-shadow:0 2px 10px rgba(239,68,68,.4)">终</div>',
        offset: new window.AMap.Pixel(-20, -18)
      })
      endMarker.setMap(map)
      endMarker.on('click', async (e) => {
        await waitForInit()
        new window.AMap.InfoWindow({
          content: `<div style="padding:8px 12px;font-size:13px;color:#333">${endAddr}</div>`,
          offset: new window.AMap.Pixel(0, -20)
        }).open(map, end)
        map.setZoomAndCenter(15, end)
        const fix = () => { map.setZoomAndCenter(15, end); map.off('moveend', fix) }
        map.on('moveend', fix)
      })

      const line = new window.AMap.Polyline({
        path: [start, end], strokeColor: '#3b82f6', strokeWeight: 4, strokeOpacity: 0.8
      })
      line.setMap(map)
      map.setFitView(null, true, [60, 60, 60, 60])
    }
    if (map) {
      initComplete = true
      console.log('[OrderMap] init complete, setting mapReady=true')
    }
  } catch (e) {
    console.warn('[OrderMap] init failed:', e)
  } finally {
    mapReady.value = true
  }
}

// 点击路线信息卡中的地址 → 定位地图
async function focusMap(point) {
  const el = document.getElementById('order-map'); if (el) el.scrollIntoView({ behavior: 'smooth', block: 'center' })
  if (!map || !order.value) return

  await waitForInit()

  const isStart = point === 'start'
  let coords = parseCoord(isStart ? order.value.startLngLat : order.value.endLngLat)
    || [parseFloat(isStart ? order.value.startLng : order.value.endLng),
        parseFloat(isStart ? order.value.startLat : order.value.endLat)]
  if (coords && coords.some(isNaN)) coords = null
  if (!coords) coords = await geocode(isStart ? order.value.startAddress : order.value.endAddress)
  if (!coords) {
    ElMessage.warning('未获取到该地点坐标，请检查地址是否完整')
    return
  }
  new window.AMap.InfoWindow({
    content: `<div style="padding:8px 12px;font-size:13px;color:#333">${isStart ? order.value.startAddress : order.value.endAddress}</div>`,
    offset: new window.AMap.Pixel(0, -30)
  }).open(map, coords)
  map.setZoomAndCenter(15, coords)
  const fix = () => { map.setZoomAndCenter(15, coords); map.off('moveend', fix) }
  map.on('moveend', fix)
}

onMounted(async () => {
  await loadDetail()
  await initOrderMap()
})

onUnmounted(() => {
  initCancelled = true
  initComplete = false
  if (map) { map.destroy(); map = null }
})
</script>

<style scoped>
.detail-page { padding: 0; }

.page-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 20px; padding: 12px 16px;
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
}
.header-left { display: flex; align-items: center; gap: 14px; }
.btn-back { display: flex; align-items: center; gap: 4px; }
.order-no-big {
  font-family: 'JetBrains Mono', 'SF Mono', 'Consolas', monospace;
  font-size: 20px; font-weight: 700; color: #60a5fa; letter-spacing: 1px;
}
.header-status-tag { font-weight: 600; font-size: 14px; }

/* Glass card */
.glass-card { background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; padding: 12px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 16px 20px; }
.mb-16 { margin-bottom: 16px; }

/* Action bar */
.action-bar { padding: 12px 20px; }
.action-bar-inner { display: flex; align-items: center; justify-content: space-between; }
.action-hint { color: #94a3b8; font-size: 13px; }
.action-btns { display: flex; gap: 8px; }
.sticky-footer { position: sticky; bottom: 0; z-index: 100; backdrop-filter: blur(10px); }

/* Steps */
.order-steps :deep(.el-step__title) { font-size: 12px; color: #94a3b8; }
.order-steps :deep(.el-step__head.is-success .el-step__icon) { border-color: #34d399; color: #34d399; }
.order-steps :deep(.el-step__head.is-process .el-step__icon) { border-color: #3b82f6; color: #3b82f6; }
.order-steps :deep(.el-step__head.is-wait .el-step__icon) { border-color: #475569; color: #475569; }
.order-steps :deep(.el-step__line) { background-color: #334155; }

/* Info cards */
.info-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  overflow: hidden;
  height: 100%;
}
.info-card-header {
  display: flex; align-items: center; gap: 8px;
  padding: 12px 16px;
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 13px;
}
.info-card-body { padding: 12px 16px; }
.info-row { display: flex; justify-content: space-between; padding: 6px 0; border-bottom: 1px solid rgba(30, 41, 59, 0.5); }
.info-row:last-child { border-bottom: none; }
.info-row-clickable { cursor: pointer; border-radius: 6px; padding: 6px 8px; margin: 0 -8px; transition: background 0.2s; }
.info-row-clickable:hover { background: rgba(59, 130, 246, 0.08); }
.info-label { color: #64748b; font-size: 12px; }
.info-value { color: #e2e8f0; font-size: 13px; font-weight: 500; }
.click-link { color: #60a5fa; display: inline-flex; align-items: center; gap: 4px; }
.click-link:hover { text-decoration: underline; }
.fee-value { font-family: 'JetBrains Mono', monospace; color: #34d399; font-weight: 700; font-size: 15px; }
.time-value { color: #94a3b8; font-size: 12px; }
.mono-value { font-family: 'JetBrains Mono', monospace; color: #60a5fa; font-size: 13px; }

/* Goods badge */
.goods-badge { display: inline-block; padding: 2px 10px; border-radius: 6px; font-size: 12px; font-weight: 500; }
.goods-badge.liquid { background: rgba(59, 130, 246, 0.12); border: 1px solid rgba(59, 130, 246, 0.25); color: #60a5fa; }
.goods-badge.gas { background: rgba(52, 211, 153, 0.12); border: 1px solid rgba(52, 211, 153, 0.25); color: #34d399; }

/* Map */
.route-map { height: 350px; border-radius: 8px; overflow: hidden; }
.map-loading-overlay { position: absolute; inset: 16px 20px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; z-index: 1; background: rgba(15,23,42,0.7); border-radius: 8px; color: #64748b; font-size: 13px; }

/* Timeline */
.timeline-wrap { max-width: 700px; margin: 0 auto; }
.tl-item { display: flex; align-items: flex-start; gap: 0; padding: 4px 0; }
.tl-time { width: 150px; flex-shrink: 0; text-align: right; padding-right: 20px; padding-top: 4px; font-size: 11px; color: #475569; font-family: 'JetBrains Mono', monospace; }
.tl-center { width: 24px; flex-shrink: 0; display: flex; flex-direction: column; align-items: center; }
.tl-dot { width: 12px; height: 12px; border-radius: 50%; z-index: 1; flex-shrink: 0; }
.tl-dot.tl-info { background: #94a3b8; box-shadow: 0 0 6px rgba(148, 163, 184, 0.3); }
.tl-dot.tl-blue { background: #60a5fa; box-shadow: 0 0 6px rgba(96, 165, 250, 0.3); }
.tl-dot.tl-yellow { background: #fbbf24; box-shadow: 0 0 6px rgba(251, 191, 36, 0.3); }
.tl-dot.tl-green { background: #34d399; box-shadow: 0 0 6px rgba(52, 211, 153, 0.3); }
.tl-dot.tl-orange { background: #fb923c; box-shadow: 0 0 6px rgba(251, 146, 60, 0.3); }
.tl-dot.tl-red { background: #ef4444; box-shadow: 0 0 6px rgba(239, 68, 68, 0.3); }
.tl-line { width: 2px; flex: 1; min-height: 30px; background: rgba(51, 65, 85, 0.3); }
.tl-content {
  flex: 1; background: rgba(30, 41, 59, 0.2); border: 1px solid rgba(51, 65, 85, 0.2);
  border-radius: 10px; padding: 12px 16px; margin-bottom: 12px;
}
.tl-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.tl-title { font-weight: 600; color: #e2e8f0; font-size: 14px; }
.tl-location { display: flex; align-items: center; gap: 4px; font-size: 11px; color: #94a3b8; margin-bottom: 4px; }
.snapshot-thumb { max-width: 80px; max-height: 60px; margin-top: 6px; border-radius: 4px; }

/* Pulse dot for ON_WAY */
.pulse-dot { display: inline-block; width: 6px; height: 6px; border-radius: 50%; background: #34d399; margin-right: 6px; animation: pulse-anim 1.5s ease-in-out infinite; }
@keyframes pulse-anim { 0%, 100% { opacity: 1; transform: scale(1); } 50% { opacity: 0.5; transform: scale(1.3); } }
</style>
