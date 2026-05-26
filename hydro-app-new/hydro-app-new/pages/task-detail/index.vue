<template>
  <view class="page">
    <view v-if="task">
      <view class="row-bt px-16 mb-12" style="position:relative;z-index:1">
        <text class="task-no">{{ task.displayNo || task.orderNo }}</text>
        <view class="tag" :class="'tag-'+statusClass(task.stateMachine)">{{ statusLabel(task.stateMachine) }}</view>
      </view>

      <!-- Map -->
      <view class="card" style="margin:0 16px 12px;padding:8px">
        <view v-if="!mapReady" style="width:100%;height:240px;border-radius:10px;background:rgba(30,41,59,0.25);display:flex;flex-direction:column;align-items:center;justify-content:center"><text style="font-size:32px">🗺️</text><text class="text-aux mt-8">加载中...</text></view>
        <view v-else-if="mapError" style="width:100%;height:240px;border-radius:10px;background:rgba(30,41,59,0.25);display:flex;flex-direction:column;align-items:center;justify-content:center"><text style="font-size:32px">🗺️</text><text class="text-aux mt-8">地图加载失败</text></view>
        <map v-else class="trajectory-map" :latitude="mapCenter.lat" :longitude="mapCenter.lng" :markers="markers" :polyline="polyline" :scale="mapScale" :show-location="true" :include-points="includePoints" enable-zoom="true" enable-scroll="true" @markertap="onMarkerTap" @error="mapError=true" style="height:240px"></map>
        <view v-if="mapReady && !mapError" class="row g-16" style="justify-content:center;padding:8px 4px 0">
          <view class="row g-4 tappable" @tap="focusStart"><view style="width:8px;height:8px;border-radius:50%;background:var(--green)"></view><text class="text-micro">起点</text></view>
          <view class="row g-4 tappable" @tap="focusEnd"><view style="width:8px;height:8px;border-radius:50%;background:var(--red)"></view><text class="text-micro">终点</text></view>
          <view class="row g-4 tappable" @tap="fitRoute"><view style="width:14px;height:2px;background:var(--accent)"></view><text class="text-micro">轨迹</text></view>
        </view>
      </view>

      <!-- 单号 + 二维码 -->
      <view class="px-16 mb-12">
        <text class="text-micro mb-8" style="display:block">订单单号</text>
        <view style="display:flex;align-items:center;gap:12px">
          <view style="flex:1">
            <text class="data-md" style="color:var(--accent-text);display:block">{{ task.displayNo || task.orderNo }}</text>
            <text class="text-micro mt-4" style="display:block;color:var(--text-tertiary)">出示此单号供对方扫码</text>
          </view>
          <image :src="'https://api.qrserver.com/v1/create-qr-code/?size=120x120&data=' + (task.orderNo || '')" mode="aspectFit" style="width:80px;height:80px;border-radius:8px;background:#fff;padding:4px" />
        </view>
      </view>

      <!-- Cargo -->
      <view class="px-16 mb-12">
        <text class="text-micro mb-6" style="display:block">货物信息</text>
        <text class="text-aux">{{ task.cargoDesc || task.goodsType || task.goodsName || '暂无' }}</text>
        <text v-if="task.cargoWeight" class="text-micro mt-4" style="display:block">{{ task.cargoWeight }} kg</text>
        <text class="text-micro mt-6" style="display:block;color:var(--text-tertiary)">订单号: {{ task.orderNo }}</text>
      </view>

      <!-- Route -->
      <view class="px-16 mb-16">
        <text class="text-micro mb-8" style="display:block">路线信息</text>
        <view v-if="task.startAddress || task.endAddress">
          <view class="r-row"><view style="width:8px;height:8px;border-radius:50%;background:var(--green);flex-shrink:0"></view><text class="text-aux ml-10">{{ task.startAddress || '装货地' }}</text></view>
          <view style="width:1px;height:16px;background:var(--divider);margin-left:3px"></view>
          <view class="r-row"><view style="width:8px;height:8px;border-radius:50%;background:var(--red);flex-shrink:0"></view><text class="text-aux ml-10">{{ task.endAddress || '卸货地' }}</text></view>
        </view>
        <text v-else class="text-aux" style="color:var(--text-tertiary)">暂无路线信息</text>
      </view>

      <!-- Node Timeline -->
      <view class="px-16 mb-16" v-if="nodeLogs.length">
        <text class="text-micro mb-8" style="display:block">状态时间轴</text>
        <view class="timeline">
          <view v-for="n in nodeLogs" :key="n.id" class="tl-item">
            <view class="tl-dot" :class="n.stateMachine==='DISPATCHED'?'yellow':n.stateMachine==='LOADING'||n.stateMachine==='UNLOADING'?'blue':'green'"></view>
            <text class="text-micro" style="font-weight:600;display:block">{{ n.stateName || n.stateMachine }}</text>
            <text class="text-micro" style="display:block;color:var(--text-tertiary)">{{ fmtTime(n.createTime) }}</text>
            <text class="text-micro" style="display:block;color:var(--text-tertiary)" v-if="n.location">{{ n.location }}</text>
          </view>
        </view>
      </view>

      <!-- GPS list -->
      <view class="px-16 mb-16" v-if="gpsPoints.length">
        <text class="text-micro mb-8" style="display:block">GPS 轨迹 ({{ gpsPoints.length }} 点)</text>
        <scroll-view scroll-y style="max-height:160px">
          <view class="gps-row" v-for="(p,i) in gpsPoints.slice(0,20)" :key="i"><text class="text-micro" style="width:44px">{{ p.time }}</text><text class="text-micro" style="flex:1">{{ (p.lat||0).toFixed(4) }}, {{ (p.lng||0).toFixed(4) }}</text><text class="text-micro text-accent" style="font-weight:600" v-if="p.speed!=null">{{ p.speed }} km/h</text></view>
        </scroll-view>
      </view>

