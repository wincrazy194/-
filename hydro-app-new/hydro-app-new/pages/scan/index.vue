<template>
  <view class="pg" style="display:flex;flex-direction:column;align-items:center">

    <text class="section-title-sm mb-4" style="position:relative;z-index:1">扫码交接</text>
    <text class="text-aux mb-16" style="position:relative;z-index:1">{{ displayNo || orderNo || '请扫描仓库管理员提供的二维码' }}</text>

    <!-- 主操作按钮 -->
    <view class="btn-primary mb-16" style="width:calc(100% - 32px);height:46px;font-size:15px" @tap="showScanSheet = true">
      <text>开始验证</text>
    </view>

    <!-- 选择扫码方式弹窗 -->
    <view class="sheet-mask" v-if="showScanSheet" @tap="showScanSheet=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">选择验证方式</text>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="showScanSheet=false;startScan()"><image src="/static/icons/icon-scan.svg" mode="aspectFit" style="width:16px;height:16px;flex-shrink:0" /><text>扫码</text></view>
        <view class="btn-ghost" style="height:44px;font-size:14px;margin-bottom:10px;display:flex;align-items:center;justify-content:center" @tap="showScanSheet=false;showManual=true">输入订单号</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="showScanSheet=false">取消</text>
      </view>
    </view>

    <!-- GPS check -->
    <view class="card" style="width:calc(100% - 32px);text-align:left;margin-bottom:12px">
      <text class="text-micro mb-10" style="display:block">📍 位置校验</text>
      <view class="row-bt mb-6"><text class="text-micro">目标位置</text><text class="text-aux">{{ targetAddr || '加载中...' }}</text></view>
      <view class="row-bt mb-6"><text class="text-micro">当前位置</text><text class="text-aux">{{ gpsLoading?'定位中...':curLocText }}</text></view>
      <view class="row-bt" v-if="gpsCheck.level"><text class="text-micro">距离校验</text>
        <view class="row g-4"><view :style="{width:'7px',height:'7px',borderRadius:'50%',background:gpsCheck.color}"></view><text class="text-aux" :style="{color:gpsCheck.color}">{{ gpsCheck.label }}</text></view>
      </view>
      <text v-if="!gpsLoc" class="text-micro mt-8 text-accent" style="display:block" @tap="getLocation">点击获取GPS</text>
    </view>

    <view v-if="gpsCheck.level==='far'" class="card" style="width:calc(100% - 32px);background:rgba(244,63,94,0.04);border-color:rgba(244,63,94,0.15);margin-bottom:12px">
      <text class="text-aux" style="color:var(--red)">⚠️ 您当前距目标位置超过 2 公里，请确认您在正确的装/卸货地点。</text>
    </view>

    <!-- Photo -->
    <view v-if="photo" style="position:relative;z-index:1;margin-bottom:12px">
      <image :src="photo" mode="aspectFill" style="width:120px;height:120px;border-radius:12px" @tap="previewPhoto" />
    </view>
    <view class="btn-outline mb-16" style="width:calc(100% - 32px);height:42px" @tap="takePhoto">
      <text>{{ photo ? '重新拍照' : '拍照存证' }}</text>
    </view>

    <!-- 手动输入弹窗 -->
    <view class="sheet-mask" v-if="showManual" @tap="showManual=false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent>
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:16px">手动输入</text>
        <view class="remark-box mb-16"><textarea v-model="manualCode" class="remark-input" placeholder="输入内部订单号后4位" placeholder-style="color:#475569" :maxlength="20" /></view>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:10px" @tap="doManualConfirm">确认</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:4px 0" @tap="showManual=false">取消</text>
      </view>
    </view>
  </view>
</template>

<script>
import request from '@/common/request.js'
import { haversine, validateRange, fmtDistance } from '@/common/gps.js'
import { uploadPhoto } from '@/common/upload.js'
import { enqueue } from '@/common/offline-queue.js'

