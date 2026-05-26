<template>
  <div class="personnel-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><User /></el-icon>
        人员管理
      </h2>
      <div class="header-actions">
        <el-input v-model="keyword" placeholder="搜索姓名/手机号..." prefix-icon="Search" clearable size="small" style="width: 220px" @input="filterData" />
        <el-button type="primary" size="small" @click="openAddDialog"><el-icon style="margin-right:4px"><Plus /></el-icon> 添加员工</el-button>
      </div>
    </div>

    <!-- Quick stats -->
    <div class="quick-stats glass-card mb-16">
      <div class="qs-item" v-for="s in quickStats" :key="s.key">
        <div class="qs-icon" :style="{ background: s.bg }"><el-icon :size="18" :color="s.color"><component :is="s.icon" /></el-icon></div>
        <div class="qs-info">
          <span class="qs-num" :style="{ color: s.color }">{{ s.count }}</span>
          <span class="qs-label">{{ s.label }}</span>
        </div>
      </div>
    </div>

    <div class="main-layout">
      <!-- Left: role filter -->
      <div class="role-panel glass-card">
        <div class="role-title">角色筛选</div>
        <div class="role-list">
          <div class="role-chip" :class="{ active: activeRole === '' }" @click="activeRole = ''; filterData()">
            <span class="role-dot all"></span>
            <span class="role-name">全部</span>
            <span class="role-count">{{ allData.length }}</span>
          </div>
          <div class="role-chip" v-for="r in roles" :key="r.key" :class="{ active: activeRole === r.key }" @click="activeRole = r.key; filterData()">
            <span class="role-dot" :style="{ background: r.color }"></span>
            <span class="role-name">{{ r.label }}</span>
            <span class="role-count">{{ roleCount(r.key) }}</span>
          </div>
        </div>
      </div>

      <!-- Right: personnel grid -->
      <div class="personnel-area">
        <div class="personnel-grid" v-if="filteredData.length" v-loading="loading">
          <div class="profile-card" v-for="p in filteredData" :key="p.id">
            <div class="profile-header">
              <div class="avatar" :style="{ background: avatarGrad(p.id) }">
                <span>{{ (p.realName || '?').charAt(0) }}</span>
              </div>
              <div class="profile-info">
                <div class="name-row">
                  <span class="name">{{ p.realName }}</span>
                  <span class="status-dot" :class="p.status === 1 ? 'on' : 'off'"></span>
                </div>
                <div class="username-row">@{{ p.username }}</div>
              </div>
            </div>
            <div class="profile-body">
              <div class="info-row">
                <el-icon :size="13" color="#64748b"><Phone /></el-icon>
                <span class="info-text">{{ p.phone }}</span>
              </div>
              <div class="info-row">
                <el-icon :size="13" color="#64748b"><Suitcase /></el-icon>
                <el-tag :style="{ borderColor: roleColor(p.roleId), color: roleColor(p.roleId) }" size="small" effect="plain" class="role-tag">
                  {{ p.roleName }}
                </el-tag>
              </div>
            </div>
            <div class="profile-footer">
              <el-button link size="small" @click="openEditDialog(p)"><el-icon><Edit /></el-icon>编辑</el-button>
              <el-button link size="small" type="warning" @click="handleResetPwd(p)"><el-icon><RefreshLeft /></el-icon>重置密码</el-button>
            </div>
          </div>
        </div>
        <div v-else class="empty-state">
          <el-icon :size="48" color="#334155"><User /></el-icon>
          <p>暂无匹配人员</p>
        </div>
      </div>
    </div>

    <!-- Add/Edit dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑用户' : '添加员工'" width="500px" class="dark-dialog">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名"><el-input v-model="form.username" :disabled="isEdit" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item v-if="!isEdit" label="密码"><el-input v-model="form.password" type="password" show-password /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleId" style="width:100%">
            <el-option label="超级管理员" :value="1" /><el-option label="调度员" :value="2" />
            <el-option label="驾驶员" :value="3" /><el-option label="承运方管理员" :value="5" />
            <el-option label="平台运营官" :value="14" /><el-option label="仓储管理员" :value="15" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { User, Plus, Phone, Edit, RefreshLeft, Suitcase, Search, UserFilled, Connection, Van, OfficeBuilding } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { mockPersonnel } from '@/mock/data'
import { ElMessage, ElMessageBox } from 'element-plus'

