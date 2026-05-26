<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><Bell /></el-icon> 通知历史</h2>
      <el-button :icon="Refresh" @click="fetchData" size="small">刷新</el-button>
    </div>

    <!-- Filter bar -->
    <div class="glass-card filter-bar">
      <el-form :inline="true" :model="filters">
        <el-form-item label="渠道">
          <el-select v-model="filters.channel" placeholder="全部" clearable style="width:140px" @change="fetchData">
            <el-option label="站内信" value="IN_APP" />
            <el-option label="短信" value="SMS" />
            <el-option label="邮件" value="EMAIL" />
            <el-option label="App推送" value="APP_PUSH" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" placeholder="全部" clearable style="width:120px" @change="fetchData">
            <el-option label="待发送" :value="0" />
            <el-option label="成功" :value="1" />
            <el-option label="失败" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="filters.keyword" placeholder="标题/内容/目标" clearable style="width:200px" @keyup.enter="fetchData" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchData">搜索</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="glass-card">
      <div class="card-body">
        <el-empty v-if="!loading && tableData.length === 0" description="暂无通知记录" />
        <template v-else>
        <el-table :data="tableData" stripe class="dark-table" v-loading="loading">
          <el-table-column prop="title" label="标题" width="200" />
          <el-table-column prop="content" label="内容" show-overflow-tooltip />
          <el-table-column label="渠道" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="channelType(row.channel)">{{ channelLabel(row.channel) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="消息类型" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="msgTypeStyle(row.msgType)">{{ msgTypeLabel(row.msgType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="target" label="目标" width="120" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'danger' : 'warning'" size="small">
                {{ row.status === 1 ? '成功' : row.status === 2 ? '失败' : '待发送' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="errorMsg" label="错误信息" show-overflow-tooltip width="200" />
          <el-table-column prop="createTime" label="时间" width="180" />
        </el-table>
        <div class="pagination-wrap">
          <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
            layout="total, prev, pager, next" @current-change="fetchData" />
        </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Refresh, Bell } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const filters = ref({ channel: '', status: '', keyword: '' })

function channelLabel(c) {
  const map = { SMS: '短信', APP_PUSH: 'App推送', IN_APP: '站内信', EMAIL: '邮件' }
  return map[c] || c
}
function channelType(c) {
  const map = { SMS: 'warning', APP_PUSH: '', IN_APP: 'info', EMAIL: 'success' }
  return map[c] || 'info'
}
function msgTypeLabel(t) {
  const map = { ORDER: '订单', ALARM: '告警', SYSTEM: '系统', DEMAND: '需求', CERTIFICATE: '资质' }
  return map[t] || '系统'
}
function msgTypeStyle(t) {
  const map = { ORDER: '', ALARM: 'danger', SYSTEM: 'info', DEMAND: 'warning', CERTIFICATE: 'success' }
  return map[t] || 'info'
}

async function fetchData() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (filters.value.channel) params.channel = filters.value.channel
    if (filters.value.status !== '') params.status = filters.value.status
    if (filters.value.keyword) params.keyword = filters.value.keyword
    const res = await request.get('/notification/records', { params })
    const data = res.data?.records || res.data || []
    tableData.value = data?.records || data || []
    total.value = data?.total || tableData.value.length
  } catch {
    ElMessage.error('获取通知记录失败')
  } finally { loading.value = false }
}

function resetFilters() {
  filters.value = { channel: '', status: '', keyword: '' }
  fetchData()
}

onMounted(fetchData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #3b82f6; }
.filter-bar { padding: 16px 20px; margin-bottom: 16px; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-body { padding: 16px 20px; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
.dark-table { --el-table-border-color: rgba(51,65,85,0.5); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.08); }

/* Dark filter form */
.filter-bar :deep(.el-form-item__label) { color: #94a3b8; }
.filter-bar :deep(.el-input__wrapper) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: none;
}
.filter-bar :deep(.el-input__wrapper:hover) { border-color: #3b82f6; }
.filter-bar :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
.filter-bar :deep(.el-input__inner) { color: #e2e8f0; }
.filter-bar :deep(.el-input__inner::placeholder) { color: #64748b; }
.filter-bar :deep(.el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
</style>
