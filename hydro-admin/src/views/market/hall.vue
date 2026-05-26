<template>
  <div class="market-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Shop /></el-icon>
        供需大厅
      </h2>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="loadData" :loading="loading" size="small">刷新</el-button>
        <el-button type="primary" size="small" @click="$router.push('/market/publish')"><el-icon style="margin-right:4px"><Plus /></el-icon> 发布需求</el-button>
      </div>
    </div>

    <!-- Market overview -->
    <div class="market-stats glass-card mb-16">
      <div class="ms-item" v-for="s in marketStats" :key="s.key">
        <div class="ms-icon" :style="{ background: s.bg }"><el-icon :size="18" :color="s.color"><component :is="s.icon" /></el-icon></div>
        <div class="ms-info">
          <span class="ms-num" :style="{ color: s.color }">{{ s.value }}</span>
          <span class="ms-label">{{ s.label }}</span>
        </div>
      </div>
    </div>

    <!-- Filters -->
    <div class="filter-bar glass-card mb-16">
      <div class="filter-row">
        <span class="filter-label">货物：</span>
        <div class="chip-group">
          <span class="chip" :class="{ active: query.goodsType === '' }" @click="query.goodsType = ''; loadData()">全部</span>
          <span class="chip" v-for="g in goodsTypes" :key="g" :class="{ active: query.goodsType === g }" @click="query.goodsType = g; loadData()">{{ g }}</span>
        </div>
      </div>
      <div class="filter-row">
        <span class="filter-label">报价：</span>
        <div class="chip-group">
          <span class="chip" :class="{ active: query.biddingType === null }" @click="query.biddingType = null; loadData()">全部</span>
          <span class="chip" :class="{ active: query.biddingType === 1 }" @click="query.biddingType = 1; loadData()">竞价</span>
          <span class="chip" :class="{ active: query.biddingType === 0 }" @click="query.biddingType = 0; loadData()">一口价</span>
        </div>
        <span class="filter-label ml-16">状态：</span>
        <div class="chip-group">
          <span class="chip" :class="{ active: activeStatus === 'all' }" @click="activeStatus = 'all'; loadData()">全部</span>
          <span class="chip" :class="{ active: activeStatus === '0' }" @click="activeStatus = '0'; loadData()">待匹配</span>
          <span class="chip" :class="{ active: activeStatus === '1' }" @click="activeStatus = '1'; loadData()">选标中</span>
          <span class="chip" :class="{ active: activeStatus === '2' }" @click="activeStatus = '2'; loadData()">已达成</span>
        </div>
      </div>
    </div>

    <!-- View toggle -->
    <div class="glass-card mb-16 view-toggle-bar">
      <div class="chip-group">
        <span class="chip" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'">列表视图</span>
        <span class="chip" :class="{ active: viewMode === 'map' }" @click="switchToMap">地图视图</span>
      </div>
    </div>

    <template v-if="viewMode === 'list'">
      <!-- Demand cards -->
      <div v-if="filteredData.length" class="demand-grid">
        <div class="demand-card" v-for="d in filteredData" :key="d.id" :class="'status-' + d.status">
          <div class="dd-header">
            <div class="dd-no">{{ d.demandNo }}</div>
            <el-tag :type="demandStatusType(d.status)" size="small" effect="light">{{ demandStatusLabel(d.status) }}</el-tag>
          </div>
          <div class="dd-route">
            <span class="dd-from">{{ shortAddr(d.startAddress) }}</span>
            <span class="dd-arrow"><el-icon :size="14" color="#64748b"><Right /></el-icon></span>
            <span class="dd-to">{{ shortAddr(d.endAddress) }}</span>
          </div>
          <div class="dd-meta">
            <span class="dd-goods">{{ d.goodsType }}</span>
            <span class="dd-qty">{{ d.quantity }}kg</span>
          </div>
          <div class="dd-price-row">
            <div class="dd-price">
              <span class="price-num">{{ formatPrice(d.budgetAmount) }}</span>
              <span class="price-unit">元</span>
            </div>
            <div class="dd-bids" v-if="d.bidCount">
              <el-icon :size="14" color="#f59e0b"><ChatDotRound /></el-icon>
              <span>{{ d.bidCount }} 条报价</span>
            </div>
            <el-tag v-if="d.biddingType === 1" size="small" effect="plain" class="bidding-tag">竞价</el-tag>
          </div>
          <div class="dd-time">
            <el-icon :size="12" color="#475569"><Clock /></el-icon>
            {{ d.createTime }}
          </div>
          <div class="dd-actions">
            <el-button size="small" plain @click="viewDetail(d)">详情</el-button>
            <el-button v-if="d.status === 0" size="small" type="warning" @click="quickBid(d)">出价</el-button>
          </div>
        </div>
      </div>
      <div v-else class="empty-state glass-card">
        <el-icon :size="48" color="#334155"><Shop /></el-icon>
        <p>暂无匹配需求</p>
      </div>
    </template>
    <!-- Map view -->
    <template v-else>
      <div class="map-container glass-card" style="position:relative">
        <div v-if="!mapReady" class="map-loading-overlay">
          <el-icon :size="48" color="#64748b"><Loading /></el-icon>
          <p>地图加载中...</p>
        </div>
        <div id="marketMap" class="market-map"></div>
      </div>
    </template>

    <!-- Pagination -->
    <div class="pagination-wrap glass-card mt-16" v-if="total > 0 && viewMode === 'list'">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[8,16,24]" layout="total, sizes, prev, pager, next" @current-change="loadData" @size-change="loadData" />
    </div>

    <!-- Reference price panel -->
    <div class="ref-panel glass-card mt-16" v-if="refPrices.length && viewMode === 'list'">
      <div class="ref-header"><span>市场参考价（近30天）</span></div>
      <div class="ref-grid">
        <div class="ref-card" v-for="r in refPrices" :key="r.goodsType">
          <div class="ref-type">{{ r.goodsType }}</div>
          <div class="ref-price">
            <span class="ref-avg">{{ formatPrice(r.avgPrice) }}</span>
            <span class="ref-unit">元</span>
          </div>
          <div class="ref-range">
            <span>低 {{ formatPrice(r.minPrice) }}</span>
            <span>高 {{ formatPrice(r.maxPrice) }}</span>
          </div>
          <div class="ref-deals">{{ r.dealCount }} 单成交</div>
        </div>
      </div>
    </div>

    <!-- Quick bid dialog -->
    <el-dialog v-model="showBidDialog" title="快速出价" width="450px">
      <el-form label-width="80px">
        <el-form-item label="需求"><el-input :value="bidForm.demandNo" disabled /></el-form-item>
        <el-form-item label="报价(元)"><el-input-number v-model="bidForm.bidAmount" :min="0" :precision="2" style="width:200px" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="bidForm.remark" type="textarea" :rows="2" placeholder="报价说明（选填）" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBidDialog = false">取消</el-button>
        <el-button type="primary" @click="submitBid" :loading="bidLoading">提交报价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Shop, Refresh, Plus, Right, ChatDotRound, Clock, ShoppingBag, Money, TrendCharts, Document, Loading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { mockDemands } from '@/mock/data'

