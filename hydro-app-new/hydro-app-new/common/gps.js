// GPS 位置校验工具

// Haversine 公式计算两点距离（米）
export function haversine(lat1, lng1, lat2, lng2) {
  const R = 6371000 // 地球半径（米）
  const toRad = d => d * Math.PI / 180
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

// 距离格式化
export function fmtDistance(m) {
  if (m < 1000) return Math.round(m) + 'm'
  return (m / 1000).toFixed(1) + 'km'
}

// 获取当前 GPS 位置
export function getCurrentLocation() {
  return new Promise((resolve) => {
    uni.getLocation({
      type: 'gcj02',
      success: (r) => resolve({ lat: r.latitude, lng: r.longitude, ok: true }),
      fail: () => resolve({ lat: 0, lng: 0, ok: false })
    })
  })
}

// 校验结果
const THRESHOLD_METERS = 500 // 合理操作范围（米）

export function validateRange(distanceMeters) {
  if (distanceMeters <= THRESHOLD_METERS) {
    return { ok: true, level: 'ok', label: '范围内', color: '#4ade80' }
  }
  if (distanceMeters <= 2000) {
    return { ok: true, level: 'warn', label: '较远(' + fmtDistance(distanceMeters) + ')', color: '#fbbf24' }
  }
  return { ok: false, level: 'far', label: '过远(' + fmtDistance(distanceMeters) + ')', color: '#f87171' }
}

// 完整校验：获取当前位置 → 计算距离 → 返回结果
export async function checkLocation(targetLat, targetLng) {
  if (!targetLat || !targetLng) {
    return { ok: true, level: 'unknown', label: '无目标坐标', color: '#94a3b8', distance: 0 }
  }
  const cur = await getCurrentLocation()
  if (!cur.ok) {
    return { ok: true, level: 'unknown', label: 'GPS不可用', color: '#94a3b8', distance: 0 }
  }
  const dist = haversine(cur.lat, cur.lng, targetLat, targetLng)
  const result = validateRange(dist)
  return { ...result, distance: dist, curLat: cur.lat, curLng: cur.lng }
}
