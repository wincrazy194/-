<template>
  <view class="tab-bar">
    <view class="tab-bar-inner">
      <view
        v-for="(tab, idx) in tabs"
        :key="tab.path"
        class="tab-item"
        :class="{ active: idx === selected }"
        @tap="switchTab(idx, tab.path)"
      >
        <text class="tab-icon">{{ tab.icon }}</text>
        <text class="tab-text">{{ tab.text }}</text>
        <view v-if="tab.badge" class="tab-badge"><text class="tab-badge-text">{{ tab.badge > 99 ? '99+' : tab.badge }}</text></view>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    var tabs = [
      { text: '任务', icon: '\u{1F4CB}', path: '/pages/tasks/index' },
      { text: '车辆', icon: '\u{1F69B}', path: '/pages/vehicle/index' },
      { text: '预警', icon: '\u{1F514}', path: '/pages/alerts/index' },
      { text: '我的', icon: '\u{1F464}', path: '/pages/profile/index' }
    ]
    return { tabs: tabs, selected: 0, unreadBadge: 0 }
  },
  methods: {
    switchTab(idx, path) {
      this.selected = idx
      uni.switchTab({ url: path })
    },
    detectCurrent() {
      var pages = getCurrentPages()
      if (!pages.length) return
      var path = '/' + pages[pages.length - 1].route
      var self = this
      var idx = this.tabs.findIndex(function(t) { return path.startsWith(t.path) })
      if (idx >= 0) this.selected = idx
    }
  },
  created() {
    this.detectCurrent()
  }
}
</script>

<style>
.tab-bar { position: fixed; bottom: 12px; left: 16px; right: 16px; z-index: 9999; }
.tab-bar-inner {
  display: flex; align-items: center;
  height: 64px; padding: 0 4px;
  background: rgba(17,24,39,0.97);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.4);
}
.tab-item { position: relative; flex: 1; height: 52px; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: 12px; gap: 2px; }
.tab-item.active { background: rgba(99,102,241,0.10); }
.tab-icon { font-size: 18px; line-height: 1; }
.tab-text { font-size: 10px; font-weight: 500; line-height: 1; color: #64748b; }
.tab-item.active .tab-text { color: #818cf8; }
.tab-badge { position: absolute; top: 2px; right: 50%; transform: translateX(8px); min-width: 15px; height: 15px; border-radius: 8px; background: #f43f5e; display: flex; align-items: center; justify-content: center; }
.tab-badge-text { color: #fff; font-size: 9px; font-weight: 700; }
</style>