const router = useRouter()
const viewMode = ref('list')
const mapReady = ref(false)
let marketMap = null
let infoWindow = null

const goodsTypes = ['液氢', '高压气氢', 'LNG']
const activeStatus = ref('all')
const query = ref({ page: 1, size: 8, goodsType: '', biddingType: null })
const tableData = ref([])
const filteredData = ref([])
const mapDemands = ref([])
const refPrices = ref([])
const total = ref(0)
const loading = ref(false)
const showBidDialog = ref(false)
const bidForm = ref({ demandId: null, demandNo: '', bidAmount: 0, remark: '' })
const bidLoading = ref(false)

const demandStatusMap = { '-1': '草稿', '0': '待匹配', '1': '选标中', '2': '已达成', '9': '已过期' }
const demandStatusTypeMap = { '-1': 'info', '0': '', '1': 'warning', '2': 'success', '9': 'info' }
function demandStatusLabel(s) { return demandStatusMap[String(s)] || '未知' }
function demandStatusType(s) { return demandStatusTypeMap[String(s)] || 'info' }

function formatPrice(v) {
  if (!v && v !== 0) return '-'
  return Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 2 })
}
function shortAddr(addr) {
  if (!addr) return '-'
  // Extract city+district from address
  const match = addr.match(/([^\s]+?[市区县])/)
  return match ? match[1] : addr.slice(0, 8)
}

