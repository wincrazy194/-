<template>
  <div class="page" v-loading="pageLoading">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Plus /></el-icon>
        发布需求
      </h2>
      <p class="page-desc">填写货物运输需求信息，发布至市场大厅供运力方匹配</p>
    </div>

    <div class="glass-card">
      <div class="card-header">
        <span>需求信息</span>
      </div>
      <div class="card-body">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="dark-form">
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="货物类型" prop="goodsType">
                <el-select v-model="form.goodsType" style="width: 100%">
                  <el-option label="液氢" value="液氢" />
                  <el-option label="LNG" value="LNG" />
                  <el-option label="高压气氢" value="高压气氢" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="数量(kg)" prop="quantity">
                <el-input-number v-model="form.quantity" :min="1" :max="999999" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="提货地址" prop="startAddress">
            <el-input v-model="form.startAddress" placeholder="请输入装货起始地址" />
          </el-form-item>
          <el-form-item label="卸货地址" prop="endAddress">
            <el-input v-model="form.endAddress" placeholder="请输入目标卸货地址" />
          </el-form-item>

          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="期望装货时间" prop="expectTimeStart">
                <el-date-picker v-model="form.expectTimeStart" type="datetime" placeholder="选择装货时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="期望送达时间" prop="expectTimeEnd">
                <el-date-picker v-model="form.expectTimeEnd" type="datetime" placeholder="选择送达时间" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="报价方式" prop="biddingType">
            <el-radio-group v-model="form.biddingType">
              <el-radio :value="0">一口价</el-radio>
              <el-radio :value="1">公开竞价</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="预算金额" v-if="form.biddingType === 0" prop="budgetAmount">
            <el-input-number v-model="form.budgetAmount" :precision="2" :min="0" style="width: 100%" />
            <span class="form-hint">设置合理预算有助于快速匹配运力</span>
          </el-form-item>

          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="补充说明（选填）" />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" size="large" @click="handleSubmit" :loading="submitting">
              <el-icon v-if="!submitting"><Plus /></el-icon>
              {{ submitting ? '提交中...' : editingDraftId ? '更新草稿' : '立即发布' }}
            </el-button>
            <el-button size="large" @click="handleSaveDraft" :loading="savingDraft">{{ editingDraftId ? '保存修改' : '保存草稿' }}</el-button>
            <el-button size="large" @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>

    <!-- 发布须知 -->
    <div class="glass-card mt-16">
      <div class="card-header">
        <span><el-icon><InfoFilled /></el-icon> 发布须知</span>
      </div>
      <div class="card-body">
        <ul class="tips-list">
          <li>请确保填写的地址信息准确，以便运力方准确评估运输距离和报价。</li>
          <li>一口价模式下，系统将根据市场行情给出建议价格区间。</li>
          <li>公开竞价模式下，您可以在报价中选择最优方案进行合作。</li>
          <li>发布后需求将在大厅中公开展示，所有符合条件的运力方均可查看和报价。</li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Plus, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const route = useRoute()
const pageLoading = ref(false)
const submitting = ref(false)
const savingDraft = ref(false)
const formRef = ref()
const editingDraftId = ref(null)

const emptyForm = () => ({
  goodsType: '液氢',
  quantity: 100,
  startAddress: '',
  endAddress: '',
  expectTimeStart: '',
  expectTimeEnd: '',
  biddingType: 0,
  budgetAmount: 50000,
  remark: ''
})
const form = ref(emptyForm())