<!-- Actions - 司机: UNLOADING -->
      <view class="px-16 mb-8" v-if="isDriver && task.stateMachine==='UNLOADING'" style="display:flex;gap:8px">
        <view class="btn-primary" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center" @tap="showQr = true">出示二维码</view>
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:rgba(244,63,94,0.2);color:var(--red)" @tap="reportException">异常上报</view>
      </view>
      <!-- Actions - 司机: LOADING/ON_WAY -->
      <view class="px-16 mb-8" v-if="isDriver && (task.stateMachine==='LOADING' || task.stateMachine==='ON_WAY')" style="display:flex;gap:8px">
        <view class="btn-primary" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center" @tap="openNav">一键导航</view>
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:rgba(244,63,94,0.2);color:var(--red)" @tap="reportException">异常上报</view>
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:var(--border-active);color:var(--accent-text)" @tap="drvScan">扫码</view>
      </view>
      <!-- Actions - 司机: DISPATCHED -->
      <view class="px-16 mb-8" v-if="isDriver && task.stateMachine==='DISPATCHED'" style="display:flex;gap:8px">
        <view class="btn-primary" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center" @tap="openNav">一键导航</view>
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:rgba(244,63,94,0.2);color:var(--red)" @tap="reportException">异常上报</view>
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:var(--border-active);color:var(--accent-text)" @tap="showQr=true">二维码</view>
      </view>
      <!-- 已完成: 下载合同/回单 -->
      <view class="px-16 mb-16" v-if="task.stateMachine==='FINISHED'" style="display:flex;gap:8px">
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:var(--border-active);color:var(--accent-text)" @tap="downloadFile('contract')">合同</view>
        <view class="btn-outline" style="flex:1;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;border-color:var(--border-active);color:var(--accent-text)" @tap="downloadFile('receipt')">回单</view>
      </view>
      </view>
      <!-- 二维码放大弹窗 -->
      <view class="sheet-mask" v-if="showQr" @tap="showQr=false">
        <view class="sheet" @tap.stop style="display:flex;flex-direction:column;align-items:center;padding:40px 20px">
          <text class="section-title-sm mb-16" style="display:block;text-align:center">{{ task.displayNo || task.orderNo }}</text>
          <image :src="'https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=' + (task.orderNo || '')" mode="aspectFit" style="width:260px;height:260px;border-radius:12px;background:#fff;padding:12px" />
          <text class="text-micro mt-16" style="display:block;text-align:center;color:var(--text-tertiary)">请对方扫码验证</text>
          <view class="btn-ghost mt-16" style="height:44px;width:100%;font-size:14px;display:flex;align-items:center;justify-content:center" @tap="showQr=false">关闭</view>
        </view>
      </view>

      <!-- Actions - 仓管 -->
      <view class="px-16" v-if="isWarehouse && canWareAct" style="display:flex;gap:8px">
        <view class="btn-ghost" style="flex:0.85;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;gap:6px;padding:0 8px" @tap="whScan" :style="{borderColor:task._scanned?'var(--green)':'var(--border)'}"><image src="/static/icons/icon-scan.svg" mode="aspectFit" style="width:14px;height:14px;opacity:0.7;flex-shrink:0" /><text>{{ task._scanned?'已验证':'扫码' }}</text></view>
        <view class="btn-ghost" style="flex:0.85;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center;gap:6px;padding:0 8px" @tap="whPhoto" :style="{borderColor:task._photo?'var(--green)':'var(--border)'}"><image src="/static/icons/icon-photo.svg" mode="aspectFit" style="width:14px;height:14px;opacity:0.7;flex-shrink:0" /><text>{{ task._photo?'已拍照':'拍照' }}</text></view>
        <view class="btn-primary" style="flex:1.3;height:44px;font-size:14px;display:flex;align-items:center;justify-content:center" @tap="whConfirm"><text>{{ task.stateMachine==='DISPATCHED'?'装货完成':'确认签收' }}</text></view>
      </view>
    </view>
    <view v-else class="empty-state"><text class="empty-text">加载中...</text></view>

    <!-- 拍照选择弹窗 -->
    <view class="sheet-mask" v-if="_photoSheet.show" @tap="_photoSheet.show=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">{{ _photoSheet.title }}</text>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="_photoSheet.cb1"><image src="/static/icons/icon-photo.svg" mode="aspectFit" style="width:16px;height:16px;flex-shrink:0" /><text>拍照</text></view>
        <view class="btn-ghost" style="height:44px;font-size:14px;margin-bottom:10px;display:flex;align-items:center;justify-content:center" @tap="_photoSheet.cb2">手动备注</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="_photoSheet.show=false">取消</text>
      </view>
    </view>
    <!-- 扫码选择弹窗 -->
    <view class="sheet-mask" v-if="_scanSheet.show" @tap="_scanSheet.show=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">{{ _scanSheet.title }}</text>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="_scanSheet.cb1"><image src="/static/icons/icon-scan.svg" mode="aspectFit" style="width:16px;height:16px;flex-shrink:0" /><text>扫码</text></view>
        <view class="btn-ghost" style="height:44px;font-size:14px;margin-bottom:10px;display:flex;align-items:center;justify-content:center" @tap="_scanSheet.cb2">输入订单号</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="_scanSheet.show=false">取消</text>
      </view>
    </view>
    <!-- 手动输入弹窗 -->
    <view class="sheet-mask" v-if="_manSheet.show" @tap="_manSheet.show=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:16px">{{ _manSheet.title }}</text>
        <view class="remark-box mb-16"><textarea v-model="_manSheet.val" class="remark-input" :placeholder="_manSheet.ph" placeholder-style="color:#475569" :maxlength="20" /></view>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="_manSheet.cb(_manSheet.val||'')">确定</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="_manSheet.show=false">取消</text>
      </view>
    </view>
  </view>
