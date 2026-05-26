<template>
  <view class="tab-bar">
    <view class="tab-bar-inner">
      <view
        v-for="(tab, idx) in tabs"
        :key="tab.path"
        class="tab-item"
        :class="{ active: idx === selected }"
        @tap="switchTab(idx)"
      >
        <image :src="iconPath(tab.icon)" class="tab-icon" mode="aspectFit" />
        <text class="tab-text">{{ tab.text }}</text>
      </view>
    </view>
  </view>
</template>

<script>
import { getTabs, getTabIndex } from '@/common/role.js'
import { icon } from '@/common/icons.js'

export default {
  data() {
    return {
      tabs: [],
      selected: 0
    }
  },
  created() {
    this.tabs = getTabs()
    this.detectCurrent()
  },
  methods: {
    iconPath(name) {
      return icon(name)
    },
    switchTab(idx) {
      if (idx === this.selected) return
      var tab = this.tabs[idx]
      if (!tab) return
      this.selected = idx
      uni.reLaunch({ url: tab.path })
    },
    detectCurrent() {
      var pages = getCurrentPages()
      if (!pages.length) return
      var route = '/' + pages[pages.length - 1].route
      this.selected = getTabIndex(this.tabs, route)
    }
  }
}
</script>

<style scoped>
.tab-bar {
  position: fixed; bottom: 12px; left: 16px; right: 16px; z-index: 9999;
}
.tab-bar-inner {
  display: flex; align-items: center;
  height: 64px; padding: 0 4px;
  background: rgba(17, 24, 39, 0.97);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
}
.tab-item {
  position: relative; flex: 1; height: 52px;
  display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  border-radius: 12px; gap: 4px;
}
.tab-item.active { background: rgba(99, 102, 241, 0.10); }
.tab-icon {
  width: 22px; height: 22px; opacity: 0.45;
}
.tab-item.active .tab-icon { opacity: 1; }
.tab-text {
  font-size: 10px; font-weight: 500; line-height: 1;
  color: #64748b;
}
.tab-item.active .tab-text { color: #818cf8; }
</style>
