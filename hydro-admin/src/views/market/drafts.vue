<template>
  <div class="page">
    <div class="page-header">
      <h2 class="page-title"><el-icon><EditPen /></el-icon> 我的草稿</h2>
      <el-button type="primary" size="small" @click="$router.push('/market/publish')">新建需求</el-button>
    </div>

    <div class="glass-card">
      <div class="card-body">
        <el-empty v-if="!loading && tableData.length === 0" description="暂无草稿">
          <el-button type="primary" @click="$router.push('/market/publish')">去发布需求</el-button>
        </el-empty>
        <template v-else>
          <el-table :data="tableData" stripe class="dark-table" v-loading="loading">
            <el-table-column prop="demandNo" label="草稿编号" width="200" />
            <el-table-column prop="goodsType" label="货物" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="row.goodsType === '液氢' ? '' : 'success'">{{ row.goodsType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="100" />
            <el-table-column prop="startAddress" label="出发地" show-overflow-tooltip />
            <el-table-column prop="endAddress" label="目的地" show-overflow-tooltip />
            <el-table-column prop="budgetAmount" label="预算(元)" width="110" />
            <el-table-column prop="createTime" label="创建时间" width="180" />
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button link type="success" size="small" @click="handlePublish(row)">发布</el-button>
                <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
                <el-popconfirm title="确定删除该草稿？" @confirm="handleDelete(row)">
                  <template #reference>
                    <el-button link type="danger" size="small">删除</el-button>
                  </template>
                </el-popconfirm>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-wrap">
            <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total"
              layout="total, sizes, prev, pager, next" @current-change="fetchData" />
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { EditPen } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/market/my-drafts', { params: { page: page.value, size: pageSize.value } })
    const data = res.data?.records || res.data || []
    tableData.value = Array.isArray(data) ? data : (data.records || [])
    total.value = data.total || tableData.value.length
  } catch {
    tableData.value = []
    total.value = 0
    ElMessage.error('获取草稿列表失败')
  } finally { loading.value = false }
}

async function handlePublish(row) {
  try {
    await request.post(`/market/draft/publish/${row.id}`)
    ElMessage.success('已发布')
    fetchData()
  } catch { ElMessage.error('发布失败') }
}

function handleEdit(row) {
  router.push({ name: 'MarketPublish', query: { draftId: row.id } })
}

async function handleDelete(row) {
  try {
    await request.delete(`/market/draft/${row.id}`)
    ElMessage.success('已删除')
    fetchData()
  } catch { ElMessage.error('删除失败') }
}

onMounted(fetchData)
</script>

<style scoped>
.page { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-title { font-size: 22px; font-weight: 700; color: #fff; display: flex; align-items: center; gap: 10px; margin: 0; }
.page-title .el-icon { color: #94a3b8; }
.glass-card { background: rgba(15,23,42,0.8); border: 1px solid rgba(51,65,85,0.5); border-radius: 12px; }
.card-body { padding: 16px 20px; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
.dark-table { --el-table-border-color: rgba(51,65,85,0.5); --el-table-bg-color: transparent; --el-table-tr-bg-color: transparent; --el-table-header-bg-color: rgba(30,41,59,0.5); --el-table-text-color: #cbd5e1; --el-table-header-text-color: #94a3b8; --el-table-row-hover-bg-color: rgba(59,130,246,0.08); }
</style>
