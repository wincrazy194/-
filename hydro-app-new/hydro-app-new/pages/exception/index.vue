<template>
  <view class="pg">

    <view class="px-16" style="position:relative;z-index:1">
      <text class="page-title mb-14" style="display:block">异常上报</text>

      <text class="text-micro mb-8" style="display:block">异常类型</text>
      <view class="chip-row mb-14">
        <view class="chip" :class="{on:t===sel}" v-for="(l,t) in types" :key="t" @tap="sel=t">{{ l }}</view>
      </view>

      <text class="text-micro mb-8" style="display:block">描述</text>
      <textarea v-model="desc" class="txt-area" placeholder="请描述异常情况..." placeholder-style="color:#475569" :maxlength="500" />
      <text class="text-micro" style="text-align:right;display:block;margin-top:4px">{{ desc.length }}/500</text>

      <text class="text-micro mt-16 mb-8" style="display:block">现场取证</text>
      <view class="row g-12 mb-10">
        <view class="media-btn" @tap="takePhoto"><text style="font-size:22px">📸</text><text class="text-micro">{{ photo?'已拍照':'拍照' }}</text></view>
        <view class="media-btn" :class="{on:recording}" @tap="toggleRecord"><text style="font-size:22px">{{ recording?'🔴':'🎙️' }}</text><text class="text-micro">{{ recording?'录制中':voice?'已录音':'录音' }}</text></view>
      </view>
      <view v-if="photo" class="row g-8 mb-14" style="background:rgba(30,41,59,0.20);border-radius:10px;padding:8px 12px">
        <image :src="photo" mode="aspectFill" style="width:52px;height:52px;border-radius:8px" @tap="previewPhoto" />
        <text class="text-micro text-accent" @tap="previewPhoto">点击查看</text>
        <text class="text-micro" style="color:var(--red);margin-left:auto" @tap="photo=''">删除</text>
      </view>

      <view class="btn-danger" @tap="submit"><text>提交上报</text></view>
    </view>

    <!-- Offline pending -->
    <view v-if="pending.length" class="px-16 mt-16" style="position:relative;z-index:1">
      <text class="text-aux mb-10" style="color:var(--yellow);display:block">离线暂存 ({{ pending.length }})</text>
      <view v-for="(p,i) in pending" :key="i" class="row-bt" style="background:rgba(30,41,59,0.15);border-radius:10px;padding:10px 14px;margin-bottom:8px">
        <text class="text-aux" style="flex:1">{{ p.desc||'(无描述)' }}</text>
        <view class="row g-8">
          <text class="btn-ghost" style="height:28px;padding:0 10px;font-size:11px" @tap="syncOne(i)">同步</text>
          <text class="btn-ghost" style="height:28px;padding:0 8px;font-size:11px;color:var(--red)" @tap="removeOne(i)">删</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import request from '@/common/request.js'
import { uploadPhoto } from '@/common/upload.js'
const TYPES={DEVICE:'设备故障',BLOCK:'路障',ACCIDENT:'事故',LEAK:'泄漏',OTHER:'其他'}

export default {
  data() { return { sel:'DEVICE',desc:'',photo:'',voice:'',recording:false,pending:[],orderId:null,orderNo:'',recorder:null } },
  computed: { types() { return TYPES } },
  onLoad(o) { this.orderId=o.orderId;this.orderNo=o.orderNo;try{this.pending=JSON.parse(uni.getStorageSync('ex_pending')||'[]')}catch{this.pending=[]} },
  methods: {
    takePhoto() { uni.chooseImage({count:1,sizeType:['compressed'],sourceType:['camera','album'],success:(res)=>{this.photo=res.tempFilePaths[0]},fail:()=>{uni.showToast({title:'拍照取消',icon:'none'})}}) },
    previewPhoto() { uni.previewImage({urls:[this.photo],current:this.photo}) },
    toggleRecord() { if(this.recording){this.recorder.stop();this.recording=false;return};this.recorder=uni.getRecorderManager();this.recorder.onStop((res)=>{if(res.tempFilePath)this.voice=res.tempFilePath});this.recorder.onError(()=>{this.recording=false;uni.showToast({title:'录音不可用',icon:'none'})});this.recorder.start({format:'mp3',duration:60000});this.recording=true;uni.showToast({title:'录音中...',icon:'none',duration:1500}) },
    async submit() {
      var pUrl = ''
      if (this.photo) {
        try { var upRes = await uploadPhoto(this.photo); pUrl = upRes.url || this.photo } catch {}
      }
      var attList = []
      if (pUrl) attList.push(pUrl)
      if (this.voice) { try { var voiceUp = await uploadPhoto(this.voice); attList.push(voiceUp.url || this.voice) } catch { attList.push(this.voice) } }
      var p = [{ exceptionType: this.sel, description: this.desc, orderId: this.orderId || null, reportTime: new Date().toISOString() }]
      if (attList.length) p[0].attachments = JSON.stringify(attList)
      try {
        await request.post('/order/exception/sync', p)
        uni.showToast({ title: '上报成功', icon: 'success' })
        this.desc = ''; this.photo = ''; this.voice = ''
      } catch {
        this.pending.push({ desc: this.desc || '未填写', type: this.sel, orderId: this.orderId, time: new Date().toISOString(), photo: this.photo, voice: this.voice })
        uni.setStorageSync('ex_pending', JSON.stringify(this.pending))
        uni.showToast({ title: '已暂存，稍后同步', icon: 'none' })
        this.desc = ''; this.photo = ''; this.voice = ''
      }
    },
    async syncOne(i) {
      var p = this.pending[i]
      var attList = []
      if (p.photo) attList.push(p.photo)
      if (p.voice) attList.push(p.voice)
      var item = { exceptionType: p.type || 'OTHER', description: p.desc, orderId: p.orderId, reportTime: p.time }
      if (attList.length) item.attachments = JSON.stringify(attList)
      try {
        await request.post('/order/exception/sync', [item])
        this.pending.splice(i, 1)
        uni.setStorageSync('ex_pending', JSON.stringify(this.pending))
        uni.showToast({ title: '同步成功', icon: 'success' })
      } catch {
        uni.showToast({ title: '同步失败', icon: 'none' })
      }
    },
    removeOne(i) { this.pending.splice(i,1);uni.setStorageSync('ex_pending',JSON.stringify(this.pending)) }
  }
}
</script>

<style scoped>
.chip-row { display:flex; flex-wrap:wrap; gap:8px; }
.chip { padding:8px 16px; border-radius:12px; background:var(--surface); border:1px solid var(--border); font-size:13px; color:var(--text-secondary); }
.chip.on { background:rgba(99,102,241,0.08); border-color:var(--border-active); color:var(--accent-text); }
.txt-area { width:100%; height:120px; background:var(--surface); border:1px solid var(--border); border-radius:12px; padding:12px; font-size:14px; color:var(--text-primary); box-sizing:border-box; }
.media-btn { flex:1; display:flex; flex-direction:column; align-items:center; gap:4px; padding:14px; border-radius:12px; background:var(--surface); border:1px solid var(--border); }
.media-btn.on { border-color:rgba(244,63,94,0.30); background:rgba(244,63,94,0.04); }
.media-btn:active { background:var(--surface-hover); }
.row { display:flex; align-items:center; } .row-bt { display:flex; justify-content:space-between; align-items:center; }
.g-8 { gap:8px; } .g-12 { gap:12px; }
.mb-8 { margin-bottom:8px; } .mb-10 { margin-bottom:10px; } .mb-14 { margin-bottom:14px; }
.mt-4 { margin-top:4px; } .mt-16 { margin-top:16px; }
</style>
