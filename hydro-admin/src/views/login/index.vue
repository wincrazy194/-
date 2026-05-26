<template>
  <div class="login-page">
    <!-- 背景装饰 -->
    <div class="bg-decoration">
      <div class="bg-blur bg-blur-1"></div>
      <div class="bg-blur bg-blur-2"></div>
    </div>

    <div class="login-container">
      <!-- 左侧展示区 -->
      <div class="brand-panel">
        <div class="brand-top">
          <div class="brand-logo">
            <svg class="brand-logo-icon-svg" viewBox="0 0 24 24" fill="currentColor">
              <path d="M6 3a2 2 0 0 0-2 2v16h10v-7.5h1.5v5a2.5 2.5 0 0 0 5 0V9c0-.69-.28-1.32-.73-1.77l.01-.01l-3.72-3.72L15 4.56l2.11 2.11c-.94.36-1.61 1.26-1.61 2.33a2.5 2.5 0 0 0 2.5 2.5c.36 0 .69-.08 1-.21v7.21c0 .55-.45 1-1 1s-1-.45-1-1V14a2 2 0 0 0-2-2h-1V5a2 2 0 0 0-2-2zm0 4h2v4h2V7h2v10h-2v-4H8v4H6zm12 1c.55 0 1 .45 1 1s-.45 1-1 1s-1-.45-1-1s.45-1 1-1"/>
            </svg>
            <span>氢储运管理平台</span>
          </div>
          <h2>数智驱动<br/><span>全链条安全管控</span></h2>
          <p>集成车联网监控、储氢设施感知、BOG风险预警与智能调度，构建氢能产业数字化底座。</p>
        </div>
        <div class="brand-features">
          <div class="feature-item">
            <svg viewBox="0 0 24 24" class="feature-icon" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M9 12.75L11.25 15 15 9.75m-3-7.036A11.959 11.959 0 013.598 6 11.99 11.99 0 003 9.749c0 5.592 3.824 10.29 9 11.623 5.176-1.332 9-6.03 9-11.622 0-1.31-.21-2.571-.598-3.751h-.152c-3.196 0-6.1-1.248-8.25-3.285z"/>
            </svg>
            <span>符合国家氢能安全管理标准</span>
          </div>
          <div class="feature-item">
            <svg viewBox="0 0 24 24" class="feature-icon" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"/>
            </svg>
            <span>实时运行中</span>
          </div>
        </div>
      </div>

      <!-- 右侧登录表单 -->
      <div class="form-panel">
        <div class="form-header">
          <h3>用户登录</h3>
          <p>请输入您的凭据以访问控制中心</p>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="handleLogin" class="login-form">
          <el-form-item prop="username">
            <div class="input-group">
              <label class="input-label">所属企业/工号</label>
              <div class="input-field">
                <svg class="field-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <path d="M15.75 6a3.75 3.75 0 11-7.5 0 3.75 3.75 0 017.5 0zM4.5 20.25a8.25 8.25 0 018.25-8.25H18a2.25 2.25 0 012.25 2.25v1.5A2.25 2.25 0 0118 21H4.5a8.25 8.25 0 010-16.5h1.5"/>
                </svg>
                <el-input
                  v-model="form.username"
                  placeholder="请输入账号"
                  size="large"
                />
              </div>
            </div>
          </el-form-item>
          <el-form-item prop="password">
            <div class="input-group">
              <label class="input-label">登录密码</label>
              <div class="input-field">
                <svg class="field-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <path d="M16.5 10.5V6.75a4.5 4.5 0 10-9 0v3.75m-.75 11.25h10.5a2.25 2.25 0 002.25-2.25v-6.75a2.25 2.25 0 00-2.25-2.25H6.75a2.25 2.25 0 00-2.25 2.25v6.75a2.25 2.25 0 002.25 2.25z"/>
                </svg>
                <el-input
                  v-model="form.password"
                  type="password"
                  placeholder="请输入密码"
                  size="large"
                  show-password
                  @keyup.enter="handleLogin"
                />
              </div>
            </div>
          </el-form-item>
          <div class="form-options">
            <el-checkbox v-model="rememberMe" class="dark-checkbox">记住我</el-checkbox>
            <a class="forgot-link" @click.prevent="showForgot = true">忘记密码？</a>
          </div>
          <el-form-item>
            <el-button
              type="primary"
              size="large"
              :loading="loading"
              class="login-btn"
              @click="handleLogin"
            >
              {{ loading ? '登录中...' : '进入系统' }}
            </el-button>
          </el-form-item>
        </el-form>
        <div class="form-footer">
          <span>© 2026 氢储运管理平台</span>
          <a class="register-link" @click.prevent="showRegister = true">企业入驻</a>
        </div>
      </div>
    </div>

    <!-- 忘记密码 Dialog -->
    <el-dialog v-model="showForgot" title="忘记密码" width="420px" class="dark-dialog">
      <el-steps :active="forgotStep" finish-status="success" align-center style="margin-bottom:20px">
        <el-step title="验证身份" />
        <el-step title="设置新密码" />
      </el-steps>
      <div v-if="forgotStep === 0">
        <el-form label-width="80px">
          <el-form-item label="账号"><el-input v-model="forgotForm.username" placeholder="请输入用户名" /></el-form-item>
          <el-form-item label="手机号"><el-input v-model="forgotForm.phone" placeholder="请输入注册手机号" /></el-form-item>
          <el-form-item>
            <el-button type="primary" @click="sendResetCode" :loading="sendingCode">获取验证码</el-button>
          </el-form-item>
          <el-form-item label="验证码" v-if="codeSent">
            <el-input v-model="forgotForm.code" placeholder="6位数字" maxlength="6" />
          </el-form-item>
        </el-form>
      </div>
      <div v-else>
        <el-form label-width="80px">
          <el-form-item label="新密码"><el-input v-model="forgotForm.newPassword" type="password" show-password placeholder="至少6位" /></el-form-item>
          <el-form-item label="确认密码"><el-input v-model="forgotForm.confirmPwd" type="password" show-password placeholder="再次输入" /></el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="showForgot = false; forgotStep = 0">取消</el-button>
        <el-button v-if="forgotStep === 1" type="primary" @click="doResetPassword" :loading="resetting">重置密码</el-button>
      </template>
    </el-dialog>

    <!-- 企业入驻 Dialog -->
    <el-dialog v-model="showRegister" title="企业入驻申请" width="500px" class="dark-dialog">
      <el-form :model="registerForm" label-width="100px" :rules="registerRules" ref="registerFormRef">
        <el-form-item label="企业名称" prop="companyName"><el-input v-model="registerForm.companyName" placeholder="请输入企业全称" /></el-form-item>
        <el-form-item label="信用代码" prop="creditCode"><el-input v-model="registerForm.creditCode" placeholder="统一社会信用代码" /></el-form-item>
        <el-form-item label="企业类型" prop="enterpriseType">
          <el-select v-model="registerForm.enterpriseType" style="width:100%">
            <el-option label="运输服务商" value="TRANSPORT_PROVIDER" />
            <el-option label="仓储服务商" value="STORAGE_PROVIDER" />
            <el-option label="综合服务商" value="INTEGRATED" />
            <el-option label="加氢站" value="REFUELING_STATION" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人" prop="contactName"><el-input v-model="registerForm.contactName" placeholder="您的姓名" /></el-form-item>
        <el-form-item label="联系电话" prop="contactPhone"><el-input v-model="registerForm.contactPhone" placeholder="用于接收审核通知" /></el-form-item>
        <el-form-item label="登录账号" prop="username"><el-input v-model="registerForm.username" placeholder="登录用户名，字母开头" /></el-form-item>
        <el-form-item label="登录密码" prop="password"><el-input v-model="registerForm.password" type="password" show-password placeholder="至少6位" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRegister = false">取消</el-button>
        <el-button type="primary" @click="doRegister" :loading="registering">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const rememberMe = ref(false)