const marketStats = computed(() => {
  const data = tableData.value
  return [
    { key: 'active', label: '待匹配', value: data.filter(d => d.status === 0).length, color: '#3b82f6', bg: 'rgba(59,130,246,0.15)', icon: ShoppingBag },
    { key: 'bidding', label: '选标中', value: data.filter(d => d.status === 1).length, color: '#f59e0b', bg: 'rgba(245,158,11,0.12)', icon: TrendCharts },
    { key: 'done', label: '已达成', value: data.filter(d => d.status === 2).length, color: '#22c55e', bg: 'rgba(34,197,94,0.12)', icon: Document },
    { key: 'budget', label: '总预算', value: data.filter(d => d.status <= 1).reduce((s, d) => s + (Number(d.budgetAmount) || 0), 0), color: '#a78bfa', bg: 'rgba(167,139,250,0.12)', icon: Money },
  ]
})

function filterData() {
  let data = [...tableData.value]
  if (activeStatus.value !== 'all') data = data.filter(d => String(d.status) === activeStatus.value)
  filteredData.value = data
}

async function loadData() {
  loading.value = true
  try {
    const params = { ...query.value }
    const res = await request.get('/market/list', { params })
    const data = res.data || {}
    tableData.value = data.records || []
    total.value = data.total || 0
    if (tableData.value.length === 0) {
      tableData.value = mockDemands; total.value = mockDemands.length
    }
    filterData()
  } catch {
    /* mock */ tableData.value = mockDemands; total.value = mockDemands.length
    filterData()
  }
  finally { loading.value = false }
}

async function loadRefPrices() {
  try {
    const res = await request.get('/market/reference-price', { params: { days: 30 } })
    refPrices.value = res.data || []
  } catch {}
}

function viewDetail(row) { router.push({ name: 'DemandDetail', params: { id: row.id } }) }

function quickBid(row) {
  bidForm.value = { demandId: row.id, demandNo: row.demandNo, bidAmount: row.budgetAmount || 0, remark: '' }
  showBidDialog.value = true
}

async function submitBid() {
  if (!bidForm.value.bidAmount) { ElMessage.warning('请输入报价金额'); return }
  bidLoading.value = true
  try {
    await request.post('/market/bid', bidForm.value)
    ElMessage.success('报价提交成功')
    showBidDialog.value = false
    loadData()
  } catch { ElMessage.error('报价失败') }
  finally { bidLoading.value = false }
}

// ---- Map view ----
const geocodeCache = {}

async function geocode(address) {
  if (!address) return null
  if (address in geocodeCache) return geocodeCache[address]
  try {
    const res = await request.get('/common/geocode', { params: { address } })
    if (res.code === 200 && res.data?.length === 2) {
      geocodeCache[address] = res.data
      return res.data
    }
  } catch {}
  geocodeCache[address] = null
  return null
}

async function loadMapData() {
  try {
    const params = { page: 1, size: 200, goodsType: query.value.goodsType, biddingType: query.value.biddingType }
    if (activeStatus.value !== 'all') params.status = Number(activeStatus.value)
    const res = await request.get('/market/list', { params })
    const data = res.data || {}
    mapDemands.value = data.records || []
  } catch { mapDemands.value = [] }
}

// 筛选条件变化时，地图视图自动刷新
watch([() => query.value.goodsType, () => query.value.biddingType, activeStatus],
  () => { if (viewMode.value === 'map') { loadMapData().then(() => { if (marketMap) fitMapView() }) } }
)

async function switchToMap() {
  viewMode.value = 'map'
  await nextTick()
  await loadMapData()
  // 每次切到地图都重建实例，避免复用已销毁容器的旧实例
  if (infoWindow) { try { infoWindow.close() } catch {}; infoWindow = null }
  if (marketMap) {
    try { marketMap.destroy() } catch {}
    marketMap = null
  }
  mapReady.value = false
  if (window.AMap && window.AMap.Geocoder) { initMap(); return }
  if (window.AMap) { delete window.AMap }
  loadMapScript()
}

