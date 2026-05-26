<template>
  <div class="tank-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><OfficeBuilding /></el-icon>
        储罐管理
      </h2>
      <div class="header-actions">
        <el-tag size="small" effect="plain">共 {{ total }} 个储罐</el-tag>
        <el-button type="primary" size="small" @click="openAddDialog"><el-icon style="margin-right:4px"><Plus /></el-icon> 新增储罐</el-button>
      </div>
    </div>

    <!-- Status strip -->
    <div class="status-strip glass-card mb-16">
      <div class="strip-item" v-for="s in stripStats" :key="s.key">
        <div class="strip-bar">
          <div class="strip-fill" :style="{ width: s.pct + '%', background: s.color }"></div>
        </div>
        <div class="strip-info">
          <span class="strip-label">{{ s.label }}</span>
          <span class="strip-count" :style="{ color: s.color }">{{ s.count }}</span>
        </div>
      </div>
    </div>

    <!-- Search -->
    <el-form :inline="true" :model="query" class="glass-card search-card mb-16">
      <el-form-item label="储罐编号"><el-input v-model="query.tankNo" placeholder="请输入编号" clearable @keyup.enter="loadData" /></el-form-item>
      <el-form-item label="类型">
        <el-select v-model="query.tankType" placeholder="全部类型" clearable :teleported="true" style="width: 140px">
          <el-option label="移动储罐" value="MOBILE" />
          <el-option label="固定储罐" value="FIXED" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- Table -->
    <div class="glass-card table-card">
      <div class="card-header">
        <span>储罐列表</span>
        <el-tag size="small" effect="plain">共 {{ total }} 条</el-tag>
      </div>
      <div class="card-body no-padding">
        <el-table :data="tableData" v-loading="loading" class="tank-table" :row-class-name="rowClass" @row-click="openEditDialog" style="cursor:pointer">
          <el-table-column label="储罐信息" min-width="240">
            <template #default="{ row }">
              <div class="cell-info">
                <div class="info-icon" :class="'tt-' + (row.tankType === 'MOBILE' ? 'mob' : 'fix')">
                  <el-icon :size="18"><component :is="row.tankType === 'MOBILE' ? Box : Coin" /></el-icon>
                </div>
                <div class="info-detail">
                  <span class="info-name">{{ row.tankNo }}</span>
                  <span class="info-type">{{ row.tankType === 'MOBILE' ? '移动储罐' : '固定储罐' }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="容积" width="120">
            <template #default="{ row }">
              <div class="capacity-cell">
                <span class="mono-text">{{ row.capacity }} m³</span>
                <div class="cap-bar-bg">
                  <div class="cap-bar-fill" :style="{ width: capPct(row) + '%', background: capColor(row) }"></div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="最大承压" width="120">
            <template #default="{ row }">
              <span class="mono-text">{{ row.maxPressure }} MPa</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <div class="status-cell">
                <span class="status-dot" :class="'sd-' + (row.status === 1 ? 'green' : 'gray')"></span>
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="light">{{ row.status === 1 ? '正常' : '停用' }}</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click.stop="openEditDialog(row)">编辑</el-button>
              <el-popconfirm title="确认删除该储罐？" @confirm="handleDelete(row)">
                <template #reference><el-button link type="danger" size="small" @click.stop>删除</el-button></template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card-footer">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="loadData"
        />
      </div>
    </div>

    <!-- Add/Edit dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑储罐' : '新增储罐'" width="500px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="储罐编号"><el-input v-model="form.tankNo" placeholder="如：TK-MOB-009" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.tankType" style="width:100%">
            <el-option label="移动储罐" value="MOBILE" />
            <el-option label="固定储罐" value="FIXED" />
          </el-select>
        </el-form-item>
        <el-form-item label="容积(m³)"><el-input-number v-model="form.capacity" :min="10" :max="50000" :precision="2" style="width:200px" /></el-form-item>
        <el-form-item label="最大承压(MPa)"><el-input-number v-model="form.maxPressure" :min="0" :precision="2" style="width:200px" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { OfficeBuilding, Plus, Box, Coin } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const query = ref({ tankNo: '', tankType: '' })
const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const form = ref({ tankNo: '', tankType: 'MOBILE', capacity: 50, maxPressure: 45 })

function capPct(tank) { return Math.min(100, (tank.capacity / 500) * 100) }
function capColor(tank) { return tank.capacity > 200 ? '#a855f7' : '#60a5fa' }
function rowClass({ row }) { return row.status !== 1 ? 'row-offline' : '' }

const stripStats = computed(() => {
  const total = tableData.value.length || 1
  return [
    { key: 'mobile', label: '移动储罐', count: tableData.value.filter(d => d.tankType === 'MOBILE').length, color: '#60a5fa' },
    { key: 'fixed', label: '固定储罐', count: tableData.value.filter(d => d.tankType === 'FIXED').length, color: '#a855f7' },
    { key: 'normal', label: '正常运行', count: tableData.value.filter(d => d.status === 1).length, color: '#4ade80' },
    { key: 'offline', label: '已停用', count: tableData.value.filter(d => d.status !== 1).length, color: '#ef4444' },
  ].map(s => ({ ...s, pct: Math.round(s.count / total * 100) }))
})

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value, ...query.value }
    const res = await request.get('/resource/tank/list', { params })
    const data = res.data?.records || res.data || []
    if (data.length) { tableData.value = data; total.value = res.data?.total || data.length }
    else {
      tableData.value = [
        { id:1, tankNo:'TK-MOB-001', tankType:'MOBILE', capacity:50, maxPressure:45, status:1 },
        { id:2, tankNo:'TK-MOB-002', tankType:'MOBILE', capacity:60, maxPressure:50, status:1 },
        { id:3, tankNo:'TK-FIX-001', tankType:'FIXED', capacity:500, maxPressure:4, status:1 },
        { id:4, tankNo:'TK-FIX-002', tankType:'FIXED', capacity:300, maxPressure:4, status:0 },
      ]
      total.value = 4
    }
  } catch { ElMessage.error('获取储罐列表失败') }
  finally { loading.value = false }
}