const form = ref({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await request.post('/auth/login', null, {
      params: form.value
    })
    const token = res.data
    userStore.setToken(token)

    // 解析 JWT Token 获取用户信息
    const payload = JSON.parse(atob(token.split('.')[1]))
    const roles = payload.roleCode ? [{ roleCode: payload.roleCode, roleName: '' }] : []

    userStore.setUserInfo({
      id: payload.userId,
      username: payload.username,
      realName: payload.username,
      phone: '',
      status: 1,
      tenantId: payload.tenantId,
      roleId: null,
      roleCode: payload.roleCode || '',
      roleName: roles[0]?.roleName || '',
      enterpriseType: payload.enterpriseType || ''
    })

    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch (e) {
    // Already handled by interceptor
  } finally {
    loading.value = false
  }
}

// ---- 忘记密码 ----
const showForgot = ref(false)
const forgotStep = ref(0)
const codeSent = ref(false)
const sendingCode = ref(false)
const resetting = ref(false)
const forgotForm = ref({ username: '', phone: '', code: '', newPassword: '', confirmPwd: '' })

async function sendResetCode() {
  if (!forgotForm.value.username || !forgotForm.value.phone) {
    ElMessage.warning('请输入账号和手机号')
    return
  }
  sendingCode.value = true
  try {
    await request.post('/auth/forgot-password/send-code', null, {
      params: { username: forgotForm.value.username, phone: forgotForm.value.phone }
    })
    codeSent.value = true
    ElMessage.success('验证码已发送（控制台查看）')
  } catch { /* handled by interceptor */ }
  finally { sendingCode.value = false }
}

async function doResetPassword() {
  if (!forgotForm.value.code) { ElMessage.warning('请输入验证码'); return }
  if (!forgotForm.value.newPassword || forgotForm.value.newPassword.length < 6) {
    ElMessage.warning('新密码至少6位'); return
  }
  if (forgotForm.value.newPassword !== forgotForm.value.confirmPwd) {
    ElMessage.warning('两次密码不一致'); return
  }
  resetting.value = true
  try {
    await request.post('/auth/forgot-password/reset', null, {
      params: { username: forgotForm.value.username, code: forgotForm.value.code, newPassword: forgotForm.value.newPassword }
    })
    ElMessage.success('密码重置成功，请登录')
    showForgot.value = false; forgotStep.value = 0; forgotForm.value = { username: '', phone: '', code: '', newPassword: '', confirmPwd: '' }
  } catch { /* handled by interceptor */ }
  finally { resetting.value = false }
}

// ---- 企业入驻 ----
const showRegister = ref(false)
const registering = ref(false)
const registerFormRef = ref()
const registerForm = ref({ companyName: '', creditCode: '', enterpriseType: 'TRANSPORT_PROVIDER', contactName: '', contactPhone: '', username: '', password: '' })
const registerRules = {
  companyName: [{ required: true, message: '请输入企业名称' }],
  creditCode: [{ required: true, message: '请输入信用代码' }],
  contactName: [{ required: true, message: '请输入联系人' }],
  contactPhone: [{ required: true, message: '请输入联系电话' }],
  username: [{ required: true, message: '请输入登录账号' }],
  password: [{ required: true, min: 6, message: '密码至少6位', trigger: 'blur' }],
}

async function doRegister() {
  const valid = await registerFormRef.value?.validate().catch(() => false)
  if (!valid) return
  registering.value = true
  try {
    await request.post('/auth/register', registerForm.value)
    ElMessage.success('入驻申请已提交，请等待审核')
    showRegister.value = false
  } catch { /* handled by interceptor */ }
  finally { registering.value = false }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at top right, #1e293b 0%, #020617 100%);
  position: relative;
  overflow: hidden;
}

.bg-decoration {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.bg-blur {
  position: absolute;
  border-radius: 50%;
  filter: blur(120px);
}

.bg-blur-1 {
  width: 40%;
  height: 40%;
  top: -10%;
  left: -10%;
  background: rgba(59, 130, 246, 0.1);
}

.bg-blur-2 {
  width: 40%;
  height: 40%;
  bottom: -10%;
  right: -10%;
  background: rgba(6, 182, 212, 0.1);
}

.login-container {
  display: flex;
  width: min(900px, 90vw);
  min-height: 520px;
  background: rgba(30, 41, 59, 0.7);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 16px;
  box-shadow: 0 25px 50px rgba(0, 0, 0, 0.4);
  position: relative;
  z-index: 1;
  overflow: hidden;
}

/* ========== 左侧品牌面板 ========== */
.brand-panel {
  flex: 1;
  display: none;
  flex-direction: column;
  justify-content: space-between;
  background: rgba(37, 99, 235, 0.2);
  border-right: 1px solid rgba(255, 255, 255, 0.1);
  padding: 48px;
}

@media (min-width: 768px) {
  .brand-panel {
    display: flex;
  }
}

.brand-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 32px;
}

.brand-logo-icon-svg {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.5px;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.3);
  padding: 6px;
}

