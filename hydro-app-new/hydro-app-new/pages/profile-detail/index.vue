<template>
  <view class="page">
    <!-- 头像 + 基本信息 -->
    <view class="px-16 mb-20">
      <view style="display:flex;align-items:center;gap:16px">
        <view style="position:relative;flex-shrink:0" @tap="changeAvatar">
          <view v-if="u.avatar" style="width:64px;height:64px;border-radius:50%;overflow:hidden"><image :src="u.avatar" mode="aspectFill" style="width:64px;height:64px" /></view>
          <view v-else style="width:64px;height:64px;border-radius:50%;background:linear-gradient(135deg,#6366f1,#06b6d4);display:flex;align-items:center;justify-content:center">
            <text style="font-size:26px;font-weight:800;color:#fff">{{ (u.realName || u.username || '?')[0] }}</text>
          </view>
          <view style="position:absolute;bottom:-2px;right:-2px;width:22px;height:22px;border-radius:50%;background:var(--surface);border:1px solid var(--border);display:flex;align-items:center;justify-content:center">
            <image src="/static/icons/icon-photo.svg" mode="aspectFit" style="width:12px;height:12px;opacity:0.6" />
          </view>
        </view>
        <view>
          <text class="section-title-sm" style="display:block">{{ u.realName || u.username }}</text>
          <text class="text-aux mt-4" style="display:block">{{ role }}</text>
        </view>
      </view>
    </view>

    <!-- 基本信息 -->
    <view class="px-16 mb-16">
      <text class="text-micro mb-8" style="display:block">基本信息</text>
      <view class="card" style="padding:0">
        <view class="set-row">
          <text class="text-aux">账号</text>
          <text class="text-aux" style="color:var(--text-tertiary)">{{ u.username || '-' }}</text>
        </view>
        <view class="set-row">
          <text class="text-aux">所属企业</text>
          <text class="text-aux" style="color:var(--text-tertiary)">{{ tenantName || '加载中...' }}</text>
        </view>
      </view>
    </view>

    <!-- 账号信息 -->
    <view class="px-16 mb-16">
      <text class="text-micro mb-8" style="display:block">账号信息</text>
      <view class="card" style="padding:0">
        <view class="set-row" @tap="showNameModal = true">
          <text class="text-aux">姓名</text>
          <view class="row g-6">
            <text class="text-aux">{{ u.realName || u.username || '未设置' }}</text>
            <text style="font-size:16px;color:var(--text-tertiary)">›</text>
          </view>
        </view>
        <view class="set-row" @tap="showPhoneModal = true">
          <text class="text-aux">手机号</text>
          <view class="row g-6">
            <text class="text-aux" :style="{color:u.phone?'var(--text-secondary)':'var(--yellow)'}">{{ u.phone || '未绑定' }}</text>
            <text style="font-size:16px;color:var(--text-tertiary)">›</text>
          </view>
        </view>
        <view class="set-row" @tap="showPwdModal = true">
          <text class="text-aux">登录密码</text>
          <view class="row g-6">
            <text class="text-aux" style="color:var(--text-tertiary)">修改</text>
            <text style="font-size:16px;color:var(--text-tertiary)">›</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 通知偏好 -->
    <view class="px-16 mb-16">
      <text class="text-micro mb-8" style="display:block">通知偏好</text>
      <view class="card" style="padding:0">
        <view class="set-row" v-for="ch in channels" :key="ch.key">
          <text class="text-aux">{{ ch.label }}</text>
          <switch :checked="ch.enabled" @change="toggleNotif(ch)" color="#6366f1" style="transform:scale(0.85)" />
        </view>
      </view>
    </view>

    <!-- 证书状态 -->
    <view class="px-16 mb-16">
      <text class="text-micro mb-8" style="display:block">证书状态</text>
      <view class="card" v-if="certs.items && certs.items.length">
        <view v-for="c in certs.items" :key="c.id||c.certNo" style="margin-bottom:10px">
          <view class="row-bt mb-4">
            <text class="text-aux">{{ c.certType || c.type || '证书' }}</text>
            <text class="text-micro" :style="{color:c.daysLeft<=0?'var(--red)':c.daysLeft<=30?'var(--yellow)':'var(--green)',fontWeight:600}">{{ c.daysLeft<=0?'已过期'+Math.abs(c.daysLeft)+'天':c.daysLeft<=30?'剩余'+c.daysLeft+'天':'正常' }}</text>
          </view>
          <view class="prog"><view class="prog-fill" :style="{width:Math.min(100,Math.max(0,c.daysLeft)/90*100)+'%',background:c.daysLeft<=0?'var(--red)':c.daysLeft<=30?'var(--yellow)':'var(--green)'}"></view></view>
        </view>
      </view>
      <text v-else class="text-micro" style="color:var(--text-tertiary);display:block;padding:12px 0">暂无证书数据</text>
    </view>

    <!-- 关于 -->
    <view class="px-16 mb-16">
      <view class="card" style="padding:14px 16px" @tap="goAbout">
        <view class="row-bt">
          <text class="text-aux">关于</text>
          <text style="font-size:18px;color:var(--text-tertiary)">›</text>
        </view>
      </view>
    </view>

    <!-- 清除缓存 -->
    <view class="px-16 mb-16">
      <view class="card" style="padding:14px 16px" @tap="clearCache">
        <view class="row-bt">
          <text class="text-aux">清除缓存</text>
          <text style="font-size:18px;color:var(--text-tertiary)">›</text>
        </view>
      </view>
    </view>

    <!-- 修改姓名弹窗 -->
    <view class="sheet-mask" v-if="showNameModal" @tap="showNameModal = false">
      <view class="sheet" @tap.stop @touchmove.stop.prevent @touchstart="sheetTS=$event.touches[0].clientY" @touchend="sheetTE('name')">
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">修改姓名</text>
        <view class="input-wrap mb-12"><input v-model="nameForm.realName" class="inp" placeholder="请输入新姓名" placeholder-style="color:#475569" /></view>
        <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:12px" @tap="doUpdateName" :style="{opacity:nameLoading?0.5:1}">{{ nameLoading ? '保存中...' : '保存' }}</view>
        <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:6px 0" @tap="showNameModal = false">取消</text>
      </view>
    </view>

    <!-- 绑定手机弹窗 -->
    <view class="sheet-mask" v-if="showPhoneModal" @tap="closePhoneModal">
      <view class="sheet" @tap.stop @touchmove.stop.prevent @touchstart="sheetTS=$event.touches[0].clientY" @touchend="sheetTE('phone')">
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">{{ phoneStep === 1 ? (u.phone ? '修改手机号' : '绑定手机号') : '输入验证码' }}</text>
        <view v-if="phoneStep === 1">
          <view class="input-wrap mb-12"><input v-model="phoneForm.phone" class="inp" type="number" maxlength="11" placeholder="请输入手机号" placeholder-style="color:#475569" /></view>
          <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:12px" @tap="sendPhoneCode" :style="{opacity:phoneLoading?0.5:1}">{{ phoneLoading ? '发送中...' : '获取验证码' }}</view>
          <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:6px 0" @tap="closePhoneModal">取消</text>
        </view>
        <view v-if="phoneStep === 2">
          <text class="text-micro mb-12" style="display:block;text-align:center;line-height:1.6">验证码已发送至 {{ phoneForm.phone }}，请查看后端日志</text>
          <view class="input-wrap mb-12"><input v-model="phoneForm.code" class="inp" placeholder="请输入验证码" placeholder-style="color:#475569" /></view>
          <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:12px" @tap="doBindPhone" :style="{opacity:phoneLoading?0.5:1}">{{ phoneLoading ? '提交中...' : '确认绑定' }}</view>
          <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:6px 0" @tap="closePhoneModal">取消</text>
        </view>
      </view>
    </view>

    <!-- 修改密码弹窗 -->
    <view class="sheet-mask" v-if="showPwdModal" @tap="closePwdModal">
      <view class="sheet" @tap.stop @touchmove.stop.prevent @touchstart="sheetTS=$event.touches[0].clientY" @touchend="sheetTE('pwd')">
        <view style="width:36px;height:4px;border-radius:2px;background:var(--divider);margin:0 auto 16px"></view>
        <text class="section-title-sm" style="display:block;text-align:center;margin-bottom:20px">{{ pwdStep === 1 ? '修改密码' : '输入验证码' }}</text>
        <view v-if="pwdStep === 1">
          <view class="input-wrap mb-10"><input v-model="pwdForm.oldPwd" class="inp" type="password" placeholder="当前密码" placeholder-style="color:#475569" /></view>
          <view class="input-wrap mb-10"><input v-model="pwdForm.newPwd" class="inp" type="password" placeholder="新密码（至少6位）" placeholder-style="color:#475569" /></view>
          <view class="input-wrap mb-10"><input v-model="pwdForm.confirmPwd" class="inp" type="password" placeholder="再次输入新密码" placeholder-style="color:#475569" /></view>
          <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:12px" @tap="sendCode">获取验证码</view>
          <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:6px 0" @tap="closePwdModal">取消</text>
        </view>
        <view v-if="pwdStep === 2">
          <text class="text-micro mb-12" style="display:block;text-align:center;line-height:1.6">验证码已发送{{ u.phone ? '至尾号' + u.phone.slice(-4) : '' }}，请查看后端控制台</text>
          <view class="input-wrap mb-12"><input v-model="pwdForm.code" class="inp" placeholder="请输入验证码" placeholder-style="color:#475569" /></view>
          <view class="btn-primary" style="height:46px;font-size:15px;margin-bottom:12px" @tap="doChangePwd" :style="{opacity:pwdLoading?0.5:1}">{{ pwdLoading ? '提交中...' : '确认修改' }}</view>
          <text style="display:block;text-align:center;color:var(--text-tertiary);font-size:14px;padding:6px 0" @tap="closePwdModal">取消</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import request, { BASE } from '@/common/request.js'
