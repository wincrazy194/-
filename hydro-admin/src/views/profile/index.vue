<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><UserFilled /></el-icon> 个人中心</h2>
    </div>

    <el-row :gutter="16">
      <!-- Left: User info -->
      <el-col :span="8">
        <div class="glass-card profile-card">
          <div class="avatar-section">
            <div class="avatar-wrap">
              <div class="avatar" @click="triggerAvatar" :style="{cursor:'pointer',backgroundImage:avatarPreview?'url('+avatarPreview+')':''}">
                <span v-if="!avatarPreview">{{ userInfo.realName ? userInfo.realName.charAt(0) : '?' }}</span>
              </div>
              <div class="avatar-camera" @click="triggerAvatar" title="更换头像">
                <el-icon size="16"><CameraFilled /></el-icon>
              </div>
              <input type="file" ref="avatarInput" @change="onAvatarChange" accept="image/*" style="display:none" />
            </div>
            <h3>{{ userInfo.realName || userInfo.username }}</h3>
            <el-tag size="small" class="role-tag">{{ roleLabel }}</el-tag>
          </div>
          <el-descriptions :column="1" class="info-list">
            <el-descriptions-item label="用户名">
              <span>{{ userInfo.realName || userInfo.username || '-' }}</span>
              <el-icon class="edit-icon" @click="startEditName" size="14" style="margin-left:15px;vertical-align:middle"><EditPen /></el-icon>
            </el-descriptions-item>
            <el-descriptions-item label="所属企业">{{ tenantName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="企业类型">
              <el-tag size="small" :type="enterpriseType === 'PLATFORM' ? '' : 'success'">{{ enterpriseTypeLabel }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ userInfo.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="userInfo.status === 1 ? 'success' : 'danger'" size="small">{{ userInfo.status === 1 ? '正常' : '禁用' }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- Phone binding -->
        <div class="glass-card mt-16">
          <div class="card-header"><span>{{ userInfo.phone ? '修改手机' : '绑定手机' }}</span></div>
          <div class="card-body">
            <el-form :model="phoneForm" label-width="80px" size="small">
              <el-form-item label="手机号">
                <div style="display:flex;gap:12px;width:100%">
                  <el-input v-model="phoneForm.phone" placeholder="请输入手机号" maxlength="11" style="flex:1" autocomplete="off" />
                  <el-button @click="sendPhoneCode" :loading="sendingCode" :disabled="!phoneForm.phone" size="small">获取验证码</el-button>
                </div>
              </el-form-item>
              <el-form-item label="验证码">
                <el-input v-model="phoneForm.code" placeholder="请输入验证码" maxlength="6" />
              </el-form-item>
              <el-form-item>
                <el-button type="success" @click="handleBindPhone" :loading="bindingPhone">确认绑定</el-button>
              </el-form-item>
            </el-form>
          </div>
        </div>

        <!-- Password change -->
        <div class="glass-card mt-16">
          <div class="card-header"><span>修改密码</span></div>
          <div class="card-body">
            <el-form :model="pwdForm" label-width="80px" size="small">
              <el-form-item label="手机号">
                <div style="display:flex;gap:12px;width:100%">
                  <el-input v-model="pwdForm.phone" placeholder="请输入手机号" maxlength="11" style="flex:1" autocomplete="off" />
                  <el-button @click="sendPwdCode" :loading="sendingPwdCode" :disabled="!pwdForm.phone||!pwdForm.oldPassword||!pwdForm.newPassword||!pwdForm.confirmPassword" size="small">获取验证码</el-button>
                </div>
              </el-form-item>
              <el-form-item label="旧密码">
                <el-input v-model="pwdForm.oldPassword" type="password" show-password autocomplete="new-password" />
              </el-form-item>
              <el-form-item label="新密码">
                <el-input v-model="pwdForm.newPassword" type="password" show-password autocomplete="new-password" />
              </el-form-item>
              <el-form-item label="确认密码">
                <el-input v-model="pwdForm.confirmPassword" type="password" show-password autocomplete="new-password" />
              </el-form-item>
              <el-form-item label="验证码">
                <el-input v-model="pwdForm.code" placeholder="请输入验证码" maxlength="6" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleChangePassword" :loading="changingPwd">确认修改</el-button>
              </el-form-item>
            </el-form>
          </div>
        </div>
      </el-col>

      <!-- Right: Role-aware content -->
      <el-col :span="16">
        <!-- Qualification status -->
        <div class="glass-card">
          <div class="card-header">
            <span>资质证书</span>
            <el-button type="primary" size="small" @click="showCertDialog = true" style="float:right">添加证书</el-button>
          </div>
          <div class="card-body">
            <el-table :data="credentials" stripe class="dark-table" v-loading="loadingCerts">
              <el-table-column prop="certName" label="证书名称" />
              <el-table-column prop="certNo" label="证书编号" />
              <el-table-column prop="expireDate" label="到期日期" width="120" />
              <el-table-column label="状态" width="80">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '有效' : '过期' }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!loadingCerts && credentials.length === 0" description="暂无资质证书" :image-size="60" />
          </div>

        <!-- 添加证书弹窗 -->
        <!-- 修改姓名弹窗 -->
    <el-dialog v-model="showNameDialog" title="修改姓名" width="320px">
      <el-input v-model="nameForm.realName" placeholder="请输入新姓名" maxlength="20" @keyup.enter="saveName" />
      <template #footer>
        <el-button @click="showNameDialog = false">取消</el-button>
        <el-button type="primary" @click="saveName" :loading="savingName">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showCertDialog" title="添加资质证书" width="420px">
          <el-form :model="certForm" label-width="80px" size="small">
            <el-form-item label="证书名称"><el-input v-model="certForm.certName" placeholder="如 危险品运输从业资格证" /></el-form-item>
            <el-form-item label="证书编号"><el-input v-model="certForm.certNo" placeholder="证书编号" /></el-form-item>
            <el-form-item label="到期日期"><el-date-picker v-model="certForm.expireDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
            <el-form-item label="证书文件">
              <el-upload :auto-upload="false" :limit="1" accept="image/*,.pdf" :on-change="onCertFileChange" :file-list="certFileList">
                <el-button size="small" type="primary">选择文件</el-button>
                <template #tip><div class="el-upload__tip">支持图片和PDF</div></template>
              </el-upload>
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="showCertDialog = false">取消</el-button>
            <el-button type="primary" @click="addCert" :loading="addingCert">确认添加</el-button>
          </template>
        </el-dialog>
        </div>

        <!-- Role-specific quick actions -->
        <div class="glass-card mt-16">
          <div class="card-header"><span>{{ quickActionsTitle }}</span></div>
          <div class="card-body">
            <div class="action-grid">
              <div v-for="action in quickActions" :key="action.label" class="action-item" @click="action.onClick">
                <el-icon :size="24" :color="action.color"><component :is="action.icon" /></el-icon>
                <span>{{ action.label }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Notification preferences -->
        <div class="glass-card mt-16">
          <div class="card-header"><span>通知偏好</span></div>
          <div class="card-body">
            <div class="pref-row">
              <span class="pref-label">站内消息</span>
              <el-switch v-model="pref.inApp" @change="savePreference" active-color="#3b82f6" />
            </div>
            <div class="pref-row">
              <span class="pref-label">短信通知</span>
              <el-switch v-model="pref.sms" @change="savePreference" active-color="#3b82f6" />
            </div>
            <div class="pref-row">
              <span class="pref-label">App 推送</span>
              <el-switch v-model="pref.appPush" @change="savePreference" active-color="#3b82f6" />
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, h } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UserFilled, EditPen, CameraFilled } from '@element-plus/icons-vue'
import * as icons from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)
const tenantName = ref('')
const avatarInput = ref(null)
const avatarPreview = ref('')
const profileForm = ref({ username: '' })
const showNameDialog = ref(false)
const nameForm = ref({ realName: '' })
const savingName = ref(false)
const enterpriseType = computed(() => userInfo.value.enterpriseType || userInfo.value.enterprise_type || '')
const enterpriseTypeLabel = computed(() => enterpriseType.value === 'PLATFORM' ? '平台型' : enterpriseType.value === 'INTEGRATED' ? '储运一体化' : '-')
const credentials = ref([])
const loadingCerts = ref(false)
const showCertDialog = ref(false)
const certForm = ref({ certName: '', certNo: '', expireDate: '', certFile: null })
const certFileList = ref([])
const addingCert = ref(false)

// Password change
const phoneForm = ref({ phone: '', code: '' })
const sendingCode = ref(false)
const bindingPhone = ref(false)
const pwdForm = ref({ phone: null, oldPassword: null, newPassword: null, confirmPassword: null, code: null })
const sendingPwdCode = ref(false)
const changingPwd = ref(false)

// Notification preferences
const pref = ref({ inApp: true, sms: false, appPush: true })

// Role-aware quick actions
const ROLE_ACTIONS = {
  ADMIN: [
    { label: '订单列表', icon: 'List', color: '#3b82f6', route: '/order/list' },
    { label: '人员管理', icon: 'UserFilled', color: '#34d399', route: '/resource/personnel' },
    { label: '车辆管理', icon: 'Van', color: '#f59e0b', route: '/resource/vehicle' },
    { label: '储罐管理', icon: 'Coin', color: '#a855f7', route: '/resource/tank' },
    { label: '运营概览', icon: 'TrendCharts', color: '#06b6d4', route: '/report/overview' },
    { label: '操作日志', icon: 'DocumentChecked', color: '#64748b', route: '/system/audit-log' }
  ],
  DISPATCHER: [
    { label: '订单列表', icon: 'List', color: '#3b82f6', route: '/order/list' },
    { label: '仓管待办', icon: 'Box', color: '#f59e0b', route: '/order/warehouse' },
    { label: '告警管理', icon: 'Bell', color: '#ef4444', route: '/monitor/alarm' },
    { label: '车辆监控', icon: 'Monitor', color: '#34d399', route: '/monitor/vehicle' },
    { label: '运费报表', icon: 'Wallet', color: '#a855f7', route: '/report/finance' },
    { label: '发布需求', icon: 'Plus', color: '#06b6d4', route: '/market/publish' }
  ],
  DRIVER: [
    { label: '我的任务', icon: 'Notebook', color: '#3b82f6', route: '/order/my-tasks' },
    { label: '站内消息', icon: 'ChatDotRound', color: '#f59e0b', route: '/message/inbox' },
    { label: '检验提醒', icon: 'BellFilled', color: '#ef4444', route: '/resource/inspection' }
  ],
  CARRIER_ADMIN: [
    { label: '车辆管理', icon: 'Van', color: '#3b82f6', route: '/resource/vehicle' },
    { label: '人员管理', icon: 'UserFilled', color: '#34d399', route: '/resource/personnel' },
    { label: '市场大厅', icon: 'Shop', color: '#f59e0b', route: '/market/hall' },
    { label: '我的需求', icon: 'Document', color: '#a855f7', route: '/market/my-demands' },
    { label: '运费报表', icon: 'Wallet', color: '#06b6d4', route: '/report/finance' }
  ]
}

const roleLabel = computed(() => {
  const map = { ADMIN: '管理员', DISPATCHER: '调度员', DRIVER: '司机', CARRIER_ADMIN: '承运管理员' }
  return map[userInfo.value.roleCode] || userInfo.value.roleCode || '普通用户'
})

const quickActionsTitle = computed(() => {
  const map = { ADMIN: '快捷入口', DISPATCHER: '调度快捷', DRIVER: '驾驶员快捷', CARRIER_ADMIN: '承运方快捷' }
  return map[userInfo.value.roleCode] || '快捷入口'
})

const quickActions = computed(() => {
  const actions = ROLE_ACTIONS[userInfo.value.roleCode] || ROLE_ACTIONS.ADMIN
  return actions.map(a => ({
    ...a,
    icon: icons[a.icon],
    onClick: () => router.push(a.route)
  }))
})

// Fetch user detail
async function fetchUserInfo() {
  try {
    const res = await request.get(`/user/${userInfo.value.id}/detail`)
    const data = res.data || {}
    if (data.tenantName) tenantName.value = data.tenantName
    if (data.credentials) credentials.value = data.credentials
    profileForm.value.username = data.user?.realName || userInfo.value.realName || userInfo.value.username || ''
    if (data.user?.avatar) avatarPreview.value = data.user.avatar
    userStore.setUserInfo({ ...userStore.userInfo, ...userInfo._raw || {}, ...data })
  } catch {}
}

function triggerAvatar() { avatarInput.value?.click() }
function onAvatarChange(e) {
  const file = e.target.files[0]
  if (!file) return
  avatarPreview.value = URL.createObjectURL(file)
  const fd = new FormData(); fd.append('file', file); fd.append('bucket', 'photos')
  request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then(res => {
    const url = res.data || ''
    if (url) {
      request.put('/user/update', { id: userInfo.value.id, avatar: url })
      userStore.setUserInfo({ ...userStore.userInfo, avatar: url })
      ElMessage.success('头像更新成功')
    }
  }).catch(() => ElMessage.error('上传失败'))
}

function startEditName() {
  nameForm.value.realName = userInfo.value.username || ''
  showNameDialog.value = true
}
async function saveName() {
  const name = nameForm.value.realName.trim()
  if (!name) { ElMessage.warning('用户名不能为空'); return }
  savingName.value = true
  try {
    await request.put('/user/update', { id: userInfo.value.id, username: name, realName: name })
    userStore.setUserInfo({ ...userStore.userInfo, username: name, realName: name })
    ElMessage.success('用户名已更新')
    showNameDialog.value = false
  } catch { ElMessage.error('更新失败') }
  savingName.value = false
}

// Fetch credentials
function onCertFileChange(file) {
  certForm.value.certFile = file.raw
  certFileList.value = [file]
}

async function addCert() {
  if (!certForm.value.certName || !certForm.value.certNo) { ElMessage.warning('请填写完整'); return }
  addingCert.value = true
  try {
    let certUrl = ''
    if (certForm.value.certFile) {
      const fd = new FormData()
      fd.append('file', certForm.value.certFile)
      fd.append('bucket', 'qualifications')
      const upRes = await request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      certUrl = upRes.data || ''
    }
    await request.post(`/user/${userInfo.value.id}/credential`, {
      certType: certForm.value.certName,
      certNo: certForm.value.certNo,
      certUrl: certUrl,
      expireDate: certForm.value.expireDate
    })
    ElMessage.success('证书添加成功')
    showCertDialog.value = false
    certForm.value = { certName: '', certNo: '', expireDate: '', certFile: null }
    certFileList.value = []
    fetchCredentials()
  } catch { ElMessage.error('添加失败') }
  addingCert.value = false
}

async function fetchCredentials() {
  loadingCerts.value = true
  try {
    const res = await request.get('/resource/inspection/list').catch(() => ({ data: {} }))
    credentials.value = (res.data?.records || res.data || []).map(item => ({
      certName: item.inspectionType || item.targetType,
      certNo: item.targetNo || '-',
      expireDate: item.nextInspectionDate,
      status: item.status
    }))
  } catch {}
  loadingCerts.value = false
}

// Fetch notification preferences
async function fetchPreferences() {
  try {
    const res = await request.get(`/notification/preference/${userInfo.value.id}`).catch(() => ({ data: {} }))
    const prefs = res.data || []
    if (Array.isArray(prefs)) {
      prefs.forEach(p => {
        if (p.channel === 'IN_APP') pref.value.inApp = p.enabled
        if (p.channel === 'SMS') pref.value.sms = p.enabled
        if (p.channel === 'APP_PUSH') pref.value.appPush = p.enabled
      })
    }
  } catch {}
}

// Password change
async function sendPhoneCode() {
  const phone = (phoneForm.value.phone || '').trim()
  if (!phone || phone.length < 11) { ElMessage.warning('请输入正确的手机号'); return }
  sendingCode.value = true
  try {
    await request.post('/auth/forgot-password/send-code', null, { params: { username: userInfo.value.username, phone, mode: 'bind' } })
    ElMessage.success('验证码已发送，请查看后端控制台')
  } catch { ElMessage.error('发送失败') }
  sendingCode.value = false
}

async function handleBindPhone() {
  if (!phoneForm.value.code) { ElMessage.warning('请输入验证码'); return }
  bindingPhone.value = true
  try {
    await request.put('/user/update', { id: userInfo.value.id, phone: phoneForm.value.phone.trim() })
    userStore.userInfo.phone = phoneForm.value.phone.trim()
    ElMessage.success('手机号绑定成功')
  } catch { ElMessage.error('绑定失败') }
  bindingPhone.value = false
}

async function sendPwdCode() {
  if (!pwdForm.value.oldPassword) { ElMessage.warning('请输入旧密码'); return }
  if (!pwdForm.value.newPassword || pwdForm.value.newPassword.length < 6) { ElMessage.warning('新密码至少6位'); return }
  if (pwdForm.value.newPassword !== pwdForm.value.confirmPassword) { ElMessage.warning('两次密码不一致'); return }
  sendingPwdCode.value = true
  try {
    await request.post('/auth/forgot-password/send-code', null, { params: { username: userInfo.value.username, phone: pwdForm.value.phone || userInfo.value.phone || '13800000000' } })
    ElMessage.success('验证码已发送，请查看后端控制台')
  } catch { ElMessage.error('发送失败') }
  sendingPwdCode.value = false
}

async function handleChangePassword() {
  if (!pwdForm.value.code) { ElMessage.warning('请输入验证码'); return }
  changingPwd.value = true
  try {
    await request.put('/auth/change-password', null, { params: { oldPassword: pwdForm.value.oldPassword, newPassword: pwdForm.value.newPassword, code: pwdForm.value.code } })
    ElMessage.success('密码修改成功')
    pwdForm.value = { phone: null, oldPassword: null, newPassword: null, confirmPassword: null, code: null }
  } catch { ElMessage.error('旧密码错误或修改失败') }
  changingPwd.value = false
}

// Save notification preference
async function savePreference() {
  try {
    const userId = userInfo.value.id
    // Update each channel individually
    await request.post('/notification/preference/update', { userId, channel: 'IN_APP', enabled: pref.value.inApp })
    await request.post('/notification/preference/update', { userId, channel: 'SMS', enabled: pref.value.sms })
    await request.post('/notification/preference/update', { userId, channel: 'APP_PUSH', enabled: pref.value.appPush })
    ElMessage.success('偏好已更新')
  } catch {
    ElMessage.error('偏好更新失败')
  }
}

onMounted(() => {
  fetchUserInfo()
  fetchCredentials()
  fetchPreferences()
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header { display: flex; align-items: center; padding: 14px 20px; border-bottom: 1px solid rgba(51, 65, 85, 0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-body { padding: 16px 20px; }
.mt-16 { margin-top: 16px; }

/* Profile card */
.profile-card { text-align: center; }
.avatar-section { padding: 30px 0 20px; }
.avatar {
  width: 80px; height: 80px; border-radius: 50%;
  background: linear-gradient(135deg, #3b82f6, #60a5fa);
  display: flex; align-items: center; justify-content: center;
  font-size: 32px; font-weight: 700; color: #fff;
  margin: 0 auto 12px;
  background-size: cover; background-position: center;
}
.avatar-section h3 { color: #fff; font-size: 18px; margin: 0 0 8px; }
.role-tag { font-size: 12px; }

/* Info list */
.avatar-wrap { position: relative; display: inline-block; }
.avatar-camera {
  position: absolute; bottom: 0; right: 0;
  width: 30px; height: 30px; border-radius: 50%;
  background: var(--accent); color: #fff;
  display: flex; align-items: center; justify-content: center;
  cursor: pointer; border: 2px solid var(--bg);
}
.avatar-camera:hover { opacity: 0.85; }
.info-list { padding: 0 20px 20px; text-align: left; }
.info-list :deep(.el-descriptions__label) { color: #94a3b8; }
.info-list :deep(.el-descriptions__content) { color: #cbd5e1; }

/* Dark table */
.dark-table {
  --el-table-border-color: rgba(51, 65, 85, 0.5);
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(30, 41, 59, 0.5);
  --el-table-text-color: #cbd5e1;
  --el-table-header-text-color: #94a3b8;
  --el-table-row-hover-bg-color: rgba(59, 130, 246, 0.08);
}

/* Action grid */
.action-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 12px; }
.action-item {
  background: rgba(30, 41, 59, 0.6);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 10px; padding: 20px 12px;
  display: flex; flex-direction: column; align-items: center; gap: 8px;
  cursor: pointer; transition: all 0.2s;
}
.action-item:hover { border-color: rgba(59, 130, 246, 0.4); transform: translateY(-2px); }
.action-item span { color: #cbd5e1; font-size: 13px; }

/* Preferences */
.pref-row { display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px solid rgba(51, 65, 85, 0.3); }
.pref-row:last-child { border-bottom: none; }
.pref-label { color: #cbd5e1; font-size: 14px; }
</style>