.brand-logo span {
  font-size: 20px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.05em;
}

.brand-top h2 {
  font-size: 28px;
  font-weight: 300;
  color: #dbeafe;
  line-height: 1.3;
  margin-bottom: 16px;
}

.brand-top h2 span {
  font-weight: 700;
  color: #fff;
}

.brand-top p {
  font-size: 13px;
  color: #93c5fd;
  line-height: 1.8;
}

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #bfdbfe;
  font-size: 13px;
}

.feature-icon {
  width: 20px;
  height: 20px;
  color: #60a5fa;
}

/* ========== 右侧表单面板 ========== */
.form-panel {
  flex: 1;
  padding: 48px 40px;
  display: flex;
  flex-direction: column;
  background: rgba(17, 24, 39, 0.5);
}

.form-header {
  margin-bottom: 36px;
}

.form-header h3 {
  font-size: 22px;
  font-weight: 600;
  color: #fff;
  margin: 0 0 8px;
}

.form-header p {
  font-size: 13px;
  color: #94a3b8;
  margin: 0;
}

.login-form {
  flex: 1;
}

.input-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.input-label {
  font-size: 13px;
  font-weight: 500;
  color: #cbd5e1;
}

.input-field {
  display: flex;
  align-items: center;
  gap: 0;
}

