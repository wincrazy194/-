// ============================================================
// 氢储运管理平台 App — 统一 Mock 数据源
// 与 Web 端 src/mock/data.js 数据对齐，保证跨端一致性
// ============================================================

// — 车辆监控 + 管理 —
export const mockVehicles = [
  { id: 1, plateNo: '沪A·H2001', vin: 'LHGCM12345678901', vehicleType: '氢燃料电池重卡', maxLoad: 20000, bindTankId: 1, bindTankNo: 'TK-001', status: 1, lng: 121.25, lat: 31.29, currentPressure: '1.05', currentTemperature: '-180.5', currentLiquidLevel: 72, bogRate: '0.32' },
  { id: 2, plateNo: '沪A·H2002', vin: 'LHGCM12345678902', vehicleType: '液氢运输槽车', maxLoad: 15000, bindTankId: 2, bindTankNo: 'TK-002', status: 1, lng: 120.27, lat: 30.18, currentPressure: '1.35', currentTemperature: '-155.0', currentLiquidLevel: 45, bogRate: '0.55' },
  { id: 3, plateNo: '沪A·H2003', vin: 'LHGCM12345678903', vehicleType: '管束车', maxLoad: 5000, bindTankId: 3, bindTankNo: 'TK-003', status: 1, lng: 119.82, lat: 31.35, currentPressure: '28.5', currentTemperature: '25.0', currentLiquidLevel: 88, bogRate: '0.62' },
  { id: 11, plateNo: '沪A·H2004', vin: 'LHGCM12345678904', vehicleType: '管束车', maxLoad: 25000, bindTankId: 4, bindTankNo: 'TK-004', status: 0, lng: 121.45, lat: 31.22, currentPressure: '0.98', currentTemperature: '-185.0', currentLiquidLevel: 60, bogRate: '0.28' }
]

// — 驾驶员任务 —
export const mockDriverTasks = [
  { id: 1, orderNo: 'HY-ORD-20260601003', displayNo: 'HY-00001', cargoDesc: '高压气氢 200kg', goodsType: '高压气氢', plateNo: '沪A·H2003', stateMachine: 'ON_WAY', startAddress: '杭州萧山化工园区', endAddress: '上海嘉定氢能产业园', updateTime: new Date(Date.now()-2*3600000).toISOString() },
  { id: 2, orderNo: 'HY-ORD-20260601001', displayNo: '20260601002', cargoDesc: '液氢 500kg', goodsType: '液氢', plateNo: '沪A·H2001', stateMachine: 'DISPATCHED', startAddress: '北京朝阳储氢站A区', endAddress: '天津滨海新区港口', updateTime: '2026-06-01T08:00:00' },
  { id: 3, orderNo: 'HY-ORD-20260530005', displayNo: '20260601003', cargoDesc: '液氢 350kg 成都至重庆', goodsType: '液氢', plateNo: '沪A·H2001', stateMachine: 'FINISHED', startAddress: '成都双流氢能基地', endAddress: '重庆渝北区港口', updateTime: '2026-05-30T15:00:00' },
  { id: 4, orderNo: 'HY-ORD-20260601002', displayNo: '20260601004', cargoDesc: '液氢 800kg', goodsType: '液氢', plateNo: '沪A·H2002', stateMachine: 'LOADING', startAddress: '北京朝阳储氢站A区', endAddress: '天津滨海新区港口', updateTime: '2026-06-01T09:30:00' }
]

// — 仓管待办 —
export const mockWarehouseOrders = [
  { id: 1, orderNo: 'HY-ORD-20260601001', displayNo: 'HY-10001', goodsType: '液氢', cargoWeight: 500, plateNo: '沪A·H2001', driverName: '孙磊', stateMachine: 'DISPATCHED', startAddress: '杭州市萧山区化工园区', endAddress: '上海市嘉定区氢能产业园', updateTime: new Date(Date.now()-1800000).toISOString(), nodeStatus: '待装货' },
  { id: 2, orderNo: 'HY-ORD-20260601003', displayNo: '20260601002', goodsType: '高压气氢', cargoWeight: 200, plateNo: '沪A·H2003', driverName: '林涛', stateMachine: 'ON_WAY', startAddress: '成都市双流区氢能基地', endAddress: '重庆市渝北区港口', updateTime: new Date(Date.now()-7200000).toISOString(), nodeStatus: '在途运输' },
  { id: 3, orderNo: 'HY-ORD-20260601004', displayNo: '20260601003', goodsType: '液氢', cargoWeight: 600, plateNo: '浙A·Q3001', driverName: '孙磊', stateMachine: 'UNLOADING', startAddress: '广州市黄埔区储氢基地', endAddress: '深圳市南山区科技园', updateTime: '2026-06-01T14:00:00', nodeStatus: '待卸货' }
]