export default {
  data() { return { orderNo:'',displayNo:'',orderId:null,code:'',photo:'',showScanSheet:false,showManual:false,manualCode:'',gpsLoc:'',gpsLoading:false,curLat:0,curLng:0,targetAddr:'',targetLat:0,targetLng:0,gpsCheck:{level:'',label:'',color:'#64748b'} } },
  computed: { curLocText() { if(this.gpsLoading)return'定位中...'; if(this.curLat)return this.curLng.toFixed(4)+', '+this.curLat.toFixed(4); return'未获取' } },
  onLoad(o) { this.orderId=o.orderId;this.orderNo=o.orderNo;this.displayNo=o.displayNo||'';this.getLocation();this.fetchOrderCoords() },
  methods: {
    async fetchOrderCoords() {
      if (!this.orderId) return
      try {
        var r = await request.get('/order/' + this.orderId + '/detail')
        var o = r.data || {}
        var sm = o.stateMachine || ''
        if (sm === 'UNLOADING' || sm === 'FINISHED') { this.targetAddr = o.endAddress || '卸货地'; this.targetLat = parseFloat(o.endLat) || 0; this.targetLng = parseFloat(o.endLng) || 0 }
        else { this.targetAddr = o.startAddress || '装货地'; this.targetLat = parseFloat(o.startLat) || 0; this.targetLng = parseFloat(o.startLng) || 0 }
        this.runGpsCheck()
      } catch {}
    },
    async getLocation() {
      this.gpsLoading = true
      try { var p = await new Promise(function(resolve,reject){ uni.getLocation({type:'gcj02',success:resolve,fail:reject}) }); this.curLat=p.latitude;this.curLng=p.longitude;this.gpsLoc=p.longitude.toFixed(4)+', '+p.latitude.toFixed(4);this.runGpsCheck() } catch { this.gpsLoc='' }
      this.gpsLoading = false
    },
    runGpsCheck() { if(!this.targetLat||!this.targetLng||!this.curLat)return; var d=haversine(this.curLat,this.curLng,this.targetLat,this.targetLng); this.gpsCheck={...validateRange(d),distance:d} },
    takePhoto() { uni.chooseImage({ count:1,sizeType:['compressed'],sourceType:['camera','album'],success:function(res){this.photo=res.tempFilePaths[0];uni.showToast({title:'拍照完成',icon:'success'})}.bind(this),fail:function(){uni.showToast({title:'拍照取消',icon:'none'})} }) },
    previewPhoto() { uni.previewImage({urls:[this.photo],current:this.photo}) },
    startScan() {
      var self = this
      uni.scanCode({ success: function(r) { self.submitConfirm(r.result) }, fail: function() { uni.showToast({title:'扫码取消',icon:'none'}) } })
    },
    doManualConfirm() {
      var val = (this.manualCode||'').trim()
      if (!val) { uni.showToast({title:'请输入订单号',icon:'none'}); return }
      var ref = (this.orderNo || '').slice(-4)
      if (val.length <= 4) { if (ref !== val) { uni.showToast({title:'订单号不匹配',icon:'none'}); return } }
      else { if (this.orderNo !== val) { uni.showToast({title:'订单号不匹配',icon:'none'}); return } }
      this.showManual = false
      this.submitConfirm(this.orderNo)
    },
    submitConfirm(no) {
      if (!no) { uni.showToast({title:'无效的订单号',icon:'none'}); return }
      var self = this
      // 仓管：只验证，不提交
      if (this._role === 'STORAGE_ADMIN' || this._role === 'ADMIN') {
        uni.showToast({title:'扫码验证通过',icon:'success'})
        setTimeout(function(){uni.navigateBack()}, 800)
        return
      }
      // 驾驶员：调用 scanConfirm 推进状态
      var content = '确认订单 ' + (this.displayNo||no) + ' 的交接操作？'
      if (this.photo) content += '\n已拍照存证'
      if (this.gpsCheck.level==='warn') content += '\n⚠️ 距目标' + fmtDistance(this.gpsCheck.distance||0) + '，可能较远'
      if (this.gpsCheck.level==='far') content += '\n🔴 距目标' + fmtDistance(this.gpsCheck.distance||0) + '，请谨慎确认！'
      uni.showModal({
        title: '确认交接', content: content,
        confirmText: this.gpsCheck.level==='far'?'仍要确认':'确认', cancelText: '取消',
        confirmColor: this.gpsCheck.level==='far'?'#f43f5e':'#6366f1',
        success: async function(res) {
          if (!res.confirm) return
          uni.showLoading({title:'处理中...'})
          try {
            var pUrl = ''
            if (self.photo) { var upRes = await uploadPhoto(self.photo); pUrl = upRes.url || self.photo }
            var params = { orderNo: no }
            if (self.curLat) { params.gpsLng = self.curLng; params.gpsLat = self.curLat }
            else { params.gpsLng = 0; params.gpsLat = 0 }
            if (pUrl) params.photoUrl = pUrl
            if (self.gpsCheck.distance) params.gpsDistance = Math.round(self.gpsCheck.distance)
            await request.post('/order/scan/confirm', null, { params: params })
            uni.hideLoading(); uni.showToast({title:'确认成功',icon:'success'})
            setTimeout(function(){uni.navigateBack()},1000)
          } catch {
            uni.hideLoading()
            enqueue({url:'/order/scan/confirm',params:params,label:'扫码交接',orderNo:no||''})
            uni.showToast({title:'网络异常，已离线暂存',icon:'none'})
          }
        }
      })
    }
  }
}
</script>

<style scoped>
.pg { padding:24px 0 80px; min-height:100vh; background:#090d16; position:relative; }
.row { display:flex; align-items:center; } .row-bt { display:flex; justify-content:space-between; align-items:center; }
.g-4 { gap:4px; }
.mb-4 { margin-bottom:4px; } .mb-10 { margin-bottom:10px; } .mb-16 { margin-bottom:16px; }
.mt-8 { margin-top:8px; }
.sheet-mask { position:fixed; top:0; left:0; right:0; bottom:0; background:rgba(0,0,0,0.6); z-index:1000; display:flex; align-items:flex-end; justify-content:center; }
.sheet { width:100%; background:var(--surface); border-radius:16px 16px 0 0; padding:24px 20px 40px; }
.remark-box { background:var(--surface); border:1px solid var(--border); border-radius:10px; padding:10px 12px; }
.remark-input { width:100%; height:60px; font-size:14px; color:var(--text-primary); background:transparent; border:none; outline:none; }
</style>