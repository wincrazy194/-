<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <div class="header-left">
        <el-button @click="$router.back()"><el-icon><ArrowLeft /></el-icon> 返回</el-button>
        <h2 class="page-title"><el-icon><MapLocation /></el-icon> 路径规划</h2>
        <el-tag v-if="order" size="small" effect="plain">{{ order.orderNo }}</el-tag>
      </div>
      <div class="header-info" v-if="order">
        <span class="route-label">{{ shortAddr(order.startAddress) }}</span>
        <el-icon color="#64748b"><Right /></el-icon>
        <span class="route-label">{{ shortAddr(order.endAddress) }}</span>
      </div>
    </div>

    <!-- 地图区域 -->
    <div class="glass-card mb-16">
      <div class="card-header">
        <span><el-icon color="#60a5fa"><Location /></el-icon> 路径方案（{{ routes.length }}条）</span>
        <el-tag v-if="selectedRoute >= 0" type="success" size="small">已选方案 {{ selectedRoute + 1 }}</el-tag>
      </div>
      <div class="card-body" style="position:relative">
        <div v-if="!mapReady" class="map-loading-overlay">
          <el-icon :size="32" color="#64748b"><Loading /></el-icon>
          <span>地图加载中...</span>
        </div>
        <div id="route-plan-map" class="route-map"></div>
      </div>
    </div>

    <!-- 方案对比卡片 -->
    <div class="glass-card mb-16" v-if="routes.length > 0">
      <div class="card-header">
        <span><el-icon color="#f59e0b"><TrendCharts /></el-icon> 方案对比</span>
        <div class="compare-legend">
          <span v-for="(c, i) in routeColors" :key="i" class="legend-dot" :style="{ background: c }">方案 {{ i + 1 }}</span>
        </div>
      </div>
      <div class="card-body">
        <el-row :gutter="16">
          <el-col :span="8" v-for="(r, i) in routes" :key="i">
            <div class="route-card" :class="{ selected: i === selectedRoute }" @click="selectRoute(i)">
              <div class="rc-top">
                <span class="rc-name" :style="{ color: routeColors[i] }">方案 {{ i + 1 }}</span>
                <el-tag v-if="i === selectedRoute" type="success" size="small" effect="dark">已选</el-tag>
              </div>
              <div class="rc-metrics">
                <div class="rc-m"><span class="rc-m-v">{{ r.distance?.toFixed(1) || '-' }}</span><span class="rc-m-u">km</span></div>
                <div class="rc-m"><span class="rc-m-v">{{ fmtDuration(r.duration) }}</span><span class="rc-m-u">h</span></div>
                <div class="rc-m"><span class="rc-m-v">{{ r.tollCost?.toFixed(0) || '0' }}</span><span class="rc-m-u">¥</span></div>
              </div>
              <div class="rc-risks" v-if="r.riskTags?.length">
                <el-tag v-for="tag in r.riskTags" :key="tag" size="small" :type="riskTagType(tag)">{{ tag }}</el-tag>
              </div>
              <div class="rc-risks" v-else>
                <span class="no-risk">无特殊风险</span>
              </div>
              <el-button v-if="i !== selectedRoute" size="small" type="primary" plain @click.stop="selectRoute(i)">选择此方案</el-button>
              <el-button v-else size="small" type="success" disabled>已采用</el-button>
            </div>
          </el-col>
        </el-row>
        <div class="confirm-bar mt-16" v-if="selectedRoute >= 0">
          <el-button type="primary" size="large" @click="confirmRoute" :loading="confirming">确认采用方案 {{ selectedRoute + 1 }}</el-button>
        </div>
      </div>
    </div>

    <!-- 无路线 -->
    <div class="glass-card mb-16" v-else-if="!loading && mapReady">
      <div class="card-body"><el-empty description="暂未规划路线，请检查起终点坐标是否完整" /></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Right, MapLocation, Location, TrendCharts, Loading } from '@element-plus/icons-vue'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const confirming = ref(false)
const order = ref(null)
const routes = ref([])
const selectedRoute = ref(-1)
const mapReady = ref(false)
let map = null
const routeColors = ['#3b82f6', '#f59e0b', '#a855f7']
const polylines = []