function loadMapScript() {
  const key = import.meta.env.VITE_AMAP_KEY
  const script = document.createElement('script')
  script.src = `https://webapi.amap.com/maps?v=2.0&key=${key}&plugin=AMap.Marker,AMap.Polyline,AMap.Geocoder`

  let done = false
  const finish = (fn) => {
    if (!done) { done = true; fn() }
  }

  script.onload = () => finish(initMap)
  script.onerror = () => finish(() => {
    console.error('[Map] AMap script failed to load')
    ElMessage.error('地图 SDK 加载失败，请检查网络')
    viewMode.value = 'list'
  })

  // 15s 超时兜底
  setTimeout(() => finish(() => {
    if (!mapReady.value) {
      console.error('[Map] AMap script load timed out')
      ElMessage.error('地图加载超时，请检查 API Key 或网络')
      viewMode.value = 'list'
    }
  }), 15000)

  document.head.appendChild(script)
}

function initMap() {
  try {
    const el = document.getElementById('marketMap')
    if (!el) {
      console.error('[Map] #marketMap not found in DOM')
      ElMessage.error('地图容器未就绪，请刷新重试')
      viewMode.value = 'list'
      return
    }
    marketMap = new window.AMap.Map('marketMap', {
      zoom: 5, center: [108.94, 34.26],
      features: ['bg', 'road', 'building', 'point']
    })
    fitMapView()
  } catch (e) {
    console.error('[Map] initMap error:', e)
    ElMessage.error('地图初始化失败，请检查 API Key 是否有效')
    viewMode.value = 'list'
  }
}

async function fitMapView() {
  mapReady.value = true
  const markers = []
  const lines = []
  const demandColors = ['#3b82f6', '#34d399', '#f59e0b', '#a855f7', '#06b6d4', '#f97316']

  infoWindow = new window.AMap.InfoWindow({ offset: new window.AMap.Pixel(0, -24), closeWhenClickMap: true })

  for (const [idx, d] of mapDemands.value.entries()) {
    const color = demandColors[idx % demandColors.length]
    const startLngLat = parseLngLat(d.startLngLat) || await geocode(d.startAddress) || [108.94 + Math.random() * 8, 34.26 + Math.random() * 4]
    const endLngLat = parseLngLat(d.endLngLat) || await geocode(d.endAddress) || [108.94 + Math.random() * 8, 34.26 + Math.random() * 4]

    const esc = (s) => { const el = document.createElement('span'); el.textContent = s || ''; return el.innerHTML }

    // Build info window content with action buttons (user data escaped via textContent)
    const buildContent = () => {
      const div = document.createElement('div')
      div.className = 'map-iw'
      div.innerHTML = `
        <div class="map-iw-no">${esc(d.demandNo)}</div>
        <div class="map-iw-route">${esc(shortAddr(d.startAddress))} → ${esc(shortAddr(d.endAddress))}</div>
        <div class="map-iw-meta">${esc(d.goodsType)} · ${esc(String(d.quantity))}kg</div>
      `
      const btnRow = document.createElement('div')
      btnRow.className = 'map-iw-actions'
      const detailBtn = document.createElement('span')
      detailBtn.className = 'map-iw-btn'
      detailBtn.textContent = '详情'
      detailBtn.onclick = (e) => { e.stopPropagation(); infoWindow.close(); viewDetail(d) }
      const bidBtn = document.createElement('span')
      bidBtn.className = 'map-iw-btn bid'
      bidBtn.textContent = '出价'
      bidBtn.onclick = (e) => { e.stopPropagation(); infoWindow.close(); quickBid(d) }
      if (d.status === 0) btnRow.appendChild(bidBtn)
      btnRow.appendChild(detailBtn)
      div.appendChild(btnRow)
      return div
    }

    const showInfo = (pos) => {
      infoWindow.setContent(buildContent())
      infoWindow.open(marketMap, pos)
    }

    // Pickup marker (green circle)
    const startMarker = new window.AMap.Marker({
      position: startLngLat,
      content: `<div style="width:14px;height:14px;border-radius:50%;background:#4ade80;border:2px solid #fff;box-shadow:0 0 8px #4ade80;cursor:pointer"></div>`,
      offset: new window.AMap.Pixel(-9, -9),
      title: `${d.demandNo} 提货: ${d.startAddress}`
    })
    startMarker.setLabel({ content: `<div style="background:${color};color:#fff;padding:2px 6px;border-radius:3px;font-size:10px;white-space:nowrap">${esc(shortAddr(d.startAddress))}</div>`, offset: new window.AMap.Pixel(12, -20) })
    startMarker.on('click', () => showInfo(startLngLat))
    markers.push(startMarker)

    // Delivery marker (red circle)
    const endMarker = new window.AMap.Marker({
      position: endLngLat,
      content: `<div style="width:14px;height:14px;border-radius:50%;background:#f87171;border:2px solid #fff;box-shadow:0 0 8px #f87171;cursor:pointer"></div>`,
      offset: new window.AMap.Pixel(-9, -9),
      title: `${d.demandNo} 卸货: ${d.endAddress}`
    })
    endMarker.setLabel({ content: `<div style="background:${color};color:#fff;padding:2px 6px;border-radius:3px;font-size:10px;white-space:nowrap">${esc(shortAddr(d.endAddress))}</div>`, offset: new window.AMap.Pixel(12, -20) })
    endMarker.on('click', () => showInfo(endLngLat))
    markers.push(endMarker)

    // Route line
    lines.push(new window.AMap.Polyline({
      path: [startLngLat, endLngLat],
      strokeColor: color,
      strokeWeight: 2,
      strokeOpacity: 0.5,
      strokeStyle: 'dashed',
      lineJoin: 'round'
    }))
  }

  marketMap.clearMap()
  markers.forEach(m => m.setMap(marketMap))
  lines.forEach(l => l.setMap(marketMap))
  marketMap.setFitView(null, true, [80, 80, 80, 80])
}