const rules = {
  goodsType: [{ required: true, message: '请选择货物类型', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  startAddress: [{ required: true, message: '请输入提货地址', trigger: 'blur' }],
  endAddress: [{ required: true, message: '请输入卸货地址', trigger: 'blur' }],
  expectTimeStart: [{ required: true, message: '请选择装货时间', trigger: 'change' }],
  expectTimeEnd: [{ required: true, message: '请选择送达时间', trigger: 'change' }],
  biddingType: [{ required: true, message: '请选择报价方式', trigger: 'change' }]
}

async function loadDraft(id) {
  pageLoading.value = true
  try {
    const res = await request.get(`/market/my-drafts`)
    const records = res.data?.records || res.data || []
    const draft = records.find(r => r.id == id)
    if (draft) {
      editingDraftId.value = draft.id
      form.value = {
        goodsType: draft.goodsType || '液氢',
        quantity: draft.quantity || 100,
        startAddress: draft.startAddress || '',
        endAddress: draft.endAddress || '',
        expectTimeStart: draft.expectTimeStart || '',
        expectTimeEnd: draft.expectTimeEnd || '',
        biddingType: draft.biddingType ?? 0,
        budgetAmount: draft.budgetAmount || 50000,
        remark: draft.remark || ''
      }
    }
  } catch { /* ignore */ }
  finally { pageLoading.value = false }
}

function handleReset() {
  formRef.value?.resetFields()
  form.value = emptyForm()
  editingDraftId.value = null
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (editingDraftId.value) {
      // 编辑草稿 → 更新草稿
      await request.put('/market/draft/update', { id: editingDraftId.value, ...form.value })
      ElMessage.success('草稿已更新')
    } else {
      // 新建 → 直接发布
      await request.post('/market/publish', { ...form.value })
      ElMessage.success('需求发布成功！已进入市场大厅')
    }
    handleReset()
  } catch {
    // handled by interceptor
  } finally {
    submitting.value = false
  }
}

async function handleSaveDraft() {
  savingDraft.value = true
  try {
    if (editingDraftId.value) {
      await request.put('/market/draft/update', { id: editingDraftId.value, ...form.value })
      ElMessage.success('草稿已更新')
    } else {
      await request.post('/market/draft/save', form.value)
      ElMessage.success('草稿已保存')
    }
  } catch {
    // handled by interceptor
  } finally {
    savingDraft.value = false
  }
}

onMounted(() => {
  const draftId = route.query.draftId
  if (draftId) loadDraft(draftId)
})
</script>

<style scoped>
.page { padding: 0; }
.page-header { margin-bottom: 24px; }
.page-title {
  font-size: 22px; font-weight: 700; color: #fff;
  display: flex; align-items: center; gap: 10px; margin: 0;
}
.page-title .el-icon { color: #3b82f6; }
.page-desc { color: #64748b; font-size: 13px; margin-top: 6px; }

.glass-card {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(51, 65, 85, 0.5);
  border-radius: 12px;
  transition: border-color 0.2s;
}
.glass-card:hover { border-color: rgba(59, 130, 246, 0.3); }
.card-header {
  display: flex; align-items: center; gap: 8px;
  padding: 14px 20px;
  border-bottom: 1px solid rgba(51, 65, 85, 0.5);
  color: #fff; font-weight: 600; font-size: 14px;
}
.card-body { padding: 24px 20px; }
.mt-16 { margin-top: 16px; }

.form-hint {
  margin-left: 12px; font-size: 12px; color: #64748b;
}

.dark-form {
  max-width: 800px;
}

/* Dark form overrides */
.dark-form :deep(.el-form-item__label) { color: #cbd5e1; }
.dark-form :deep(.el-input__wrapper) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
  box-shadow: none;
}
.dark-form :deep(.el-input__wrapper:hover) { border-color: #3b82f6; }
.dark-form :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
.dark-form :deep(.el-input__inner) { color: #e2e8f0; }
.dark-form :deep(.el-input__inner::placeholder) { color: #64748b; }
.dark-form :deep(.el-textarea__inner) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
  color: #e2e8f0;
}
.dark-form :deep(.el-textarea__inner:hover) { border-color: #3b82f6; }
.dark-form :deep(.el-textarea__inner:focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.3);
}
.dark-form :deep(.el-select .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
.dark-form :deep(.el-input-number .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
.dark-form :deep(.el-radio) { color: #cbd5e1; }
.dark-form :deep(.el-radio__inner) {
  background: rgba(30, 41, 59, 0.6);
  border-color: rgba(51, 65, 85, 0.5);
}
.dark-form :deep(.el-radio__input.is-checked .el-radio__inner) {
  background: #3b82f6;
  border-color: #3b82f6;
}

.tips-list {
  margin: 0; padding-left: 20px; color: #94a3b8; font-size: 13px; line-height: 2;
}

/* Date picker dark overrides */
:deep(.el-date-editor .el-input__wrapper) { background: rgba(30, 41, 59, 0.6); }
</style>