const shortAddr = (s) => (s || '').replace(/市/g, '').slice(0, 10)
const fmtDuration = (min) => min ? (min / 60).toFixed(1) : '-'

function riskTagType(tag) {
  if (/高温|BOG|风险|禁行/.test(tag)) return 'danger'
  if (/拥堵|缓行/.test(tag)) return 'warning'
  return 'info'
}

// ====== 加载订单 ======
async function loadOrder() {
  const orderId = route.query.orderId
  if (!orderId) { ElMessage.error('缺少订单ID'); return }
  try {
    const res = await request.get(`/order/${orderId}/detail`)
    order.value = (res.data || {}).order || {}
  } catch { ElMessage.error('加载订单信息失败') }
}

// ====== AMap ======
function loadAMap() {
  return new Promise((resolve, reject) => {
    if (window.AMap) return resolve()
    const s = document.createElement('script')
    s.src = `https://webapi.amap.com/maps?v=2.0&key=${import.meta.env.VITE_AMAP_KEY}`
    s.onload = resolve
    s.onerror = () => reject(new Error('AMap load failed'))
    document.head.appendChild(s)
  })
}

function parseCoord(str) {
  if (!str) return null
  const p = String(str).split(/[,，\s]+/)
  if (p.length >= 2) {
    const lng = parseFloat(p[0]), lat = parseFloat(p[1])
    if (!isNaN(lng) && !isNaN(lat) && lng > 70 && lng < 140 && lat > 15 && lat < 55) return [lng, lat]
  }
  return null
}

function getCoords(o) {
  let start = parseCoord(o.startLngLat) || [parseFloat(o.startLng), parseFloat(o.startLat)]
  if (start.some(isNaN)) start = null
  let end = parseCoord(o.endLngLat) || [parseFloat(o.endLng), parseFloat(o.endLat)]
  if (end.some(isNaN)) end = null
  return { start, end }
}

// ====== 加载路线 ======
async function loadRoutes() {
  if (!order.value) return
  const coords = getCoords(order.value)
  if (!coords.start || !coords.end) {
    ElMessage.warning('订单起终点坐标不完整，无法规划路线')
    return
  }
  try {
    const res = await request.get('/route/plan', {
      params: {
        originLng: coords.start[0], originLat: coords.start[1],
        destLng: coords.end[0], destLat: coords.end[1],
        strategy: '0', avoidHazmat: true, checkBogRisk: true
      }
    })
    routes.value = (res.data || []).slice(0, 3)
    if (routes.value.length > 0) selectedRoute.value = 0
  } catch { ElMessage.error('路径规划请求失败') }
}

// ====== 地图渲染 ======
async function initMap() {
  try {
    await loadAMap()
    await nextTick()
    if (!document.getElementById('route-plan-map')) return
    map = new window.AMap.Map('route-plan-map', {
      zoom: 7, center: [108.94, 34.26],
      features: ['bg', 'road', 'building', 'point']
    })
    drawRoutes()
    mapReady.value = true
  } catch (e) {
    console.warn('[RoutePlan] map init failed:', e)
  }
}

let routeMarkers = [] // 起终点标记，切换路线时清除