// — 告警 —
export const mockAlarms = [
  { id: 1, alarmType: 'PRESSURE', alarmContent: '储罐压力超限 1.35MPa，阈值1.20MPa', alarmLevel: 2, location: 'G4京港澳高速 湖南段', status: 0, createTime: new Date().toISOString() },
  { id: 2, alarmType: 'TEMP', alarmContent: '温度偏高 -148℃，阈值-150℃', alarmLevel: 1, location: '京沪高速 K125+300', status: 0, createTime: new Date(Date.now()-3600000).toISOString() },
  { id: 3, alarmType: 'SPEED', alarmContent: '车辆超速 92km/h，限速80km/h', alarmLevel: 1, location: 'G50沪渝高速 重庆段', status: 1, createTime: new Date(Date.now()-7200000).toISOString() }
]

// — 设施监控 —
export const mockMonitorTanks = [
  { id: 1, name: 'TK-001 移动储罐', tankType: 'MOBILE', status: 1, pressure: 1.05, temperature: -180.5, liquidLevel: 72, bogRate: 0.32, h2: 0.5 },
  { id: 2, name: 'TK-002 移动储罐', tankType: 'MOBILE', status: 1, pressure: 1.35, temperature: -155.0, liquidLevel: 45, bogRate: 0.55, h2: 0.8 },
  { id: 3, name: 'TK-003 固定储罐', tankType: 'FIXED', status: 1, pressure: 28.5, temperature: 25.0, liquidLevel: 88, bogRate: 0.62, h2: 1.2 }
]

// — 消息通知 —
export const mockMessages = [
  { id: 1, msgType: 'ORDER', title: '新任务分配', content: '调度员已向您分配运输任务 HY-ORD-20260601003，请查看详情。', isRead: false, createTime: new Date(Date.now()-300000).toISOString() },
  { id: 2, msgType: 'ALARM', title: 'BOG 高风险预警', content: '车辆沪A·H2001 储罐BOG蒸发率 0.52%/h 超过高风险阈值，建议就近泄压。', isRead: false, createTime: new Date(Date.now()-900000).toISOString() },
  { id: 3, msgType: 'SYSTEM', title: '系统通知', content: '您绑定的储罐 TK-001 下次检验日期为 2026-07-15，请提前安排。', isRead: true, createTime: new Date(Date.now()-3600000).toISOString() },
  { id: 4, msgType: 'ORDER', title: '签收确认提醒', content: '订单 HY-ORD-20260530005 已于昨日完成签收，请确认回单信息。', isRead: true, createTime: new Date(Date.now()-86400000).toISOString() },
  { id: 5, msgType: 'ALARM', title: '压力超限告警', content: '车辆沪A·H2002 罐内压力 1.38MPa 超过预警阈值，请立即检查。', isRead: false, createTime: new Date(Date.now()-1800000).toISOString() }
]

// — 消息类型图标映射 —
export const MSG_TYPE_ICONS = { 'ORDER':'📋', 'ALARM':'🔔', 'SYSTEM':'⚙️', 'DEMAND':'📦', 'CERTIFICATE':'📜' }

// — 中国主要城市 GCJ-02 坐标（地图降级用）—
export const CITY_COORDS = {
  '杭州':[120.15,30.28],'上海':[121.47,31.23],'北京':[116.40,39.90],'天津':[117.20,39.13],
  '南京':[118.78,32.04],'成都':[104.07,30.57],'重庆':[106.55,29.57],'广州':[113.26,23.13],
  '深圳':[114.07,22.62],'武汉':[114.30,30.60],'西安':[108.95,34.27],'合肥':[117.23,31.82],
  '嘉兴':[120.76,30.75],'昆山':[120.98,31.38],'苏州':[120.59,31.30],'宁波':[121.54,29.87],
  '廊坊':[116.68,39.52],'东莞':[113.75,23.05],'内江':[105.06,29.58],'滁州':[118.32,32.30]
}

// 从地址字符串中匹配城市坐标
export function findCity(addr) {
  if (!addr) return null
  for (var k in CITY_COORDS) { if (addr.indexOf(k) >= 0) return CITY_COORDS[k] }
  return null
}