import { ROLES } from '@/common/role.js'
import { uploadPhoto, takePhoto } from '@/common/upload.js'

export default {
  data() { return { u: {}, tenantName: '', channels: [{key:'IN_APP',label:'站内信',enabled:true},{key:'SMS',label:'短信通知',enabled:false},{key:'APP_PUSH',label:'App推送',enabled:false}], certs: { items: [] }, sheetTS: 0, showNameModal: false, nameForm: { realName: '' }, nameLoading: false, showPhoneModal: false, phoneStep: 1, phoneForm: { phone: '', code: '' }, phoneLoading: false, showPwdModal: false, pwdStep: 1, pwdLoading: false, pwdForm: { oldPwd: '', newPwd: '', confirmPwd: '', code: '' } } },
  computed: { role() { var rc = this.u.roleCode, r = ROLES[rc]; return r ? r.label : (rc || '驾驶员') } },
  onShow() { try { this.u = JSON.parse(uni.getStorageSync('userInfo') || '{}') } catch { this.u = {} }; this.fetchTenant(); this.fetchPrefs(); this.fetchCerts() },
  methods: {
    sheetTE(which) { var dy = (arguments[0] && arguments[0].changedTouches ? arguments[0].changedTouches[0].clientY : 0) - this.sheetTS; if (dy > 80) { if (which === 'name') this.showNameModal = false; else if (which === 'phone') this.closePhoneModal(); else this.closePwdModal() } },
    async fetchTenant() { if (!this.u.tenantId) return; try { var r = await request.get('/tenant/detail', { params: { id: this.u.tenantId } }); this.tenantName = (r.data && r.data.name) || '' } catch { this.tenantName = '' } },
    async fetchPrefs() { if (!this.u.id) return; try { var r = await request.get('/notification/preference/' + this.u.id); var list = r.data || []; if (list.length) { var self = this; list.forEach(function(p) { var ch = self.channels.find(function(c) { return c.key === p.channel }); if (ch) ch.enabled = p.enabled }) } } catch {} },
    async toggleNotif(ch) { ch.enabled = !ch.enabled; try { await request.post('/notification/preference/update', { userId: this.u.id, channel: ch.key, enabled: ch.enabled }) } catch { ch.enabled = !ch.enabled; uni.showToast({ title: '设置失败', icon: 'none' }) } },
    async fetchCerts() { try { var r = await request.get('/warning/certificate/all'); var d = r.data || {}; var items = (d.items || d.records || d.list || []).map(function(c) { var days = 0; if (c.expiryDate || c.expireDate || c.expiryTime) days = Math.ceil((new Date(c.expiryDate || c.expireDate || c.expiryTime) - new Date()) / 86400000); return { ...c, daysLeft: days } }); this.certs = { items: items } } catch { try { var r2 = await request.get('/resource/vehicle/certificates/expiring'); var list = Array.isArray(r2.data) ? r2.data : ((r2.data || {}).records || []); this.certs = { items: list.map(function(c) { var d = Math.ceil((new Date(c.expiryDate || c.expireDate) - new Date()) / 86400000); return { ...c, daysLeft: d } }) } } catch {} } },
    async doUpdateName() { var name = (this.nameForm.realName || '').trim(); if (!name) { uni.showToast({ title: '姓名不能为空', icon: 'none' }); return }; this.nameLoading = true; try { await request.put('/user/update', { id: this.u.id, realName: name }); this.u.realName = name; uni.setStorageSync('userInfo', JSON.stringify(this.u)); this.showNameModal = false; uni.showToast({ title: '修改成功', icon: 'success' }) } catch { uni.showToast({ title: '修改失败', icon: 'none' }) }; this.nameLoading = false },
    closePhoneModal() { this.showPhoneModal = false; this.phoneStep = 1; this.phoneLoading = false; this.phoneForm = { phone: '', code: '' } },
    async sendPhoneCode() { var phone = (this.phoneForm.phone || '').trim(); if (!phone || phone.length < 11) { uni.showToast({ title: '请输入正确的手机号', icon: 'none' }); return }; this.phoneLoading = true; try { await request.post('/auth/forgot-password/send-code', null, { params: { username: this.u.username, phone: phone } }); this.phoneStep = 2 } catch { uni.showToast({ title: '发送验证码失败', icon: 'none' }) }; this.phoneLoading = false },
    async doBindPhone() { if (!this.phoneForm.code) { uni.showToast({ title: '请输入验证码', icon: 'none' }); return }; this.phoneLoading = true; try { await request.put('/user/update', { id: this.u.id, phone: this.phoneForm.phone }); this.u.phone = this.phoneForm.phone; uni.setStorageSync('userInfo', JSON.stringify(this.u)); this.closePhoneModal(); uni.showToast({ title: '绑定成功', icon: 'success' }) } catch { uni.showToast({ title: '绑定失败', icon: 'none' }) }; this.phoneLoading = false },
    closePwdModal() { this.showPwdModal = false; this.pwdStep = 1; this.pwdLoading = false; this.pwdForm = { oldPwd: '', newPwd: '', confirmPwd: '', code: '' } },
    async sendCode() { if (!this.pwdForm.oldPwd) { uni.showToast({ title: '请输入当前密码', icon: 'none' }); return }; if (!this.pwdForm.newPwd || this.pwdForm.newPwd.length < 6) { uni.showToast({ title: '新密码至少6位', icon: 'none' }); return }; if (this.pwdForm.newPwd !== this.pwdForm.confirmPwd) { uni.showToast({ title: '两次密码不一致', icon: 'none' }); return }; try { await request.post('/auth/forgot-password/send-code', null, { params: { username: this.u.username, phone: this.u.phone || '13800000000' } }); this.pwdStep = 2 } catch { uni.showToast({ title: '发送验证码失败', icon: 'none' }) } },
    async doChangePwd() { if (!this.pwdForm.code) { uni.showToast({ title: '请输入验证码', icon: 'none' }); return }; this.pwdLoading = true; try { await request.put('/auth/change-password', null, { params: { oldPassword: this.pwdForm.oldPwd, newPassword: this.pwdForm.newPwd } }); uni.showToast({ title: '密码修改成功', icon: 'success' }); this.closePwdModal() } catch { uni.showToast({ title: '旧密码错误或修改失败', icon: 'none' }) }; this.pwdLoading = false },
    goAbout() { uni.navigateTo({ url: '/pages/about/index' }) },
    async changeAvatar() {
      var path = await takePhoto()
      if (!path) return
      uni.showLoading({ title: '上传中...' })
      var up = await uploadPhoto(path)
      uni.hideLoading()
      if (!up.ok) { uni.showToast({ title: '上传失败', icon: 'none' }); return }
      var avatarUrl = up.url
      if (avatarUrl && avatarUrl.indexOf('/uploads') === 0) avatarUrl = BASE + '/file/download?path=' + encodeURIComponent(avatarUrl) + '&token=' + encodeURIComponent(uni.getStorageSync('token') || '')
      try {
        await request.put('/user/update', { id: this.u.id, avatar: avatarUrl })
        this.u.avatar = avatarUrl; uni.setStorageSync('userInfo', JSON.stringify(this.u))
        uni.showToast({ title: '头像更新成功', icon: 'success' })
      } catch { uni.showToast({ title: '保存失败', icon: 'none' }) }
    },
    clearCache() {
      var self = this
      uni.showModal({ title: '清除缓存', content: '将清除所有本地缓存数据，确定继续？', confirmText: '确定', confirmColor: '#f43f5e', success: function(res) { if (res.confirm) { uni.clearStorageSync(); self.u = {}; self.tenantName = ''; self.certs = { items: [] }; uni.showToast({ title: '缓存已清除', icon: 'success' }) } } })
    }
  }
}
</script>

<style scoped>
.row { display: flex; align-items: center; } .row-bt { display: flex; justify-content: space-between; align-items: center; }
.g-6 { gap: 6px; }
.mt-4 { margin-top: 4px; } .mb-4 { margin-bottom: 4px; } .mb-8 { margin-bottom: 8px; } .mb-10 { margin-bottom: 10px; } .mb-12 { margin-bottom: 12px; } .mb-16 { margin-bottom: 16px; } .mb-20 { margin-bottom: 20px; }
.set-row { display: flex; justify-content: space-between; align-items: center; padding: 14px 16px; border-bottom: 1px solid var(--divider); }
.set-row:last-child { border-bottom: none; }
.sheet-mask { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.6); z-index: 1000; display: flex; align-items: flex-end; justify-content: center; }
.sheet { width: 100%; background: var(--surface); border-radius: 16px 16px 0 0; padding: 24px 20px 40px; }
</style>