const roles = [
  { key: 1, label: '超级管理员', color: '#ef4444' },
  { key: 2, label: '调度员', color: '#f59e0b' },
  { key: 3, label: '驾驶员', color: '#3b82f6' },
  { key: 5, label: '承运方管理员', color: '#8b5cf6' },
  { key: 14, label: '平台运营官', color: '#06b6d4' },
  { key: 15, label: '仓储管理员', color: '#f97316' },
]

const query = ref({ realName: '', phone: '' })
const keyword = ref('')
const activeRole = ref('')
const loading = ref(false)
const allData = ref([])
const filteredData = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const dialogVisible = ref(false)
const saving = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const form = ref({ username: '', realName: '', phone: '', password: '123456', roleId: 2 })

const roleMap = { 1: '超级管理员', 2: '调度员', 3: '驾驶员', 5: '承运方管理员', 14: '平台运营官', 15: '仓储管理员' }

const gradients = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d6 100%)',
  'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
  'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
  'linear-gradient(135deg, #fccb90 0%, #d57eeb 100%)',
  'linear-gradient(135deg, #e0c3fc 0%, #8ec5fc 100%)',
]
function avatarGrad(id) { return gradients[(id - 1) % gradients.length] }

function roleColor(roleId) {
  const r = roles.find(r => r.key === roleId)
  return r ? r.color : '#94a3b8'
}

function roleCount(key) { return allData.value.filter(d => d.roleId === key).length }

const quickStats = computed(() => [
  { key: 'total', label: '总人数', count: allData.value.length, color: '#fff', bg: 'rgba(59,130,246,0.15)', icon: UserFilled },
  { key: 'active', label: '正常', count: allData.value.filter(d => d.status === 1).length, color: '#4ade80', bg: 'rgba(74,222,128,0.12)', icon: Connection },
  { key: 'driver', label: '驾驶员', count: allData.value.filter(d => d.roleId === 3).length, color: '#60a5fa', bg: 'rgba(96,165,250,0.12)', icon: Van },
  { key: 'dispatcher', label: '调度员', count: allData.value.filter(d => d.roleId === 2).length, color: '#fbbf24', bg: 'rgba(251,191,36,0.12)', icon: OfficeBuilding },
])

function filterData() {
  let data = [...allData.value]
  if (activeRole.value) data = data.filter(d => d.roleId === activeRole.value)
  if (keyword.value) {
    const kw = keyword.value.toLowerCase()
    data = data.filter(d => (d.realName || '').includes(kw) || (d.phone || '').includes(kw) || (d.username || '').includes(kw))
  }
  filteredData.value = data
}

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value, ...query.value }
    const res = await request.get('/user/list', { params })
    const data = res.data?.records || res.data || []
    if (data.length) {
      allData.value = data
      total.value = res.data?.total || data.length
    } else {
      /* mock */ allData.value = mockPersonnel
      total.value = 8
    }
    allData.value.forEach(u => { if (!u.roleName) u.roleName = roleMap[u.roleId] || '-' })
    filterData()
  } catch { ElMessage.error('获取用户列表失败') }
  finally { loading.value = false }
}

function openAddDialog() {
  isEdit.value = false; editId.value = null
  form.value = { username:'', realName:'', phone:'', password:'123456', roleId:2 }
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEdit.value = true; editId.value = row.id
  form.value = { username: row.username, realName: row.realName, phone: row.phone, password: '', roleId: row.roleId }
  dialogVisible.value = true
}