.field-icon {
  position: absolute;
  left: 12px;
  width: 18px;
  height: 18px;
  color: #6b7280;
  z-index: 1;
}

.input-field {
  position: relative;
}

.input-field :deep(.el-input__wrapper) {
  background: #1f2937;
  border: 1px solid #374151;
  box-shadow: none;
  border-radius: 8px;
  padding: 4px 12px 4px 38px;
  height: 42px;
  transition: all 0.2s;
}

.input-field :deep(.el-input__wrapper:hover) {
  border-color: #3b82f6;
}

.input-field :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}

.input-field :deep(.el-input__inner) {
  color: #fff;
  font-size: 14px;
  height: 34px;
}

.input-field :deep(.el-input__inner::placeholder) {
  color: #6b7280;
}

.input-field :deep(.el-input__suffix) {
  color: #6b7280;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

:deep(.dark-checkbox .el-checkbox__label) {
  color: #94a3b8;
  font-size: 13px;
}

:deep(.dark-checkbox .el-checkbox__inner) {
  background: #1f2937;
  border-color: #374151;
}

:deep(.dark-checkbox .el-checkbox__input.is-checked .el-checkbox__inner) {
  background: #3b82f6;
  border-color: #3b82f6;
}

.forgot-link {
  color: #60a5fa;
  font-size: 13px;
  text-decoration: none;
  transition: color 0.2s;
}

.forgot-link:hover {
  color: #93c5fd;
}

.login-btn {
  width: 100%;
  height: 44px;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.05em;
  background: #2563eb;
  border: none;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.4);
  transition: all 0.2s;
}

.login-btn:hover {
  background: #3b82f6;
  box-shadow: 0 6px 20px rgba(37, 99, 235, 0.5);
  transform: scale(0.98);
}

.login-btn:active {
  transform: scale(0.98);
}

:deep(.el-form-item) {
  margin-bottom: 24px;
}

.form-footer {
  display: flex; justify-content: space-between; align-items: center;
  padding-top: 32px;
  border-top: 1px solid #1f2937;
  margin-top: auto;
}

.form-footer span {
  font-size: 11px; color: #6b7280;
}
.register-link { color: #60a5fa; font-size: 12px; cursor: pointer; }
.register-link:hover { color: #93c5fd; }
</style>
