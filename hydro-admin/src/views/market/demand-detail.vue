<template>
  <div class="page" v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Document /></el-icon>
        需求详情
      </h2>
      <el-button @click="$router.back()" :icon="ArrowLeft">返回</el-button>
    </div>

    <el-empty v-if="!demand && !loading" description="需求不存在或已被删除">
      <el-button type="primary" @click="$router.push('/market/hall')">返回市场大厅</el-button>
    </el-empty>

    <template v-if="demand">
      <!-- 需求基本信息 -->
      <div class="glass-card">
        <div class="card-header">
          <span>{{ demand.demandNo }}</span>
          <div class="header-tags">
            <el-tag :type="statusType(demand.status)" size="small">{{ statusLabel(demand.status) }}</el-tag>
            <el-tag v-if="demand.biddingType === 1" type="warning" size="small" effect="plain">公开竞价</el-tag>
            <el-tag v-else type="success" size="small" effect="plain">一口价</el-tag>
          </div>
        </div>
        <div class="card-body">
          <el-descriptions :column="2" border class="dark-descriptions">
            <el-descriptions-item label="货物类型">
              <span class="goods-badge" :class="demand.goodsType">{{ demand.goodsType }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="数量">
              <span class="highlight-value">{{ demand.quantity }} kg</span>
            </el-descriptions-item>
            <el-descriptions-item label="提货地址" :span="2">
              <div class="address-row">
                <el-icon color="#34d399"><Location /></el-icon>
                <span>{{ demand.startAddress }}</span>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="卸货地址" :span="2">
              <div class="address-row">
                <el-icon color="#f87171"><Location /></el-icon>
                <span>{{ demand.endAddress }}</span>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="装货时间">{{ formatTime(demand.expectTimeStart) }}</el-descriptions-item>
            <el-descriptions-item label="送达时间">{{ formatTime(demand.expectTimeEnd) }}</el-descriptions-item>
            <el-descriptions-item label="预算金额" v-if="demand.budgetAmount">
              <span class="price-value">¥{{ demand.budgetAmount }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="报价数" v-if="bidCount !== null">
              <span class="bid-count">{{ bidCount }} 条报价</span>
            </el-descriptions-item>
            <el-descriptions-item label="发布时间">{{ formatTime(demand.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="备注" v-if="demand.remark">{{ demand.remark }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </div>

      <!-- 路线地图 -->
      <div class="glass-card mt-16" v-if="demand.startAddress && demand.endAddress">
        <div class="card-header">
          <span><el-icon><Location /></el-icon> 路线预览</span>
        </div>
        <div class="card-body" style="position:relative">
          <div v-if="!routeMapReady" class="route-map-loading">
            <el-icon :size="24" color="#64748b"><Loading /></el-icon>
            <span>地图加载中...</span>
          </div>
          <div id="routeMap" class="route-map"></div>
        </div>
      </div>

      <!-- 市场参考价 -->
      <div class="glass-card mt-16" v-if="refPrice && demand.status === 0">
        <div class="card-header">
          <span><el-icon><TrendCharts /></el-icon> 市场参考价</span>
        </div>
        <div class="card-body">
          <div class="ref-price-grid">
            <div class="ref-price-item">
              <div class="ref-label">均价</div>
              <div class="ref-value">¥{{ refPrice.avgPrice }}</div>
            </div>
            <div class="ref-price-item">
              <div class="ref-label">最低价</div>
              <div class="ref-value" style="color: #4ade80">¥{{ refPrice.minPrice }}</div>
            </div>
            <div class="ref-price-item">
              <div class="ref-label">最高价</div>
              <div class="ref-value" style="color: #f87171">¥{{ refPrice.maxPrice }}</div>
            </div>
            <div class="ref-price-item">
              <div class="ref-label">近30天成交</div>
              <div class="ref-value">{{ refPrice.dealCount }} 笔</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 推荐运力 -->
      <div class="glass-card mt-16" v-if="recommended.length > 0">
        <div class="card-header">
          <span><el-icon><Star /></el-icon> 智能推荐运力</span>
          <el-tag size="small" type="warning" effect="plain">按距离/车型/信用匹配</el-tag>
        </div>
        <div class="card-body">
          <div class="rec-list">
            <div class="rec-item" v-for="r in recommended" :key="r.tenantId">
              <div class="rec-left">
                <span class="rec-name">{{ r.tenantName }}</span>
                <span class="rec-type">{{ r.enterpriseType || '承运方' }}</span>
              </div>
              <div class="rec-right">
                <el-progress :percentage="r.matchScore" :stroke-width="6" :color="r.matchScore >= 80 ? '#4ade80' : r.matchScore >= 60 ? '#fbbf24' : '#f87171'" style="width:100px" />
                <span class="rec-level" :style="{ color: r.matchScore >= 80 ? '#4ade80' : '#fbbf24' }">{{ r.matchLevel || r.matchScore + '%' }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 报价操作区 -->
      <div class="glass-card mt-16" v-if="demand.status === 0">
        <div class="card-header">
          <span><el-icon><Money /></el-icon> {{ demand.biddingType === 1 ? '参与竞价' : '一口价接单' }}</span>
        </div>
        <div class="card-body">
          <el-form :model="bidForm" label-width="100px" class="dark-form" style="max-width: 500px">
            <el-form-item label="报价金额">
              <el-input-number
                v-model="bidForm.bidAmount"
                :min="0"
                :precision="2"
                :controls="false"
                style="width: 200px"
                placeholder="请输入金额"
              />
              <span class="form-hint">元</span>
            </el-form-item>
            <el-form-item label="备注说明">
              <el-input v-model="bidForm.remark" type="textarea" :rows="2" placeholder="补充说明（选填）" style="width: 400px" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" @click="handleBid" :loading="bidLoading">
                {{ bidLoading ? '提交中...' : (demand.biddingType === 1 ? '提交报价' : '一口价接单') }}
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, computed, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Document, ArrowLeft, Location, TrendCharts, Money, Star, Loading } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const route = useRoute()
const userStore = useUserStore()
const currentTenantId = computed(() => userStore.userInfo?.tenantId)
const loading = ref(false)
const demand = ref(null)
const bidCount = ref(null)
const refPrice = ref(null)
const recommended = ref([])
const bidForm = reactive({ bidAmount: 0, remark: '' })
const bidLoading = ref(false)
const routeMapReady = ref(false)
let routeMap = null

const statusMap = { '-1': '草稿', '0': '待匹配', '1': '选标中', '2': '已达成', '9': '已过期' }
const statusTypeMap = { '-1': 'info', '0': '', '1': 'warning', '2': 'success', '9': 'info' }
function statusLabel(s) { return statusMap[String(s)] || '未知' }
function statusType(s) { return statusTypeMap[String(s)] || 'info' }
function formatTime(t) { return t ? t.replace('T', ' ').substring(0, 19) : '-' }

async function loadDetail() {
  loading.value = true
  try {
    const res = await request.get(`/market/${route.params.id}`)
    const data = res.data || {}
    demand.value = data.demand
    bidCount.value = data.bidCount !== undefined ? data.bidCount : null
  } catch {
    ElMessage.error('加载需求详情失败')
  } finally {
    loading.value = false
  }
}

async function handleBid() {
  if (!bidForm.bidAmount) {
    ElMessage.warning('请输入报价金额')
    return
  }
  bidLoading.value = true
  try {
    await request.post('/market/bid', {
      demandId: demand.value.id,
      bidAmount: bidForm.bidAmount,
      remark: bidForm.remark
    })
    ElMessage.success('报价提交成功')
    bidForm.bidAmount = 0
    bidForm.remark = ''
    loadDetail()
  } catch {
    ElMessage.error('报价失败，请稍后重试')
  } finally {
    bidLoading.value = false
  }
}

function parseLngLat(str) {
  if (!str) return null
  const parts = String(str).split(/[,，\s]+/)
  if (parts.length >= 2) {
    const lng = parseFloat(parts[0]), lat = parseFloat(parts[1])
    if (!isNaN(lng) && !isNaN(lat) && lng > 70 && lng < 140 && lat > 15 && lat < 55) return [lng, lat]
  }
  return null
}

async function geocodeRouteAddress(address) {
  if (!address) return null
  try {
    const res = await request.get('/common/geocode', { params: { address } })
    if (res.code === 200 && res.data?.length === 2) return res.data
  } catch {}
  return null
}

function loadAMapScript() {
  return new Promise((resolve, reject) => {
    if (window.AMap && window.AMap.Geocoder) { resolve(); return }
    if (window.AMap) { delete window.AMap }
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${import.meta.env.VITE_AMAP_KEY}&plugin=AMap.Geocoder`
    script.onload = () => resolve()
    script.onerror = () => reject(new Error('AMap load failed'))
    document.head.appendChild(script)
  })
}

async function initRouteMap() {
  if (!demand.value?.startAddress || !demand.value?.endAddress) return
  try {
    await loadAMapScript()
    // wait for Vue to render the routeMap div after demand is populated
    await nextTick()
    await nextTick()
    const el = document.getElementById('routeMap')
    if (!el) { console.warn('[RouteMap] #routeMap not found'); return }

    routeMap = new window.AMap.Map('routeMap', {
      zoom: 5, center: [108.94, 34.26],
      features: ['bg', 'road', 'building', 'point']
    })

    const startLngLat = parseLngLat(demand.value.startLngLat) || await geocodeRouteAddress(demand.value.startAddress) || [108.94 + Math.random() * 3, 34.26 + Math.random() * 2]
    const endLngLat = parseLngLat(demand.value.endLngLat) || await geocodeRouteAddress(demand.value.endAddress) || [108.94 + Math.random() * 3, 34.26 + Math.random() * 2]

    new window.AMap.Marker({
      position: startLngLat,
      content: '<div style="width:12px;height:12px;border-radius:50%;background:#4ade80;border:2px solid #fff;box-shadow:0 0 6px #4ade80"></div>',
      offset: new window.AMap.Pixel(-8, -8)
    }).setMap(routeMap)

    new window.AMap.Marker({
      position: endLngLat,
      content: '<div style="width:12px;height:12px;border-radius:50%;background:#f87171;border:2px solid #fff;box-shadow:0 0 6px #f87171"></div>',
      offset: new window.AMap.Pixel(-8, -8)
    }).setMap(routeMap)

    new window.AMap.Polyline({
      path: [startLngLat, endLngLat],
      strokeColor: '#3b82f6', strokeWeight: 2, strokeOpacity: 0.6,
      strokeStyle: 'dashed', lineJoin: 'round'
    }).setMap(routeMap)

    routeMap.setFitView(null, true, [60, 60, 60, 60])
    routeMapReady.value = true
  } catch (e) {
    console.warn('[RouteMap] init failed:', e)
  }
}

onMounted(async () => {
  await loadDetail()
  await initRouteMap()
  // Load recommended carriers — only the demand publisher can see them
  const isOwner = currentTenantId.value && demand.value?.tenantId === currentTenantId.value
  if (isOwner && demand.value?.id && demand.value?.status === 0) {
    try {
      const recRes = await request.get(`/market/recommend?demandId=${demand.value.id}`)
      recommended.value = recRes.data || []
    } catch { /* silent */ }
  }
  if (demand.value?.goodsType) {
    try {
      const res = await request.get('/market/reference-price', { params: { days: 30 } })
      const prices = res.data || []
      refPrice.value = prices.find(p => p.goodsType === demand.value.goodsType) || null
    } catch { /* silent */ }
  }
})

onUnmounted(() => {
  if (routeMap) { routeMap.destroy(); routeMap = null }
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title {
  font-size: 22px; font-weight: 700; color: #fff;
  display: flex; align-items: center; gap: 10px; margin: 0;
}
.page-title .el-icon { color: #3b82f6; }
.mt-16 { margin-top: 16px; }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px; gap: 8px;
}
.card-body { padding: 16px 20px; }
.header-tags { display: flex; gap: 8px; }

/* Dark descriptions */
.dark-descriptions :deep(.el-descriptions__label) {
  background: rgba(30, 41, 59, 0.5);
  color: #94a3b8 !important;
}
.dark-descriptions :deep(.el-descriptions__content) {
  background: rgba(15, 23, 42, 0.6);
  color: #e2e8f0 !important;
}
.dark-descriptions :deep(.el-descriptions__body), :deep(.el-descriptions__cell) {
  border-color: rgba(51, 65, 85, 0.5) !important;
}

.goods-badge {
  display: inline-block;
  padding: 2px 10px; border-radius: 4px;
  font-size: 12px; font-weight: 600;
}
.goods-badge.液氢 { background: rgba(59,130,246,0.2); color: #60a5fa; }
.goods-badge.LNG { background: rgba(251,191,36,0.2); color: #fbbf24; }
.goods-badge.高压气氢 { background: rgba(52,211,153,0.2); color: #34d399; }

.highlight-value { font-size: 18px; font-weight: 700; color: #60a5fa; }
.price-value { font-size: 16px; font-weight: 700; color: #fbbf24; }
.bid-count { color: #60a5fa; font-weight: 500; }

.address-row { display: flex; align-items: center; gap: 8px; color: #cbd5e1; }

/* Reference price grid */
.ref-price-grid { display: flex; gap: 32px; }
.ref-price-item { text-align: center; }
.ref-label { font-size: 12px; color: #64748b; margin-bottom: 4px; }
.ref-value { font-size: 20px; font-weight: 700; color: #e2e8f0; }

.form-hint { margin-left: 8px; font-size: 13px; color: #94a3b8; }

/* Recommended carriers */
.rec-list { display: flex; flex-direction: column; gap: 10px; }
.rec-item { display: flex; align-items: center; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid rgba(51,65,85,0.2); }
.rec-item:last-child { border-bottom: none; }
.rec-left { display: flex; flex-direction: column; gap: 2px; }
.rec-name { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.rec-type { font-size: 11px; color: #64748b; }
.rec-right { display: flex; align-items: center; gap: 8px; }
.rec-level { font-size: 12px; font-weight: 600; }

/* Dark form */
.dark-form :deep(.el-form-item__label) { color: #cbd5e1; }
.dark-form :deep(.el-input__wrapper) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: none;
}
.dark-form :deep(.el-input__wrapper:hover) { border-color: #3b82f6; }
.dark-form :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
.dark-form :deep(.el-input__inner) { color: #e2e8f0; }
.dark-form :deep(.el-input__inner::placeholder) { color: #64748b; }
.dark-form :deep(.el-textarea__inner) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
  color: #e2e8f0;
}
.dark-form :deep(.el-textarea__inner:focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
.dark-form :deep(.el-input-number .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }

/* Route map */
.route-map { width: 100%; height: 280px; border-radius: 8px; }
.route-map-loading { position: absolute; inset: 16px 20px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; z-index: 1; background: rgba(15,23,42,0.7); border-radius: 8px; color: #64748b; font-size: 13px; }
</style>