</template>

<script>
import request from '@/common/request.js'
import { findCity } from '@/common/mock.js'
import { uploadPhoto } from '@/common/upload.js'
import { haversine, validateRange, fmtDistance } from '@/common/gps.js'
const SM={DISPATCHED:'待执行',LOADING:'装货中',ON_WAY:'运输中',UNLOADING:'卸货中',FINISHED:'已完成'}
const SC={DISPATCHED:'pending',LOADING:'doing',ON_WAY:'doing',UNLOADING:'doing',FINISHED:'done'}

export default {
  data() { var rc=''; try { rc=JSON.parse(uni.getStorageSync('userInfo')||'{}').roleCode||'' } catch{}; return { task:null,taskId:null,nodeLogs:[],gpsPoints:[],markers:[],polyline:[],mapError:false,mapCenter:{lat:31.0,lng:118.0},mapReady:false,mapScale:8,includePoints:[],_sc:null,_ec:null,_whPhoto:null,_role:rc,_scanSheet:{show:false},_manSheet:{show:false},_photoSheet:{show:false},showQr:false } },
  computed: {
    isDriver() { return this._role === 'DRIVER' },
    isWarehouse() { return this._role === 'STORAGE_ADMIN' || this._role === 'ADMIN' || this._role === 'REFUELING_STATION' },
    canWareAct() { return this.task && (this.task.stateMachine === 'DISPATCHED' || this.task.stateMachine === 'UNLOADING') },
    drvAct() { return this.task && ['DISPATCHED','LOADING','ON_WAY','UNLOADING'].includes(this.task.stateMachine) },
    drvLabel() { var m={DISPATCHED:'装货确认',LOADING:'发车确认',ON_WAY:'到达卸货',UNLOADING:'确认签收'}; return m[this.task.stateMachine]||'操作' },
  },
  async onLoad(o) { this.taskId=o.id; await this.loadDetail(); await this.loadGps(); this.buildMap(this.task, this.gpsPoints); this.mapReady = true },
  methods: {
    statusLabel(s){return SM[s]||s}, statusClass(s){return SC[s]||'default'},fmtTime(t){if(!t)return"";var d=new Date(t);return(d.getMonth()+1)+"/"+d.getDate()+" "+String(d.getHours()).padStart(2,"0")+":"+String(d.getMinutes()).padStart(2,"0")},
    buildMap(task, pts) {
      var sc = null, ec = null
      var slng = parseFloat(task.startLng), slat = parseFloat(task.startLat)
      var elng = parseFloat(task.endLng), elat = parseFloat(task.endLat)
      if (!isNaN(slng) && !isNaN(slat) && !(slng === 0 && slat === 0)) sc = [slng, slat]
      else if (task.startLngLat) { var sp = task.startLngLat.split(','); sc = [parseFloat(sp[0]), parseFloat(sp[1])] }
      else sc = findCity(task.startAddress)
      if (!isNaN(elng) && !isNaN(elat) && !(elng === 0 && elat === 0)) ec = [elng, elat]
      else if (task.endLngLat) { var ep = task.endLngLat.split(','); ec = [parseFloat(ep[0]), parseFloat(ep[1])] }
      else ec = findCity(task.endAddress)
      if (!sc || !ec) { this.markers = []; this.polyline = []; return }
      var slat = sc[1], slng = sc[0]
      var elat = ec[1], elng = ec[0]
      this._sc = { lat: slat, lng: slng }
      this._ec = { lat: elat, lng: elng }
      this.mapCenter = { lat: (slat + elat) / 2, lng: (slng + elng) / 2 }
      this.includePoints = [
        { latitude: slat, longitude: slng },
        { latitude: elat, longitude: elng }
      ]
      var mk = [
        { id: 1, latitude: slat, longitude: slng, width: 22, height: 36, iconPath: '/static/marker-start.png' },
        { id: 2, latitude: elat, longitude: elng, width: 22, height: 36, iconPath: '/static/marker-end.png' }
      ]
      // 轨迹线 — 起点和终点必须精确对接 Marker
      var plPts = []
      if (pts && pts.length >= 2) {
        // GPS 真实点，过滤无效坐标
        plPts = pts
          .filter(function(p) { return p.lat && p.lng && !isNaN(p.lat) && !isNaN(p.lng) && p.lat !== 0 && p.lng !== 0 })
          .map(function(p) { return { latitude: p.lat, longitude: p.lng } })
        // 确保首尾精确对齐
        if (plPts.length >= 2) {
          plPts[0] = { latitude: slat, longitude: slng }
          plPts[plPts.length - 1] = { latitude: elat, longitude: elng }
        }
      }
      if (plPts.length < 2) {
        // 插值生成平滑直线
        var steps = 10
        for (var i = 0; i <= steps; i++) {
          var f = i / steps
          plPts.push({ latitude: slat + (elat - slat) * f, longitude: slng + (elng - slng) * f })
        }
      }
      var pl = [{ points: plPts, color: '#6366f1', width: 6 }]
      this.markers = mk
      this.polyline = pl
    },
    async loadDetail() {
      try {
        var r = await request.get('/order/' + this.taskId + '/detail')
        var d = r.data || {}
        this.task = d.order || d
        this.nodeLogs = d.nodeLogs || []
      } catch {
        this.task = { orderNo: 'HY-ORD-20260601003', cargoDesc: '液氢 300kg', startAddress: '杭州市萧山区', endAddress: '上海市嘉定区', stateMachine: 'ON_WAY' }
      }
      // 没有坐标时从地址反查
      if ((!this.task.startLng || parseFloat(this.task.startLng) === 0) && this.task.startAddress) {
        var c = findCity(this.task.startAddress)
        if (c) { this.task.startLng = c[0]; this.task.startLat = c[1] }
      }
      if ((!this.task.endLng || parseFloat(this.task.endLng) === 0) && this.task.endAddress) {
        var c2 = findCity(this.task.endAddress)
        if (c2) { this.task.endLng = c2[0]; this.task.endLat = c2[1] }
      }
    },
    async loadGps() {
      var pts = []
      try {
        var deviceId = 'GPS-' + ((this.task || {}).plateNo || (this.task || {}).vehiclePlate || '001')
        var r = await request.get('/iot/tsdb/gps', { params: { deviceId: deviceId, startTime: '-30m' } })
        var raw = Array.isArray(r.data) ? r.data : ((r.data || {}).records || [])
        pts = raw.slice(0, 30).map(function(p) {
          return { time: (p.timestamp || p.gpsTime || '').substring(11, 16), lat: p.latitude || p.lat, lng: p.longitude || p.lng, speed: p.speed }
        })
      } catch {}
      if (!pts.length) {
        var sc = findCity((this.task || {}).startAddress) || [118.78, 32.04]
        var ec = findCity((this.task || {}).endAddress) || [121.47, 31.23]
        for (var i = 5; i >= 0; i--) {
          var d = new Date(Date.now() - i * 300000)
          var f = 1 - i / 6
          pts.push({
            time: String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0'),
            lng: sc[0] + (ec[0] - sc[0]) * f + (Math.random() - 0.5) * 0.05,
            lat: sc[1] + (ec[1] - sc[1]) * f + (Math.random() - 0.5) * 0.05,
            speed: 55 + Math.floor(Math.random() * 30)
          })
        }
      }
      this.gpsPoints = pts
    },
    // ---- 共用操作选择弹窗 ----
    showScanSheet() {
      var self = this
      this._scanSheet = {
        show: true, title: '选择验证方式',
        cb1: function() { self._scanSheet.show = false; uni.scanCode({ success: function(r) { if (r.result && r.result.includes(self.task.orderNo)) { self.task._scanned = true; uni.showToast({title:'扫码验证通过',icon:'success',duration:500}); setTimeout(function(){ self._scanSheet.show = false }, 600) } else { uni.showToast({title:'不匹配',icon:'none'}) } }, fail: function() { uni.showToast({title:'扫码取消',icon:'none'}) } }) },
        cb2: function() { self._scanSheet.show = false; self._manSheet = { show: true, title: '输入订单号', ph: '输入内部订单号后4位', val: '', cb: function(v) { var ref = (self.task.orderNo || '').slice(-4); if (v && ref === v) { self.task._scanned = true; uni.showToast({title:'验证通过',icon:'success',duration:500}); setTimeout(function(){ self._manSheet.show = false }, 600) } else { uni.showToast({title:'验证失败',icon:'none'}) } } } }
      }
    },
    // ---- 司机操作 ----
    drvScan() { this.showScanSheet() },
    drvPhoto() { var self = this; this._photoSheet = { show: true, title: '现场拍照', cb1: function() { self._photoSheet.show = false; uni.chooseImage({ count: 1, sizeType: ['compressed'], sourceType: ['camera', 'album'], success: function(res) { self.task._photo = res.tempFilePaths[0]; uni.showToast({ title: '拍照完成', icon: 'success' }) }, fail: function() { self._manSheet = { show: true, title: '无法拍照', ph: '请输入无法拍照的原因', val: '', cb: function(v) { if (v) { self.task._photo = '__manual__'; self.task._photoNote = v; uni.showToast({title:'已记录备注',icon:'success'}) }; self._manSheet.show = false } } } }) }, cb2: function() { self._photoSheet.show = false; self._manSheet = { show: true, title: '手动备注', ph: '请输入无法拍照的原因', val: '', cb: function(v) { if (v) { self.task._photo = '__manual__'; self.task._photoNote = v; uni.showToast({title:'已记录备注',icon:'success'}) }; self._manSheet.show = false } } } } },
    downloadFile(type) {
      var token = uni.getStorageSync('token') || ''
      var label = type === 'contract' ? '合同' : '回单'
      uni.downloadFile({
        url: 'http://10.0.2.2:8080/api/order/' + type + '/' + this.taskId,
        header: { 'Authorization': 'Bearer ' + token },
        success: function(res) {
          if (res.statusCode === 200) {
            uni.openDocument({ filePath: res.tempFilePath, showMenu: true })
          } else {
            uni.showToast({ title: label + '暂未生成', icon: 'none' })
          }
        },
        fail: function() { uni.showToast({ title: '下载失败', icon: 'none' }) }
      })
    },
    openNav() {
      var elat = parseFloat(this.task.endLat) || (this._ec ? this._ec.lat : 0)
      if (!elng || !elat) { uni.showToast({ title: '暂无目的地坐标', icon: 'none' }); return }
      var name = this.task.endAddress || '目的地'
      uni.openLocation({ latitude: elat, longitude: elng, name: name, scale: 16, fail: function(e) { console.log('[openNav] fail:', JSON.stringify(e)); uni.showToast({title:'地图打开失败',icon:'none'}) } })
    },
    reportException(){uni.navigateTo({url:'/pages/exception/index?orderId='+this.taskId+'&orderNo='+(this.task.orderNo||'')})},
    // ---- 仓管操作 ----
    whScan() { var self = this; this._scanSheet = { show: true, title: '选择验证方式', cb1: function() { self._scanSheet.show = false; uni.scanCode({ success: function(r) { if (r.result && r.result.includes(self.task.orderNo)) { self.task._scanned = true; uni.showToast({title:'扫码验证通过',icon:'success'}) } else { uni.showToast({title:'不匹配',icon:'none'}) } }, fail: function() { uni.showToast({title:'扫码取消',icon:'none'}) } }) }, cb2: function() { self._scanSheet.show = false; self._manSheet = { show: true, title: '输入订单号', ph: '输入内部订单号后4位', val: '', cb: function(v) { var ref = (self.task.orderNo || '').slice(-4); if (v && ref === v) { self.task._scanned = true; uni.showToast({title:'验证通过',icon:'success',duration:500}); setTimeout(function(){ self._manSheet.show = false }, 600) } else { uni.showToast({title:'验证失败',icon:'none'}) } } } } } },
    whPhoto() { var self = this; this._photoSheet = { show: true, title: '现场拍照', cb1: function() { self._photoSheet.show = false; uni.chooseImage({ count: 1, sizeType: ['compressed'], sourceType: ['camera', 'album'], success: function(res) { self.task._photo = res.tempFilePaths[0]; uni.showToast({ title: '拍照完成', icon: 'success' }) }, fail: function() { self._manSheet = { show: true, title: '无法拍照', ph: '请输入无法拍照的原因', val: '', cb: function(v) { if (v) { self.task._photo = '__manual__'; self.task._photoNote = v; uni.showToast({title:'已记录备注',icon:'success'}) }; self._manSheet.show = false } } } }) }, cb2: function() { self._photoSheet.show = false; self._manSheet = { show: true, title: '手动备注', ph: '请输入无法拍照的原因', val: '', cb: function(v) { if (v) { self.task._photo = '__manual__'; self.task._photoNote = v; uni.showToast({title:'已记录备注',icon:'success'}) }; self._manSheet.show = false } } } } },
    whConfirm() {
      if (!this.task._scanned) { uni.showToast({ title: '请先扫码验证车辆', icon: 'none' }); return }
      if (!this.task._photo) { uni.showToast({ title: '请先拍照存证', icon: 'none' }); return }
      var label = this.task.stateMachine === 'DISPATCHED' ? '确认装货完成' : '确认签收'
      var tip = this.task.stateMachine === 'DISPATCHED' ? '请确认货物已装载完毕' : '请确认货物已卸货完成并签收'
      var self = this
      uni.getLocation({ type: 'gcj02', success: function(g) {
        var gpsStr = g ? g.longitude.toFixed(4)+','+g.latitude.toFixed(4) : null
        var content = tip + (gpsStr ? '\n📍 '+gpsStr : '\n⚠️ GPS不可用')
        uni.showModal({
          title: label, content: content, editable: true, placeholderText: '备注（选填）',
          confirmText: label, cancelText: '再想想', confirmColor: '#6366f1',
          success: async function(res) {
            if (!res.confirm) return
            uni.showLoading({ title: '处理中...' })
            try {
              var url = self.task.stateMachine === 'DISPATCHED' ? '/order/loading/confirm' : '/order/sign'
              var photoUrl = ''
              if (self.task._photo && self.task._photo !== '__manual__') { var up = await uploadPhoto(self.task._photo); photoUrl = up.url || self.task._photo }
              var params = { orderId: self.task.id, location: gpsStr || '仓管确认' }
              if (url.includes('sign')) params.signatureUrl = photoUrl || ''
              if (photoUrl) params.photoUrl = photoUrl
              var rm = res.content
              if (self.task._photoNote) rm = rm ? rm + ' | ' + self.task._photoNote : self.task._photoNote
              if (rm) params.remark = rm
              await request.post(url, null, { params: params })
              uni.hideLoading(); uni.showToast({ title: '操作成功', icon: 'success' })
              setTimeout(function(){ self.task._photo = null; self.task._scanned = null; uni.navigateBack() }, 800)
            } catch { uni.hideLoading(); uni.showToast({ title: '操作失败', icon: 'none' }) }
          }
        })
      }, fail: function() {
        uni.showModal({
          title: label, content: tip+'\n⚠️ GPS不可用', editable: true, placeholderText: '备注（选填）',
          confirmText: label, cancelText: '再想想', confirmColor: '#6366f1',
          success: async function(res) {
            if (!res.confirm) return
            uni.showLoading({ title: '处理中...' })
            try {
              var url = self.task.stateMachine === 'DISPATCHED' ? '/order/loading/confirm' : '/order/sign'
              var photoUrl = ''
              if (self.task._photo && self.task._photo !== '__manual__') { var up = await uploadPhoto(self.task._photo); photoUrl = up.url || self.task._photo }
              var params = { orderId: self.task.id, location: '仓管确认' }
              if (url.includes('sign')) params.signatureUrl = photoUrl || ''
              if (photoUrl) params.photoUrl = photoUrl
              var rm = res.content
              if (self.task._photoNote) rm = rm ? rm + ' | ' + self.task._photoNote : self.task._photoNote
              if (rm) params.remark = rm
              await request.post(url, null, { params: params })
              uni.hideLoading(); uni.showToast({ title: '操作成功', icon: 'success' })
              setTimeout(function(){ self.task._photo = null; self.task._scanned = null; uni.navigateBack() }, 800)
            } catch { uni.hideLoading(); uni.showToast({ title: '操作失败', icon: 'none' }) }
          }
        })
      } })
    },
    onMarkerTap(e) {
      if (e.markerId === 1) this.focusStart()
      else if (e.markerId === 2) this.focusEnd()
    },
    focusStart() { if (this._sc) { this.mapCenter = this._sc; this.mapScale = 14 } },
    focusEnd() { if (this._ec) { this.mapCenter = this._ec; this.mapScale = 14 } },
    fitRoute() { if (this._sc && this._ec) { this.mapCenter = { lat: (this._sc.lat + this._ec.lat) / 2, lng: (this._sc.lng + this._ec.lng) / 2 }; this.mapScale = 8; var self = this; setTimeout(function() { self.includePoints = [].concat(self.includePoints) }, 300) } }
  }
}
</script>