async function handleSave() {
  if (!form.value.username) { ElMessage.warning('请输入用户名'); return }
  saving.value = true
  try {
    if (isEdit.value) {
      await request.put('/user/update', { id: editId.value, realName: form.value.realName, phone: form.value.phone, roleId: form.value.roleId })
    } else {
      await request.post('/user/add', form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } catch { ElMessage.error('保存失败') }
  finally { saving.value = false }
}

async function handleResetPwd(row) {
  try {
    await ElMessageBox.confirm(`确定重置用户 ${row.username} 的密码为 123456？`)
    await request.post(`/user/${row.id}/reset-password`)
    ElMessage.success('密码已重置为 123456')
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('重置密码失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.personnel-page { padding: 0; }

.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #22d3ee; }
.header-actions { display: flex; align-items: center; gap: 12px; }

/* Quick stats */
.quick-stats { padding: 16px 20px; display: flex; align-items: center; gap: 24px; }
.qs-item { display: flex; align-items: center; gap: 12px; flex: 1; }
.qs-icon { width: 40px; height: 40px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
.qs-info { display: flex; flex-direction: column; }
.qs-num { font-size: 20px; font-weight: 700; }
.qs-label { font-size: 11px; color: #64748b; }

/* Main layout */
.main-layout { display: flex; gap: 16px; }

/* Role panel */
.role-panel { padding: 16px; width: 200px; flex-shrink: 0; align-self: flex-start; }
.role-title { font-size: 13px; font-weight: 600; color: #94a3b8; margin-bottom: 12px; text-transform: uppercase; letter-spacing: 1px; }
.role-list { display: flex; flex-direction: column; gap: 4px; }
.role-chip { display: flex; align-items: center; gap: 8px; padding: 8px 12px; border-radius: 8px; cursor: pointer; transition: background 0.2s; }
.role-chip:hover { background: rgba(59,130,246,0.08); }
.role-chip.active { background: rgba(59,130,246,0.12); }
.role-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.role-dot.all { background: #94a3b8; }
.role-chip.active .role-dot { box-shadow: 0 0 6px currentColor; }
.role-name { flex: 1; font-size: 13px; color: #cbd5e1; }
.role-count { font-size: 11px; color: #475569; background: rgba(30,41,59,0.6); padding: 2px 8px; border-radius: 10px; }

/* Personnel area */
.personnel-area { flex: 1; min-width: 0; }
.personnel-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 12px; }

/* Profile card */
.profile-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  padding: 16px;
  transition: border-color 0.2s, transform 0.2s;
}
.profile-card:hover { border-color: rgba(59, 130, 246, 0.4); transform: translateY(-2px); }

.profile-header { display: flex; align-items: center; gap: 12px; margin-bottom: 14px; }
.avatar { width: 44px; height: 44px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 700; color: #fff; flex-shrink: 0; }
.profile-info { flex: 1; min-width: 0; }
.name-row { display: flex; align-items: center; gap: 8px; }
.name { font-size: 15px; font-weight: 600; color: #e2e8f0; }
.username-row { font-size: 11px; color: #64748b; margin-top: 2px; }

.status-dot { width: 6px; height: 6px; border-radius: 50%; flex-shrink: 0; }
.status-dot.on { background: #4ade80; box-shadow: 0 0 6px rgba(74,222,128,0.5); }
.status-dot.off { background: #475569; }

.profile-body { display: flex; flex-direction: column; gap: 8px; margin-bottom: 12px; }
.info-row { display: flex; align-items: center; gap: 8px; }
.info-text { font-size: 13px; color: #94a3b8; font-family: 'JetBrains Mono', monospace; }
.role-tag { font-family: unset; }

.profile-footer { display: flex; gap: 4px; border-top: 1px solid rgba(51, 65, 85, 0.4); padding-top: 10px; }
.profile-footer :deep(.el-button) { padding: 4px 8px; font-size: 12px; color: #94a3b8; }
.profile-footer :deep(.el-button:hover) { color: #60a5fa; }

/* Empty state */
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 80px 0; color: #475569; }
.empty-state p { margin-top: 12px; font-size: 14px; }

/* Dark dialog */
:deep(.dark-dialog .el-dialog) { background: #1e293b; border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
:deep(.dark-dialog .el-dialog__title) { color: #e2e8f0; }
:deep(.dark-dialog .el-dialog__header) { border-bottom: 1px solid rgba(51, 65, 85, 0.3); padding: 20px 20px 16px; }
:deep(.dark-dialog .el-dialog__footer) { border-top: 1px solid rgba(51, 65, 85, 0.3); padding: 12px 20px 20px; }
:deep(.dark-dialog .el-form-item__label) { color: #cbd5e1; }
:deep(.dark-dialog .el-input__wrapper) {
  background: rgba(30, 41, 59, 0.6) !important;
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: none;
}
:deep(.dark-dialog .el-input__wrapper:hover) { border-color: #3b82f6 !important; }
:deep(.dark-dialog .el-input__wrapper.is-focus) {
  border-color: #3b82f6 !important;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
:deep(.dark-dialog .el-input__inner) { color: #e2e8f0; }
:deep(.dark-dialog .el-input__inner::placeholder) { color: #64748b; }
:deep(.dark-dialog .el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6) !important; }
</style>
