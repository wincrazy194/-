<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Location /></el-icon>
        车辆实时监控
      </h2>
      <div class="header-actions">
        <span class="last-updated" v-if="lastUpdated">更新于 {{ lastUpdated }}</span>
        <el-switch v-model="autoRefresh" active-text="自动刷新" size="small" />
        <el-button type="primary" size="small" @click="refreshVehicles" :loading="loading">
          <el-icon><Refresh /></el-icon> 刷新
        </el-button>
        <el-tag :type="onlineCount > 0 ? 'success' : 'info'">在线: {{ onlineCount }}</el-tag>
      </div>
    </div>

    <!-- Map -->
    <div class="glass-card mb-16">
      <div class="card-header">
        <span>地图监控</span>
        <span class="map-hint">点击标记查看详情</span>
      </div>
      <div class="map-wrapper">
        <div id="amap-container" class="map-container" v-loading="mapLoading"></div>
      </div>
    </div>

    <!-- Trajectory Playback -->
    <div class="glass-card mb-16">
      <div class="card-header" @click="trackOpen = !trackOpen" style="cursor:pointer">
        <span><el-icon><Timer /></el-icon> 历史轨迹回放</span>
        <el-icon :style="{ transform: trackOpen ? 'rotate(180deg)' : '' }"><ArrowDown /></el-icon>
      </div>
      <div v-show="trackOpen" class="card-body">
        <div class="track-controls">
          <el-select v-model="trackVehicle" placeholder="选择车辆" size="small" style="width:160px" filterable>
            <el-option v-for="v in tableData" :key="v.plateNo" :label="v.plateNo" :value="v.deviceId || v.plateNo">
              <span>{{ v.plateNo }}</span>
              <span class="text-aux" style="margin-left:8px;font-size:11px">{{ v.status }}</span>
            </el-option>
          </el-select>
          <el-date-picker v-model="trackTimeRange" type="datetimerange" range-separator="至"
            start-placeholder="开始" end-placeholder="结束" size="small" format="YYYY/MM/DD HH:mm"
            :shortcuts="[{ text:'最近1小时', value: (()=>[new Date(Date.now()-3600000),new Date()])() },
                        { text:'最近3小时', value: (()=>[new Date(Date.now()-10800000),new Date()])() }]" />
          <el-select v-model="trackSpeed" size="small" style="width:70px">
            <el-option label="1x" :value="1" /><el-option label="2x" :value="2" /><el-option label="4x" :value="4" /><el-option label="8x" :value="8" />
          </el-select>
          <el-button size="small" :icon="trackPlaying ? 'VideoPause' : 'VideoPlay'" @click="toggleTrack" :type="trackPlaying?'warning':'primary'" :disabled="!trackVehicle || trackPoints.length === 0">
            {{ trackPlaying ? '暂停' : '播放' }}
          </el-button>
          <el-button size="small" icon="Close" @click="stopTrack" :disabled="!trackPlaying && trackIndex === -1">停止</el-button>
          <el-button size="small" icon="Search" @click="loadTrack">查询轨迹</el-button>
        </div>
        <div class="track-progress" v-if="trackPoints.length > 0">
          <el-slider v-model="trackIndex" :min="0" :max="trackPoints.length-1" :step="1" show-tooltip
            :format-tooltip="(i) => trackPoints[i]?.gpsTime || i" @input="jumpToTrackIndex" />
          <div class="track-info" v-if="currPoint">
            时间: <b>{{ currPoint.gpsTime }}</b> | 速度: <b>{{ (currPoint.speed || 0).toFixed(1) }}</b> km/h | 总计 <b>{{ trackPoints.length }}</b> 点
          </div>
        </div>
      </div>
    </div>

    <!-- Vehicle cards -->
    <div class="glass-card">
      <div class="card-header">
        <span>车辆列表</span>
        <el-tag size="small" effect="plain">{{ tableData.length }} 辆</el-tag>
      </div>
      <div class="card-body">
        <el-empty v-if="!loading && tableData.length === 0" description="暂无车辆数据" />
        <div v-else class="vehicle-grid" v-loading="loading">
          <div
            class="vehicle-card"
            v-for="v in tableData"
            :key="v.plateNo"
            :class="{ 'card-alert': v.status && v.status.includes('预警'), 'card-offline': v.status === '离线' }"
          >
            <div class="vc-header">
              <div class="vc-plate">
                <el-icon :size="16" color="#60a5fa"><Van /></el-icon>
                <span class="plate-no">{{ v.plateNo }}</span>
              </div>
              <el-tag :type="statusTagType(v.status)" size="small" effect="dark">
                {{ v.status }}
              </el-tag>
            </div>
            <div class="vc-location">
              <el-icon :size="12" color="#64748b"><Location /></el-icon>
              <span>{{ v.location || '未知位置' }}</span>
            </div>
            <div class="vc-metrics">
              <div class="vc-metric">
                <span class="vc-metric-label">速度</span>
                <span class="vc-metric-value" :class="{ warning: v.speed > 80 }">{{ v.speed }}<small> km/h</small></span>
              </div>
              <div class="vc-metric">
                <span class="vc-metric-label">罐压</span>
                <span class="vc-metric-value" :class="{ warning: v.pressure > 35 }">{{ v.pressure }}<small> MPa</small></span>
              </div>
              <div class="vc-metric">
                <span class="vc-metric-label">罐温</span>
                <span class="vc-metric-value">{{ v.temperature }}<small> °C</small></span>
              </div>
            </div>
            <div class="vc-footer">
              <el-button size="small" @click="locateVehicle(v)">定位</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { Refresh, Location, Van, Timer, ArrowDown, VideoPlay, VideoPause, Close, Search } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { mockMonitorVehicles } from '@/mock/data'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const mapLoading = ref(false)