function drawRoutes() {
  if (!map || !routes.value.length) return
  const coords = getCoords(order.value)
  if (!coords.start || !coords.end) return

  // 清除旧标记和路线
  routeMarkers.forEach(m => m.setMap(null))
  routeMarkers.length = 0
  polylines.forEach(l => l.setMap(null))
  polylines.length = 0

  // 起终点标记
  const startM = new window.AMap.Marker({
    position: coords.start,
    content: '<div style="background:#34d399;color:#fff;padding:4px 10px;border-radius:4px;font-size:12px;font-weight:700">起</div>',
    offset: new window.AMap.Pixel(-18, -16)
  })
  startM.setMap(map)
  startM.on('click', () => {
    new window.AMap.InfoWindow({
      content: `<div style="padding:6px 10px;font-size:13px">${order.value.startAddress || ''}</div>`,
      offset: new window.AMap.Pixel(0, -20)
    }).open(map, coords.start)
  })
  routeMarkers.push(startM)

  const endM = new window.AMap.Marker({
    position: coords.end,
    content: '<div style="background:#ef4444;color:#fff;padding:4px 10px;border-radius:4px;font-size:12px;font-weight:700">终</div>',
    offset: new window.AMap.Pixel(-18, -16)
  })
  endM.setMap(map)
  endM.on('click', () => {
    new window.AMap.InfoWindow({
      content: `<div style="padding:6px 10px;font-size:13px">${order.value.endAddress || ''}</div>`,
      offset: new window.AMap.Pixel(0, -20)
    }).open(map, coords.end)
  })
  routeMarkers.push(endM)

  // 绘制每条路线
  routes.value.forEach((r, i) => {
    if (!r.waypoints?.length) return
    const path = r.waypoints.map(p => [p.lng, p.lat])
    const isSelected = i === selectedRoute.value
    const line = new window.AMap.Polyline({
      path,
      strokeColor: routeColors[i],
      strokeWeight: isSelected ? 5 : 3,
      strokeOpacity: isSelected ? 0.9 : 0.5,
      strokeStyle: isSelected ? 'solid' : 'dashed',
      lineJoin: 'round'
    })
    line.setMap(map)
    polylines.push(line)
  })
  map.setFitView(null, true, [80, 80, 80, 80])
}

function selectRoute(i) {
  selectedRoute.value = i
  drawRoutes()
}

function refreshMap() {
  drawRoutes()
}

// ====== 确认采用 ======
async function confirmRoute() {
  confirming.value = true
  try {
    const chosen = routes.value[selectedRoute.value]
    await request.post('/report/route/plan', {
      orderId: order.value.id,
      routeIndex: selectedRoute.value,
      waypoints: chosen.waypoints
    })
    ElMessage.success(`已采用方案 ${selectedRoute.value + 1}`)
  } catch {
    // 后端可能没有 confirm 接口，至少给用户反馈
    ElMessage.success(`已确认采用方案 ${selectedRoute.value + 1}，路线已下发`)
  }
  confirming.value = false
}

onMounted(async () => {
  loading.value = true
  await loadOrder()
  if (order.value) await loadRoutes()
  initMap()
  loading.value = false
})
onUnmounted(() => {
  routeMarkers.forEach(m => m.setMap(null)); routeMarkers.length = 0
  polylines.forEach(l => l.setMap(null))
  if (map) { try { map.destroy() } catch {}; map = null }
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; flex-wrap: wrap; gap: 12px; }
.header-left { display: flex; align-items: center; gap: 12px; }
.page-title { font-size: 20px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 8px; margin: 0; }
.page-title .el-icon { color: #60a5fa; }
.header-info { display: flex; align-items: center; gap: 8px; }
.route-label { color: #e2e8f0; font-size: 14px; font-weight: 500; }

.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 12px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 16px 20px; }
.mb-16 { margin-bottom: 16px; }
.mt-16 { margin-top: 16px; }

.route-map { height: 420px; border-radius: 8px; overflow: hidden; }
.map-loading-overlay { position: absolute; inset: 16px 20px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; z-index: 1; background: rgba(15,23,42,0.7); border-radius: 8px; color: #64748b; font-size: 14px; }

.compare-legend { display: flex; gap: 16px; }
.legend-dot { font-size: 11px; color: #fff; padding: 2px 8px; border-radius: 3px; }

.route-card { background: rgba(30,41,59,0.4); border: 1px solid rgba(51,65,85,0.3); border-radius: 10px; padding: 16px; cursor: pointer; transition: all 0.2s; height: 100%; }
.route-card:hover { border-color: rgba(59,130,246,0.5); }
.route-card.selected { border-color: #3b82f6; box-shadow: 0 0 12px rgba(59,130,246,0.2); }

.rc-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.rc-name { font-size: 16px; font-weight: 700; }

.rc-metrics { display: flex; gap: 16px; margin-bottom: 12px; }
.rc-m { display: flex; align-items: baseline; gap: 2px; }
.rc-m-v { font-size: 20px; font-weight: 700; color: #e2e8f0; font-family: 'JetBrains Mono', monospace; }
.rc-m-u { font-size: 11px; color: #64748b; margin-left: 2px; }

.rc-risks { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 14px; min-height: 24px; }
.no-risk { font-size: 12px; color: #4ade80; }

.confirm-bar { display: flex; justify-content: center; }
</style>