<style scoped>
.page { padding:16px 0 80px; min-height:100vh; background:#090d16; position:relative; }
.task-no { font-size:20px; font-weight:800; color:#f1f5f9; }
.trajectory-map { width:100%; height:220px; border-radius:10px; }
.r-row { display:flex; align-items:center; gap:10px; }
.ml-10 { margin-left:0; }
.mt-8 { margin-top:8px; } .mt-12 { margin-top:12px; } .mb-12 { margin-bottom:12px; } .mb-16 { margin-bottom:16px; }
.row { display:flex; align-items:center; } .row-bt { display:flex; justify-content:space-between; align-items:center; }
.g-4 { gap:4px; } .g-16 { gap:16px; }
.gps-row { display:flex; align-items:center; gap:8px; padding:5px 0; border-bottom:1px solid rgba(71,85,105,0.06); }
.sheet-mask { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.6); z-index: 1000; display: flex; align-items: flex-end; justify-content: center; }
.sheet { width: 100%; background: var(--surface); border-radius: 16px 16px 0 0; padding: 24px 20px 40px; }
.remark-box { background: var(--surface); border: 1px solid var(--border); border-radius: 10px; padding: 10px 12px; }
.remark-input { width: 100%; height: 60px; font-size: 14px; color: var(--text-primary); background: transparent; border: none; outline: none; }
</style>
