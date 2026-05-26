// 图标映射 — 统一管理所有 SVG 图标路径
// 用法：import { icon } from '@/common/icons.js'
//       <image :src="icon('task')" style="width:24px;height:24px" mode="aspectFit" />

var BASE = '/static/icons/'

var MAP = {
  task: BASE + 'icon-task.svg',
  vehicle: BASE + 'icon-vehicle.svg',
  alert: BASE + 'icon-alert.svg',
  profile: BASE + 'icon-profile.svg',
  warehouse: BASE + 'icon-warehouse.svg',
  facility: BASE + 'icon-facility.svg',
  message: BASE + 'icon-message.svg',
  scan: BASE + 'icon-scan.svg',
  exception: BASE + 'icon-exception.svg',
  order: BASE + 'icon-order.svg',
  photo: BASE + 'icon-photo.svg',
  location: BASE + 'icon-location.svg',
  clock: BASE + 'icon-clock.svg',
  nav: BASE + 'icon-nav.svg',
  chevronRight: BASE + 'icon-chevron-right.svg',
  back: BASE + 'icon-back.svg',
  emptyBox: BASE + 'icon-empty-box.svg'
}

export function icon(name) { return MAP[name] || '' }
export default MAP