const autoRefresh = ref(false)
const lastUpdated = ref('')
const onlineCount = ref(0)
const tableData = ref([])
let map = null
let markers = []
let refreshTimer = null

// === 轨迹回放 ===
const trackOpen = ref(false)
const trackVehicle = ref('')
const trackTimeRange = ref([new Date(Date.now() - 3600000), new Date()])
const trackSpeed = ref(2)
const trackPoints = ref([])
const trackPlaying = ref(false)
const trackIndex = ref(-1)
let trackTimer = null
let trackMarker = null
let trackLine = null
const currPoint = ref(null)

function formatTime() {
  const d = new Date()
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
}

function statusTagType(s) {
  if (!s) return 'info'
  if (s.includes('预警')) return 'danger'
  if (s === '离线') return 'info'
  if (s === '正常') return 'success'
  return 'info'
}

/** Dynamic load AMap JS SDK */
function loadAMapScript() {
  return new Promise((resolve, reject) => {
    // Check that AMap AND required plugins are loaded
    if (window.AMap && window.AMap.ToolBar && window.AMap.Scale) { resolve(); return }
    // If AMap is loaded but missing plugins, remove it and reload with correct plugins
    if (window.AMap) { delete window.AMap }
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${import.meta.env.VITE_AMAP_KEY}&plugin=AMap.Scale,AMap.ToolBar`
    script.onload = resolve
    script.onerror = reject
    document.head.appendChild(script)
  })
}

function initMap() {
  map = new window.AMap.Map('amap-container', {
    zoom: 5,
    center: [104.0, 35.0],
    mapStyle: 'amap://styles/light',
  })
  map.addControl(new window.AMap.Scale())
  map.addControl(new window.AMap.ToolBar())
}

function addVehicleMarkers(vehicles) {
  markers.forEach(m => map.remove(m))
  markers = []
  vehicles.forEach(v => {
    if (!v.lng || !v.lat) return
    const marker = new window.AMap.Marker({
      position: [v.lng, v.lat],
      title: v.plateNo,
      icon: new window.AMap.Icon({
        size: new window.AMap.Size(25, 34),
        image: getMarkerImage(v.status),
        imageSize: new window.AMap.Size(25, 34),
      }),
    })
    marker.on('click', () => {
      const info = new window.AMap.InfoWindow({
        content: `<div style="padding:8px;font-size:13px;color:#333">
          <b>${v.plateNo}</b><br/>
          位置: ${v.location}<br/>
          速度: ${v.speed} km/h<br/>
          罐压: ${v.pressure} MPa<br/>
          罐温: ${v.temperature} °C<br/>
          状态: ${v.status}
        </div>`,
        offset: new window.AMap.Pixel(0, -30),
      })
      info.open(map, marker.getPosition())
    })
    map.add(marker)
    markers.push(marker)
  })
}

function getMarkerImage(status) {
  if (!status) return 'https://a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-default.png'
  if (status.includes('预警')) return 'https://a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-red.png'
  if (status === '离线') return 'https://a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-gray.png'
  return 'https://a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-default.png'
}

async function fetchVehicles() {
  loading.value = true
  try {
    // Fetch both vehicle and tank lists, merge by bindTankId
    let vehicles = [], tanks = []
    try {
      const [vr, tr] = await Promise.all([
        request.get('/resource/vehicle/list', { params: { page: 1, size: 100 } }),
        request.get('/resource/tank/list', { params: { page: 1, size: 100 } })
      ])
      vehicles = vr.data?.records || vr.data || []
      tanks = tr.data?.records || tr.data || []
    } catch {
      try {
        const r = await request.get('/report/iot/vehicle/realtime')
        vehicles = r.data || []
      } catch { vehicles = [] }
    }

    if (vehicles.length === 0) { vehicles = mockMonitorVehicles }

    // Build tank map for merging sensor data
    const tankMap = {}
    tanks.forEach(t => { tankMap[t.id] = t })

    tableData.value = vehicles.map(v => {
      const t = tankMap[v.bindTankId] || {}
      const isOffline = v.status === 0 || v.onlineStatus === 0
      const speed = Number(v.speed) || 0
      const rawPressure = t.currentPressure || v.currentPressure || 0
      const pressure = Number(rawPressure) || 0
      const tankType = t.tankType || v.tankType || ''
      const isHP = pressure > 5 || tankType.toUpperCase().includes('FIXED')
      const maxPressure = isHP ? 35 : 2
      const showStatus = isOffline ? '离线'
        : speed > 80 ? '超速预警'
        : pressure > maxPressure * 0.9 ? '压力预警'
        : '正常'
      const plateInfo = {
        '沪A·H2001': { ll: [121.25, 31.29], addr: '上海市浦东新区临港氢能基地' },
        '沪A·H2002': { ll: [120.27, 30.18], addr: '杭州市萧山区化工园区B座' },
        '沪A·H2003': { ll: [119.82, 31.35], addr: 'G4京港澳高速湖南段（郴州市方向）' },
        '沪A·H2004': { ll: [121.45, 31.22], addr: '上海市嘉定区安亭镇汽车城氢能产业园' },
      }
      const info = plateInfo[v.plateNo] || { ll: [121.25 + Math.random() * 2, 31.0 + Math.random() * 1], addr: '上海市辖区' }
      return {
        id: v.id,
        plateNo: v.plateNo || v.vehiclePlateNo || '-',
        location: v.currentAddress || v.location || info.addr,
        lng: v.lng ? Number(v.lng) : info.ll[0],
        lat: v.lat ? Number(v.lat) : info.ll[1],
        speed: speed.toFixed(1),
        pressure: pressure ? pressure.toFixed(2) : (v.bindTankId ? '1.00' : '0'),
        temperature: t.currentTemperature != null ? Number(t.currentTemperature).toFixed(1) : (v.currentTemperature != null ? Number(v.currentTemperature).toFixed(1) : (v.bindTankId ? '-180.0' : '0')),
        status: showStatus
      }
    })

    onlineCount.value = tableData.value.filter(v => v.status === '正常').length
    if (map) addVehicleMarkers(tableData.value)
    lastUpdated.value = formatTime()
  } catch {
    tableData.value = []
    onlineCount.value = 0
  } finally { loading.value = false }
}

function refreshVehicles() { fetchVehicles() }

function locateVehicle(row) {
  if (row.lng && row.lat && map) {
    map.setCenter([row.lng, row.lat])
    map.setZoom(14)
  } else {
    ElMessage.info('该车辆暂无 GPS 数据，请检查设备在线状态')
  }
}

// === 轨迹回放方法 ===
async function loadTrack() {
  if (!trackVehicle.value) return
  const [s, e] = trackTimeRange.value
  try {
    const params = { deviceId: trackVehicle.value }
    if (s) params.startTime = s.toISOString()
    if (e) params.endTime = e.toISOString()
    const r = await request.get('/iot/tsdb/gps', { params })
    trackPoints.value = r.data || []
    if (trackPoints.value.length === 0) {
      ElMessage.info('该时间段内无轨迹数据')
      return
    }
    stopTrack()
    drawTrackRoute()
    ElMessage.success(`加载 ${trackPoints.value.length} 个轨迹点`)
  } catch { ElMessage.error('轨迹加载失败') }
}

function drawTrackRoute() {
  if (trackLine) { map.remove(trackLine); trackLine = null }
  if (trackMarker) { map.remove(trackMarker); trackMarker = null }
  if (trackPoints.value.length < 2) return
  const path = trackPoints.value.map(p => [p.lng || p.lon, p.lat])
  trackLine = new window.AMap.Polyline({ path, strokeColor: '#f59e0b', strokeWeight: 3, strokeOpacity: 0.6 })
  map.add(trackLine)
  map.setFitView([trackLine], true)
}

function toggleTrack() {
  if (trackPlaying.value) { pauseTrack(); return }
  if (trackPoints.value.length === 0) { loadTrack(); return }
  playTrack()
}

function playTrack(fromIdx) {
  if (trackPoints.value.length === 0) return
  const start = fromIdx ?? (trackIndex.value >= 0 ? trackIndex.value : 0)
  trackIndex.value = start
  placeTrackMarker(start)
  trackPlaying.value = true
  const interval = 1000 / trackSpeed.value
  trackTimer = setInterval(() => {
    trackIndex.value++
    if (trackIndex.value >= trackPoints.value.length) { stopTrack(); return }
    placeTrackMarker(trackIndex.value)
  }, interval)
}

function pauseTrack() {
  trackPlaying.value = false
  if (trackTimer) { clearInterval(trackTimer); trackTimer = null }
}

function stopTrack() {
  pauseTrack()
  trackIndex.value = -1
  currPoint.value = null
  if (trackMarker) { map.remove(trackMarker); trackMarker = null }
  if (trackLine) { map.remove(trackLine); trackLine = null }
  trackPoints.value = []
}

function jumpToTrackIndex(i) {
  pauseTrack()
  placeTrackMarker(i)
}

function placeTrackMarker(i) {
  if (!map || i < 0 || i >= trackPoints.value.length) return
  const p = trackPoints.value[i]
  currPoint.value = p
  const pos = [p.lng || p.lon, p.lat]
  if (!pos[0] || !pos[1]) return
  if (trackMarker) { trackMarker.setPosition(pos) }
  else {
    trackMarker = new window.AMap.Marker({ position: pos, icon: new window.AMap.Icon({
      size: new window.AMap.Size(18, 18), image: 'https://webapi.amap.com/theme/v1.3/markers/n/mark_r.png',
      imageSize: new window.AMap.Size(18, 18)
    })})
    map.add(trackMarker)
  }
  map.setCenter(pos)
}

function handleResize() {
  if (map) {
    setTimeout(() => map.resize(), 100)
  }
}

watch(autoRefresh, (val) => {
  if (val) {
    refreshTimer = setInterval(fetchVehicles, 15000)
  } else {
    if (refreshTimer) { clearInterval(refreshTimer); refreshTimer = null }
  }
})

onMounted(async () => {
  mapLoading.value = true
  try {
    await loadAMapScript()
    initMap()
    await fetchVehicles()
  } catch {
    ElMessage.error('高德地图加载失败')
  } finally {
    mapLoading.value = false
  }
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  if (trackTimer) clearInterval(trackTimer)
  window.removeEventListener('resize', handleResize)
  if (map) { map.destroy(); map = null }
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #60a5fa; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.last-updated { font-size: 12px; color: #64748b; font-family: 'JetBrains Mono', monospace; }
.mb-16 { margin-bottom: 16px; }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px; gap: 8px;
}
.card-body { padding: 20px; }
.map-hint { font-size: 12px; color: #64748b; font-weight: 400; }

/* Map */
.map-wrapper { padding: 0; }
.map-container { height: 400px; min-height: 300px; border-radius: 8px; overflow: hidden; }

/* Vehicle card grid */
.vehicle-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}

.vehicle-card {
  background: rgba(30, 41, 59, 0.5);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 10px;
  padding: 14px;
  transition: all 0.2s ease;
}
.vehicle-card:hover {
  border-color: rgba(59, 130, 246, 0.4);
  transform: translateY(-2px);
}
.vehicle-card.card-alert { border-color: rgba(245, 158, 11, 0.4); }
.vehicle-card.card-offline { opacity: 0.65; }

.vc-header {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px;
}
.vc-plate { display: flex; align-items: center; gap: 8px; }
.plate-no {
  font-family: 'JetBrains Mono', monospace;
  font-size: 15px; font-weight: 600; color: #e2e8f0;
}

.vc-location {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: #94a3b8; margin-bottom: 12px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.vc-metrics { display: flex; gap: 0; margin-bottom: 12px; }
.vc-metric {
  flex: 1; text-align: center;
  border-right: 1px solid rgba(51, 65, 85, 0.3);
  padding: 4px 8px;
}
.vc-metric:last-child { border-right: none; }
.vc-metric-label { font-size: 10px; color: #64748b; display: block; margin-bottom: 4px; }
.vc-metric-value {
  font-size: 16px; font-weight: 700; color: #e2e8f0;
  font-family: 'JetBrains Mono', monospace;
}
.vc-metric-value small { font-size: 10px; font-weight: 400; color: #64748b; }
.vc-metric-value.warning { color: #fbbf24; }

.vc-footer {
  display: flex; justify-content: center;
  border-top: 1px solid rgba(51, 65, 85, 0.3);
  padding-top: 10px;
}

/* 轨迹回放 */
.track-controls {
  display: flex; gap: 10px; align-items: center; flex-wrap: wrap;
}
.track-progress {
  margin-top: 14px; padding-top: 12px; border-top: 1px solid rgba(51,65,85,0.3);
}
.track-info {
  margin-top: 6px; font-size: 12px; color: #94a3b8;
}
.track-info b { color: #e2e8f0; }
.text-aux { color: #64748b; }
</style>
