<template>
  <div class="not-found">
    <div class="not-found-card">
      <div class="not-found-code">404</div>
      <h2 class="not-found-title">页面未找到</h2>
      <p class="not-found-desc">您访问的页面不存在或已被移除</p>
      <div class="not-found-actions">
        <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
        <el-button @click="$router.back()">返回上页</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.not-found {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 60vh;
}

.not-found-card {
  text-align: center;
}

.not-found-code {
  font-size: 120px;
  font-weight: 700;
  color: #c0c4cc;
  line-height: 1;
  letter-spacing: 8px;
}

.not-found-title {
  font-size: 20px;
  color: #303133;
  margin: 16px 0 8px;
}

.not-found-desc {
  font-size: 14px;
  color: #909399;
  margin-bottom: 24px;
}

.not-found-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}
</style>