function resetQuery() {
  query.value = { tankNo: '', tankType: '' }
  loadData()
}

function openAddDialog() {
  isEdit.value = false; editId.value = null
  form.value = { tankNo:'', tankType:'MOBILE', capacity:50, maxPressure:45 }
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEdit.value = true; editId.value = row.id
  form.value = { tankNo: row.tankNo, tankType: row.tankType, capacity: row.capacity, maxPressure: row.maxPressure }
  dialogVisible.value = true
}

async function handleSave() {
  if (!form.value.tankNo) { ElMessage.warning('请输入储罐编号'); return }
  try {
    if (isEdit.value) {
      await request.put('/resource/tank', { id: editId.value, ...form.value })
    } else {
      await request.post('/resource/tank', form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } catch { ElMessage.error('保存失败') }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除储罐 ${row.tankNo}？`)
    await request.delete(`/resource/tank/${row.id}`)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('操作失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.tank-page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #a855f7; }
.header-actions { display: flex; align-items: center; gap: 12px; }

.glass-card { background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(51, 65, 85, 0.5); border-radius: 12px; }
.mb-16 { margin-bottom: 16px; }

/* Status strip */
.status-strip { padding: 16px 20px; display: flex; align-items: center; gap: 20px; }
.strip-item { display: flex; align-items: center; gap: 10px; flex: 1; }
.strip-bar { flex: 1; height: 8px; background: rgba(30,41,59,0.8); border-radius: 4px; overflow: hidden; min-width: 60px; }
.strip-fill { height: 100%; border-radius: 4px; transition: width 0.6s ease; }
.strip-info { display: flex; flex-direction: column; align-items: flex-start; min-width: 40px; }
.strip-label { font-size: 11px; color: #64748b; }
.strip-count { font-size: 16px; font-weight: 700; }

/* Search */
.search-card { padding: 16px 20px; display: flex; flex-wrap: wrap; gap: 8px 16px; align-items: flex-end; }
.search-card :deep(.el-form-item) { margin-bottom: 0; margin-right: 0; }
.search-card :deep(.el-form-item__label) { color: #94a3b8; font-size: 13px; }
.search-card :deep(.el-input__wrapper),
.search-card :deep(.el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }

/* Table card */
.table-card { display: flex; flex-direction: column; }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 20px; border-bottom: 1px solid rgba(51,65,85,0.5); color: #fff; font-weight: 600; font-size: 14px; }
.card-footer { display: flex; justify-content: flex-end; padding: 14px 20px; border-top: 1px solid rgba(51,65,85,0.5); }
.no-padding :deep(.el-table) { --el-table-border-color: rgba(51,65,85,0.3); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.06); }

.tank-table :deep(.el-table__body-wrapper) { overflow-y: auto; }
.tank-table :deep(.el-table__row.row-offline) { opacity: 0.55; }

/* Cell info */
.cell-info { display: flex; align-items: center; gap: 12px; padding: 4px 0; }
.info-icon { width: 36px; height: 36px; border-radius: 8px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.tt-mob { background: rgba(96,165,250,0.12); color: #60a5fa; }
.tt-fix { background: rgba(168,85,247,0.12); color: #a855f7; }
.info-detail { display: flex; flex-direction: column; gap: 2px; }
.info-name { font-size: 14px; font-weight: 600; color: #e2e8f0; font-family: 'JetBrains Mono', monospace; }
.info-type { font-size: 11px; color: #64748b; }

/* Capacity cell */
.capacity-cell { display: flex; flex-direction: column; gap: 4px; }
.mono-text { font-family: 'JetBrains Mono', monospace; font-size: 12px; color: #cbd5e1; }
.cap-bar-bg { width: 80px; height: 4px; background: rgba(30,41,59,0.8); border-radius: 2px; overflow: hidden; }
.cap-bar-fill { height: 100%; border-radius: 2px; transition: width 0.6s ease; }

/* Status */
.status-cell { display: flex; align-items: center; gap: 8px; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.sd-green { background: #4ade80; box-shadow: 0 0 6px rgba(74,222,128,0.4); }
.sd-gray { background: #64748b; }
</style>