// Simple lat/lng parser: try "lng,lat" strings, or known-city lookup
function parseLngLat(str) {
  if (!str) return null
  const parts = String(str).split(/[,，\s]+/)
  if (parts.length >= 2) {
    const lng = parseFloat(parts[0]), lat = parseFloat(parts[1])
    if (!isNaN(lng) && !isNaN(lat) && lng > 70 && lng < 140 && lat > 15 && lat < 55) return [lng, lat]
  }
  return null
}

onMounted(() => { loadData(); loadRefPrices() })

onUnmounted(() => {
  if (marketMap) { marketMap.destroy(); marketMap = null }
})
</script>

<style scoped>
.market-page { padding: 0; }

.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.header-actions { display: flex; gap: 8px; }

.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.mb-16 { margin-bottom: 16px; }
.mt-16 { margin-top: 16px; }

/* Market stats */
.market-stats { padding: 16px 20px; display: flex; align-items: center; gap: 24px; }
.ms-item { display: flex; align-items: center; gap: 12px; flex: 1; }
.ms-icon { width: 40px; height: 40px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
.ms-info { display: flex; flex-direction: column; }
.ms-num { font-size: 20px; font-weight: 700; }
.ms-label { font-size: 11px; color: #64748b; }

/* Filter bar */
.filter-bar { padding: 14px 20px; display: flex; flex-direction: column; gap: 10px; }
.filter-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.filter-label { font-size: 12px; color: #64748b; white-space: nowrap; }
.ml-16 { margin-left: 16px; }
.chip-group { display: flex; align-items: center; gap: 6px; }
.chip { padding: 4px 14px; border-radius: 16px; font-size: 12px; color: #94a3b8; background: rgba(30,41,59,0.6); cursor: pointer; transition: all 0.2s; }
.chip:hover { background: rgba(59,130,246,0.1); }
.chip.active { background: rgba(59,130,246,0.15); color: #60a5fa; font-weight: 600; }

/* Demand grid */
.demand-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 14px; }

.demand-card {
  background: rgba(15,23,42,0.8);
  border: 1px solid rgba(51,65,85,0.5);
  border-radius: 12px;
  padding: 16px;
  transition: border-color 0.2s, transform 0.2s;
  position: relative;
  overflow: hidden;
}
.demand-card::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 3px;
  background: linear-gradient(90deg, #3b82f6, #60a5fa);
  border-radius: 12px 12px 0 0;
}
.demand-card.status-0::before { background: linear-gradient(90deg, #3b82f6, #60a5fa); }
.demand-card.status-1::before { background: linear-gradient(90deg, #f59e0b, #fbbf24); }
.demand-card.status-2::before { background: linear-gradient(90deg, #22c55e, #4ade80); }
.demand-card:hover { border-color: rgba(59,130,246,0.4); transform: translateY(-2px); }

.dd-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.dd-no { font-family: 'JetBrains Mono', monospace; font-size: 13px; font-weight: 600; color: #e2e8f0; }

.dd-route { display: flex; align-items: center; gap: 6px; margin-bottom: 10px; padding: 6px 10px; background: rgba(30,41,59,0.5); border-radius: 8px; }
.dd-from { font-size: 13px; color: #cbd5e1; }
.dd-arrow { flex-shrink: 0; }
.dd-to { font-size: 13px; color: #cbd5e1; }

.dd-meta { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.dd-goods { font-size: 12px; color: #94a3b8; }
.dd-qty { font-size: 12px; color: #94a3b8; font-family: 'JetBrains Mono', monospace; }

.dd-price-row { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 10px; }
.dd-price { display: flex; align-items: baseline; gap: 4px; }
.price-num { font-size: 22px; font-weight: 700; color: #f59e0b; font-family: 'JetBrains Mono', monospace; }
.price-unit { font-size: 12px; color: #94a3b8; }
.dd-bids { display: flex; align-items: center; gap: 4px; font-size: 11px; color: #f59e0b; }
.bidding-tag { font-size: 10px; }

.dd-time { display: flex; align-items: center; gap: 4px; font-size: 11px; color: #475569; margin-bottom: 12px; }

.dd-actions { display: flex; gap: 8px; border-top: 1px solid rgba(51,65,85,0.4); padding-top: 10px; }

/* Empty */
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 60px 0; color: #475569; }
.empty-state p { margin-top: 12px; font-size: 14px; }

/* Pagination */
.pagination-wrap { padding: 14px 20px; display: flex; justify-content: flex-end; }

/* Reference price panel */
.ref-panel { overflow: hidden; }
.ref-header { padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); font-weight: 600; font-size: 14px; color: #fff; }
.ref-grid { display: flex; gap: 16px; padding: 16px 20px; flex-wrap: wrap; }
.ref-card { flex: 1; min-width: 180px; background: rgba(30,41,59,0.5); border: 1px solid rgba(51,65,85,0.4); border-radius: 10px; padding: 14px; }
.ref-type { font-size: 13px; font-weight: 600; color: #e2e8f0; margin-bottom: 8px; }
.ref-price { display: flex; align-items: baseline; gap: 4px; margin-bottom: 6px; }
.ref-avg { font-size: 20px; font-weight: 700; color: #a78bfa; font-family: 'JetBrains Mono', monospace; }
.ref-unit { font-size: 12px; color: #64748b; }
.ref-range { display: flex; justify-content: space-between; font-size: 11px; color: #64748b; margin-bottom: 4px; }
.ref-deals { font-size: 11px; color: #475569; }

/* Dialog */
:deep(.el-input__wrapper) { background: rgba(30,41,59,0.6) !important; }
:deep(.el-select .el-input__wrapper) { background: rgba(30,41,59,0.6) !important; }

/* View toggle */
.view-toggle-bar { padding: 10px 20px; display: flex; align-items: center; }

/* Map */
.map-container { overflow: hidden; border-radius: 12px; }
.market-map { width: 100%; height: 520px; }
.map-loading-overlay { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; z-index: 1; background: rgba(15,23,42,0.9); }
</style>

<style>
/* Map info window (AMap renders outside scoped DOM) */
.map-iw { min-width: 200px; padding: 4px; }
.map-iw-no { font-size: 13px; font-weight: 700; color: #e2e8f0; margin-bottom: 6px; }
.map-iw-route { font-size: 11px; color: #94a3b8; margin-bottom: 4px; white-space: nowrap; }
.map-iw-meta { font-size: 11px; color: #64748b; margin-bottom: 10px; }
.map-iw-actions { display: flex; gap: 8px; }
.map-iw-btn { padding: 4px 14px; border-radius: 4px; font-size: 12px; cursor: pointer; background: #3b82f6; color: #fff; border: none; display: inline-block; }
.map-iw-btn.bid { background: #f59e0b; }
.map-iw-btn:hover { opacity: 0.85; }

.amap-info-content { background: #1e293b !important; border-radius: 8px !important; padding: 10px 14px !important; border: 1px solid #334155 !important; box-shadow: 0 4px 16px rgba(0,0,0,.5) !important; }
.amap-info-sharpest { border-top-color: #1e293b !important; }
</style>
