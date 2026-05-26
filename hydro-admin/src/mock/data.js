/**
 * ============================================================
 * 氢储运管理平台 — 统一 Mock 数据源
 *
 * 所有前端页面的兜底模拟数据集中在此。
 * 相同实体在不同页面引用同一个对象，保证数据一致性。
 *
 * 使用方式:
 *   import { mockVehicles, mockTanks, mockOrders } from '@/mock/data'
 *
 * 真实 API 接好后，删除 import 即可切换到真实数据。
 * ============================================================
 */

// ========== 车辆监控（与数据库 biz_vehicle 对齐 + 详细地址） ==========
export const mockMonitorVehicles = [
  { id: 1, plateNo: '沪A·H2001', lng: 121.25, lat: 31.29, speed: 72, currentPressure: 1.05, currentTemperature: -180.5, status: 1, currentAddress: '上海市浦东新区临港氢能基地', tankType: 'MOBILE' },
  { id: 2, plateNo: '沪A·H2002', lng: 120.27, lat: 30.18, speed: 55, currentPressure: 1.38, currentTemperature: -152.0, status: 1, currentAddress: '杭州市萧山区化工园区B座', tankType: 'MOBILE' },
  { id: 3, plateNo: '沪A·H2003', lng: 119.82, lat: 31.35, speed: 85, currentPressure: 28.5, currentTemperature: 25.0, status: 1, currentAddress: 'G4京港澳高速湖南段（郴州市方向）', tankType: 'FIXED' },
  { id: 11, plateNo: '沪A·H2004', lng: 121.45, lat: 31.22, speed: 0, currentPressure: 0.98, currentTemperature: -185.0, status: 0, currentAddress: '上海市嘉定区安亭镇汽车城氢能产业园', tankType: 'MOBILE' },
]

// ========== 资源 / 车辆（API 真实值：/resource/vehicle/list）==========
export const mockVehicles = [
  { id: 1, plateNo: '沪A·H2001', vin: 'LHGCM12345678901', vehicleType: '氢燃料电池重卡', maxLoad: 20000, bindTankId: 1, bindTankNo: 'TK-001', status: 1, lng: 121.25, lat: 31.29 },
  { id: 2, plateNo: '沪A·H2002', vin: 'LHGCM12345678902', vehicleType: '液氢运输槽车', maxLoad: 15000, bindTankId: 2, bindTankNo: 'TK-002', status: 1, lng: 120.27, lat: 30.18 },
  { id: 3, plateNo: '沪A·H2003', vin: 'LHGCM12345678903', vehicleType: '管束车', maxLoad: 5000, bindTankId: 3, bindTankNo: 'TK-003', status: 1, lng: 119.82, lat: 31.35 },
  { id: 11, plateNo: '沪A·H2004', vin: 'LHGCM12345678904', vehicleType: '管束车', maxLoad: 25000, bindTankId: 4, bindTankNo: 'TK-004', status: 0, lng: 121.45, lat: 31.22 },
]

// ========== 资源 / 储罐 ==========
export const mockTanks = [
  { id: 1, tankNo: 'TK-001', tankType: '液氢储罐', capacity: 5000, maxPressure: 1.50, insulationFactor: 0.95, status: 1, currentPressure: 1.05, currentTemperature: -180.5, currentLiquidLevel: 72, bogRate: 0.32, h2Concentration: 0.5, sensorStatus: 1 },
  { id: 2, tankNo: 'TK-002', tankType: '液氢储罐', capacity: 3000, maxPressure: 1.20, insulationFactor: 0.92, status: 1, currentPressure: 1.35, currentTemperature: -155.0, currentLiquidLevel: 45, bogRate: 0.55, h2Concentration: 0.8, sensorStatus: 1 },
  { id: 3, tankNo: 'TK-003', tankType: '高压气氢储罐', capacity: 2000, maxPressure: 35.00, insulationFactor: 0.88, status: 1, currentPressure: 28.5, currentTemperature: 25.0, currentLiquidLevel: 88, bogRate: 0.62, h2Concentration: 1.2, sensorStatus: 2 },
  { id: 4, tankNo: 'TK-004', tankType: '液氢储罐', capacity: 8000, maxPressure: 1.80, insulationFactor: 0.96, status: 1, currentPressure: 0.98, currentTemperature: -185.0, currentLiquidLevel: 60, bogRate: 0.28, h2Concentration: 0.3, sensorStatus: 1 },
]

// ========== 资源 / 储氢设施 ==========
export const mockFacilities = [
  { id: 1, facilityNo: 'FAC-001', facilityName: '杭州液氢储氢站', facilityType: 'STORAGE_STATION', location: '杭州市萧山区化工园区A区', lng: 120.25, lat: 30.18, designCapacity: 5000, maxPressure: 45, contactName: '张工', contactPhone: '13800001111', status: 1 },
  { id: 2, facilityNo: 'FAC-002', facilityName: '上海加氢站', facilityType: 'REFUELING_STATION', location: '上海市嘉定区汽车城路', lng: 121.25, lat: 31.29, designCapacity: 2000, maxPressure: 35, contactName: '李工', contactPhone: '13800001112', status: 1 },
  { id: 3, facilityNo: 'FAC-003', facilityName: '南京中转站', facilityType: 'TRANSFER_POINT', location: '南京市六合区化工园', lng: 118.78, lat: 32.06, designCapacity: 3000, maxPressure: 40, contactName: '王工', contactPhone: '13800001113', status: 1 },
  { id: 4, facilityNo: 'FAC-004', facilityName: '天津储氢站', facilityType: 'STORAGE_STATION', location: '天津市滨海新区', lng: 117.70, lat: 39.00, designCapacity: 6000, maxPressure: 50, contactName: '赵工', contactPhone: '13800001114', status: 1 },
]

// ========== 资源 / 检验提醒（天数基于当前日期动态计算） ==========
export function createMockInspections() {
  const now = new Date()
  const fmt = d => d.toISOString().slice(0, 10)
  const addDays = (d, n) => { const r = new Date(d); r.setDate(r.getDate() + n); return r }
  const data = [
    { id: 1, targetType: 'TANK', targetNo: 'TK-001', inspectionType: '日常巡检', lastInspectionDate: fmt(addDays(now, -15)), nextInspectionDate: fmt(addDays(now, 2)), status: 1 },
    { id: 2, targetType: 'TANK', targetNo: 'TK-002', inspectionType: '日常巡检', lastInspectionDate: fmt(addDays(now, -18)), nextInspectionDate: fmt(addDays(now, -1)), status: 1 },
    { id: 3, targetType: 'TANK', targetNo: 'TK-003', inspectionType: '定期检修', lastInspectionDate: fmt(addDays(now, -45)), nextInspectionDate: fmt(addDays(now, 10)), status: 1 },
    { id: 4, targetType: 'VEHICLE', targetNo: '京A00001', inspectionType: '年检', lastInspectionDate: '2025-05-15', nextInspectionDate: fmt(addDays(now, 20)), status: 1 },
    { id: 5, targetType: 'VEHICLE', targetNo: '京B00002', inspectionType: '年检', lastInspectionDate: '2025-03-20', nextInspectionDate: fmt(addDays(now, -60)), status: 1 },
  ]
  const calcDays = (dateStr) => { const t = new Date(dateStr); return Math.ceil((t - now) / (1000 * 60 * 60 * 24)) }
  return data.map(d => ({ ...d, daysLeft: calcDays(d.nextInspectionDate) }))
}

// ========== 人员 ==========
export const mockPersonnel = [
  { id: 1, username: 'admin', realName: '系统管理员', phone: '13800001111', roleId: 1, roleName: '超级管理员', status: 1 },
  { id: 2, username: 'dispatcher01', realName: '王调度', phone: '13800001112', roleId: 2, roleName: '调度员', status: 1 },
  { id: 3, username: 'driver01', realName: '赵师傅', phone: '13800001113', roleId: 3, roleName: '驾驶员', status: 1 },
  { id: 4, username: 'driver02', realName: '刘师傅', phone: '13800001114', roleId: 3, roleName: '驾驶员', status: 1 },
  { id: 5, username: 'carrier01', realName: '承运管理员', phone: '13900002222', roleId: 5, roleName: '承运方管理员', status: 1 },
  { id: 6, username: 'dispatcher02', realName: '李调度', phone: '13800001115', roleId: 2, roleName: '调度员', status: 1 },
  { id: 7, username: 'driver03', realName: '张师傅', phone: '13800001116', roleId: 3, roleName: '驾驶员', status: 0 },
  { id: 8, username: 'driver04', realName: '陈师傅', phone: '13800001117', roleId: 3, roleName: '驾驶员', status: 1 },
]

// ========== 订单（8条，覆盖全部状态机）==========
export const mockOrders = [
  { id: 1, orderNo: 'HY-ORD-20260601001', cargoDesc: '液氢 500kg，杭州→上海', cargoWeight: 500, goodsType: '液氢', plateNo: '沪A·H2001', vehiclePlate: '沪A·H2001', stateMachine: 'DISPATCHED', startAddress: '杭州市萧山区化工园区B座', endAddress: '上海市嘉定区氢能产业园', totalFee: 43500, driverName: '孙磊', driverUserId: 3, vehicleId: 1, createTime: '2026-06-01T08:00:00', updateTime: '2026-06-01T08:00:00' },
  { id: 2, orderNo: 'HY-ORD-20260601002', cargoDesc: '液氢 800kg，北京→天津', cargoWeight: 800, goodsType: '液氢', plateNo: '沪A·H2002', vehiclePlate: '沪A·H2002', stateMachine: 'LOADING', startAddress: '北京市朝阳区化工园区储氢站A区', endAddress: '天津市滨海新区港口', totalFee: 38000, driverName: '周强', driverUserId: 4, vehicleId: 2, createTime: '2026-06-01T09:30:00', updateTime: '2026-06-01T09:30:00' },
  { id: 3, orderNo: 'HY-ORD-20260601003', cargoDesc: '高压气氢 200kg，南京→合肥', cargoWeight: 200, goodsType: '高压气氢', plateNo: '沪A·H2003', vehiclePlate: '沪A·H2003', stateMachine: 'ON_WAY', startAddress: '南京市江宁区氢能谷', endAddress: '合肥市蜀山区高新区', totalFee: 22000, driverName: '林涛', driverUserId: 3, vehicleId: 3, createTime: '2026-06-01T06:00:00', updateTime: new Date(Date.now() - 2 * 3600000).toISOString() },
  { id: 4, orderNo: 'HY-ORD-20260601004', cargoDesc: '液氢 600kg，广州→深圳', cargoWeight: 600, goodsType: '液氢', plateNo: '浙A·Q3001', vehiclePlate: '浙A·Q3001', stateMachine: 'UNLOADING', startAddress: '广州市黄埔区储氢基地', endAddress: '深圳市南山区科技园', totalFee: 28000, driverName: '孙磊', driverUserId: 3, vehicleId: 4, createTime: '2026-06-01T14:00:00', updateTime: '2026-06-01T14:00:00' },
  { id: 5, orderNo: 'HY-ORD-20260530005', cargoDesc: '液氢 350kg，成都→重庆', cargoWeight: 350, goodsType: '液氢', plateNo: '沪A·H2001', vehiclePlate: '沪A·H2001', stateMachine: 'FINISHED', startAddress: '成都市双流区氢能基地', endAddress: '重庆市渝北区港口', totalFee: 32000, driverName: '孙磊', driverUserId: 3, vehicleId: 1, createTime: '2026-05-30T07:00:00', updateTime: '2026-05-30T15:00:00' },
  { id: 6, orderNo: 'HY-ORD-20260530006', cargoDesc: '液氢 700kg，天津→石家庄', cargoWeight: 700, goodsType: '液氢', plateNo: '沪A·H2002', vehiclePlate: '沪A·H2002', stateMachine: 'FINISHED', startAddress: '天津市滨海新区港口', endAddress: '河北省石家庄市高新区', totalFee: 41000, driverName: '周强', driverUserId: 4, vehicleId: 2, createTime: '2026-05-30T08:00:00', updateTime: '2026-05-30T16:00:00' },
  { id: 7, orderNo: 'HY-ORD-20260528007', cargoDesc: '高压气氢 120kg，上海→苏州', cargoWeight: 120, goodsType: '高压气氢', plateNo: '沪A·H2003', vehiclePlate: '沪A·H2003', stateMachine: 'FINISHED', startAddress: '上海市嘉定区氢能产业园', endAddress: '苏州市工业园区', totalFee: 15000, driverName: '林涛', driverUserId: 3, vehicleId: 3, createTime: '2026-05-28T09:00:00', updateTime: '2026-05-28T17:00:00' },
  { id: 8, orderNo: 'HY-ORD-20260525008', cargoDesc: '液氢 250kg，合肥→武汉', cargoWeight: 250, goodsType: '液氢', plateNo: '浙A·Q3001', vehiclePlate: '浙A·Q3001', stateMachine: 'CANCELLED', startAddress: '合肥市蜀山区高新区', endAddress: '武汉市洪山区', totalFee: 19000, driverName: '孙磊', driverUserId: 3, vehicleId: 4, createTime: '2026-05-25T10:00:00', updateTime: '2026-05-25T11:00:00' },
]

// ========== 仓管待办（8条，完整仓储全景）==========
export const mockWarehouseOrders = [
  { id: 1, orderNo: 'HY-ORD-20260601001', plateNo: '沪A·H2001', goodsType: '液氢', cargoWeight: 500, stateMachine: 'DISPATCHED', driverName: '孙磊', updateTime: '2026-06-01T08:00:00', startAddress: '杭州市萧山区化工园区B座', endAddress: '上海市嘉定区氢能产业园' },
  { id: 2, orderNo: 'HY-ORD-20260601002', plateNo: '沪A·H2002', goodsType: '液氢', cargoWeight: 800, stateMachine: 'LOADING', driverName: '周强', updateTime: '2026-06-01T09:30:00', startAddress: '北京市朝阳区化工园区储氢站A区', endAddress: '天津市滨海新区港口' },
  { id: 3, orderNo: 'HY-ORD-20260601003', plateNo: '沪A·H2003', goodsType: '高压气氢', cargoWeight: 200, stateMachine: 'ON_WAY', driverName: '林涛', updateTime: new Date(Date.now() - 2 * 3600000).toISOString(), startAddress: '南京市江宁区氢能谷', endAddress: '合肥市蜀山区高新区' },
  { id: 4, orderNo: 'HY-ORD-20260601004', plateNo: '浙A·Q3001', goodsType: '液氢', cargoWeight: 600, stateMachine: 'UNLOADING', driverName: '吴斌', updateTime: '2026-06-01T14:00:00', startAddress: '广州市黄埔区储氢基地', endAddress: '深圳市南山区科技园' },
  { id: 5, orderNo: 'HY-ORD-20260601005', plateNo: '浙A·Q3002', goodsType: '液氢', cargoWeight: 700, stateMachine: 'DISPATCHED', driverName: '孙磊', updateTime: '2026-06-01T15:00:00', startAddress: '武汉市洪山区光谷氢能中心', endAddress: '长沙市岳麓区高新区' },
  { id: 6, orderNo: 'HY-ORD-20260601006', plateNo: '沪A·H2001', goodsType: '液氢', cargoWeight: 300, stateMachine: 'ON_WAY', driverName: '周强', updateTime: new Date(Date.now() - 1.5 * 3600000).toISOString(), startAddress: '上海市嘉定区氢能产业园', endAddress: '苏州市工业园区' },
  { id: 7, orderNo: 'HY-ORD-20260601007', plateNo: '沪A·H2002', goodsType: '液氢', cargoWeight: 400, stateMachine: 'DISPATCHED', driverName: '林涛', updateTime: '2026-06-01T16:30:00', startAddress: '重庆市渝北区港口', endAddress: '成都市双流区氢能基地' },
  { id: 8, orderNo: 'HY-ORD-20260601008', plateNo: '浙A·Q3001', goodsType: '高压气氢', cargoWeight: 150, stateMachine: 'UNLOADING', driverName: '吴斌', updateTime: '2026-06-01T17:00:00', startAddress: '合肥市蜀山区高新区', endAddress: '武汉市洪山区光谷氢能中心' },
]

// ========== 市场 / 需求（6条，含全国主要城市）==========
export const mockDemands = [
  { id: 1, demandNo: 'DM-20260601-001', goodsType: '液氢', quantity: 500, startAddress: '北京市朝阳区化工园区', startLngLat: '116.50,39.90', endAddress: '上海市浦东新区临港新城', endLngLat: '121.90,30.90', budgetAmount: 85000, biddingType: 1, status: 0, bidCount: 2, createTime: '2026-06-01 08:00:00' },
  { id: 2, demandNo: 'DM-20260601-002', goodsType: '高压气氢', quantity: 200, startAddress: '天津市滨海新区', startLngLat: '117.70,39.00', endAddress: '河北省石家庄市高新区', endLngLat: '114.50,38.00', budgetAmount: 35000, biddingType: 2, status: 0, bidCount: 1, createTime: '2026-06-01 09:00:00' },
  { id: 3, demandNo: 'DM-20260601-003', goodsType: '液氢', quantity: 800, startAddress: '上海市嘉定区安亭镇', startLngLat: '121.20,31.30', endAddress: '江苏省南京市江宁区', endLngLat: '118.80,31.90', budgetAmount: 120000, biddingType: 1, status: 1, bidCount: 3, createTime: '2026-06-01 10:00:00' },
  { id: 4, demandNo: 'DM-20260601-004', goodsType: 'LNG', quantity: 300, startAddress: '广州市黄埔区', startLngLat: '113.50,23.10', endAddress: '深圳市南山区', endLngLat: '114.00,22.50', budgetAmount: 45000, biddingType: 1, status: 2, bidCount: 2, createTime: '2026-06-01 11:00:00' },
  { id: 5, demandNo: 'DM-20260601-005', goodsType: '液氢', quantity: 600, startAddress: '成都市双流区氢能基地', startLngLat: '104.07,30.67', endAddress: '重庆市渝北区港口', endLngLat: '106.55,29.57', budgetAmount: 68000, biddingType: 1, status: 0, bidCount: 0, createTime: '2026-06-01 12:00:00' },
  { id: 6, demandNo: 'DM-20260601-006', goodsType: '高压气氢', quantity: 100, startAddress: '武汉市洪山区光谷氢能中心', startLngLat: '114.35,30.52', endAddress: '长沙市岳麓区高新区', endLngLat: '112.94,28.23', budgetAmount: 18000, biddingType: 2, status: 0, bidCount: 0, createTime: '2026-06-01 13:00:00' },
]

// ========== 市场 / 报价 ==========
export const mockBids = [
  { id: 1, demandNo: 'DM-20260420-001', demandId: 1, goodsType: '液氢', quantity: 500, startAddress: '北京市朝阳区化工园区', endAddress: '上海市浦东新区临港新城', bidAmount: 82000, status: 0, remark: '可提供2台液氢运输车', createTime: '2026-04-20 10:00:00' },
  { id: 2, demandNo: 'DM-20260420-002', demandId: 2, goodsType: '高压气氢', quantity: 200, startAddress: '天津市滨海新区', endAddress: '河北省石家庄市高新区', bidAmount: 33000, status: 1, remark: '熟悉该路线', createTime: '2026-04-20 11:00:00' },
  { id: 3, demandNo: 'DM-20260421-003', demandId: 3, goodsType: '液氢', quantity: 800, startAddress: '上海市嘉定区安亭镇', endAddress: '江苏省南京市江宁区', bidAmount: 115000, status: 2, remark: '液氢专业运输', createTime: '2026-04-21 12:00:00' },
]

// ========== 我的任务（驾驶员，6条各状态）==========
export const mockDriverTasks = [
  { id: 1, orderNo: 'HY-ORD-20260601001', cargoDesc: '液氢 500kg，杭州→上海', cargoWeight: 500, plateNo: '沪A·H2001', stateMachine: 'DISPATCHED', startAddress: '杭州市萧山区化工园区B座', endAddress: '上海市嘉定区氢能产业园', updateTime: '2026-06-01T08:00:00' },
  { id: 2, orderNo: 'HY-ORD-20260601002', cargoDesc: '液氢 800kg，北京→天津', cargoWeight: 800, plateNo: '沪A·H2002', stateMachine: 'LOADING', startAddress: '北京市朝阳区化工园区储氢站A区', endAddress: '天津市滨海新区港口', updateTime: '2026-06-01T09:30:00' },
  { id: 3, orderNo: 'HY-ORD-20260601003', cargoDesc: '高压气氢 200kg，南京→合肥', cargoWeight: 200, plateNo: '沪A·H2003', stateMachine: 'ON_WAY', startAddress: '南京市江宁区氢能谷', endAddress: '合肥市蜀山区高新区', updateTime: new Date(Date.now() - 2 * 3600000).toISOString() },
  { id: 4, orderNo: 'HY-ORD-20260601004', cargoDesc: '液氢 600kg，广州→深圳', cargoWeight: 600, plateNo: '浙A·Q3001', stateMachine: 'UNLOADING', startAddress: '广州市黄埔区储氢基地', endAddress: '深圳市南山区科技园', updateTime: '2026-06-01T14:00:00' },
  { id: 5, orderNo: 'HY-ORD-20260530005', cargoDesc: '液氢 350kg，成都→重庆', cargoWeight: 350, plateNo: '沪A·H2001', stateMachine: 'FINISHED', startAddress: '成都市双流区氢能基地', endAddress: '重庆市渝北区港口', updateTime: '2026-05-30T15:00:00' },
  { id: 8, orderNo: 'HY-ORD-20260525008', cargoDesc: '液氢 250kg，合肥→武汉', cargoWeight: 250, plateNo: '浙A·Q3001', stateMachine: 'CANCELLED', startAddress: '合肥市蜀山区高新区', endAddress: '武汉市洪山区', updateTime: '2026-05-25T11:00:00' },
]

// ========== 告警（8条，各类型各等级各状态）==========
export const mockAlarms = [
  { id: 1, alarmType: 'PRESSURE', alarmContent: '储罐压力超过安全阈值，当前1.35MPa，阈值1.20MPa', alarmLevel: 2, location: '京港澳高速 K125+300', status: 0, handlerUserId: null, handlerUser: null, handlerRemark: null, createTime: '2026-06-01 11:20:00' },
  { id: 2, alarmType: 'TEMP', alarmContent: '储罐温度偏高，当前-148℃，阈值-150℃', alarmLevel: 1, location: '京港澳高速 K125+300', status: 0, handlerUserId: null, handlerUser: null, handlerRemark: null, createTime: '2026-06-01 11:15:00' },
  { id: 3, alarmType: 'GPS_DEVIATION', alarmContent: '车辆偏离规划路线超过600米', alarmLevel: 1, location: '广东省广州市白云区', status: 0, handlerUserId: null, handlerUser: null, handlerRemark: null, createTime: '2026-06-01 10:30:00' },
  { id: 4, alarmType: 'SPEED', alarmContent: '车辆超速行驶，当前85km/h，限速80km/h', alarmLevel: 1, location: 'G4京港澳高速 湖南段', status: 1, handlerUserId: 2, handlerUser: '黄丽', handlerRemark: '已电话提醒司机减速', createTime: '2026-06-01 10:45:00' },
  { id: 5, alarmType: 'BOG', alarmContent: 'BOG蒸发率超标，当前0.62%/h，阈值0.50%/h', alarmLevel: 2, location: '北京市朝阳区化工园区', status: 1, handlerUserId: 1, handlerUser: '张伟', handlerRemark: '已开启再液化系统', createTime: '2026-06-01 09:00:00' },
  { id: 6, alarmType: 'TEMP', alarmContent: 'TK-002储罐温度异常升至-155℃', alarmLevel: 2, location: '北京市朝阳区化工园区', status: 2, handlerUserId: 1, handlerUser: '张伟', handlerRemark: '误报，传感器校准后恢复', createTime: '2026-06-01 08:00:00' },
  { id: 7, alarmType: 'HYDROGEN_LEAK', alarmContent: '氢气浓度超标，当前1.2ppm', alarmLevel: 2, location: '杭州市萧山区化工园区A区', status: 0, handlerUserId: null, handlerUser: null, handlerRemark: null, createTime: '2026-06-01 12:00:00' },
  { id: 8, alarmType: 'SPEED', alarmContent: '车辆超速，当前92km/h，限速80km/h', alarmLevel: 2, location: '沪渝高速 重庆段', status: 1, handlerUserId: 2, handlerUser: '黄丽', handlerRemark: '已联系驾驶员放缓车速', createTime: '2026-06-01 13:00:00' },
]

// ========== 告警规则 ==========
export const mockAlarmRules = [
  { id: 1, ruleName: '罐压过高告警', alarmType: 'PRESSURE', condition: 'GT', thresholdValue: 1.20, thresholdValue2: null, alarmLevel: 2, notifyChannels: ['SMS', 'APP_PUSH', 'IN_APP'], deviceType: null, status: 1, remark: '储罐压力超过阈值触发告警' },
  { id: 2, ruleName: '罐温过高告警', alarmType: 'TEMP', condition: 'GT', thresholdValue: -150, thresholdValue2: null, alarmLevel: 2, notifyChannels: ['SMS', 'APP_PUSH', 'IN_APP'], deviceType: null, status: 1, remark: '储罐温度偏高触发告警' },
  { id: 3, ruleName: '车辆超速告警', alarmType: 'SPEED', condition: 'GT', thresholdValue: 80, thresholdValue2: null, alarmLevel: 1, notifyChannels: ['APP_PUSH', 'IN_APP'], deviceType: 'vehicle', status: 1, remark: '车辆超速行驶触发告警' },
  { id: 4, ruleName: 'GPS偏航告警', alarmType: 'GPS_DEVIATION', condition: 'GT', thresholdValue: 500, thresholdValue2: null, alarmLevel: 1, notifyChannels: ['APP_PUSH', 'IN_APP'], deviceType: 'vehicle', status: 1, remark: '车辆偏离规划路线触发告警' },
  { id: 5, ruleName: 'BOG蒸发率超标', alarmType: 'BOG', condition: 'GT', thresholdValue: 0.50, thresholdValue2: null, alarmLevel: 2, notifyChannels: ['SMS', 'APP_PUSH', 'IN_APP'], deviceType: null, status: 1, remark: 'BOG蒸发率超过安全阈值' },
]

// ========== 消息 / 站内信 ==========
export const mockInboxMessages = [
  { id: 1, title: '新需求通知', content: '您有一条新的运输需求待处理：液氢500kg从北京至上海，预算85000元', msgType: 'DEMAND', read: false, createTime: '2026-04-24 11:00:00' },
  { id: 2, title: '订单状态更新', content: '订单 HY-ORD-20260418-001 已进入运输中状态', msgType: 'ORDER', read: true, createTime: '2026-04-24 10:30:00' },
  { id: 3, title: '告警通知', content: '储罐 TK-002 压力超过安全阈值，请及时处理', msgType: 'ALARM', read: false, createTime: '2026-04-24 09:15:00' },
  { id: 4, title: '需求审核通过', content: '您的需求单 DM-20260420-001 已审核通过，可在市场大厅查看', msgType: 'DEMAND', read: false, createTime: '2026-04-23 16:00:00' },
  { id: 5, title: 'BOG蒸发率超标预警', content: 'TK-003储罐BOG蒸发率超过阈值，当前0.62%/h，请及时处理', msgType: 'ALARM', read: true, createTime: '2026-04-23 14:00:00' },
]

// ========== 系统 / 操作日志 ==========
export const mockAuditLogs = [
  { id: 1, module: 'ORDER', operType: 'CREATE', operDesc: '创建运输订单 HY-ORD-20260418-001', username: 'admin', ipAddr: '192.168.1.100', costMs: 156, status: 0, createTime: '2026-04-18T09:00:00' },
  { id: 2, module: 'AUTH', operType: 'LOGIN', operDesc: '用户登录成功', username: 'admin', ipAddr: '192.168.1.100', costMs: 234, status: 0, createTime: '2026-04-24T08:00:00' },
  { id: 3, module: 'MARKET', operType: 'HANDLE', operDesc: '确认需求单 DM-20260420-001 的承运方', username: 'dispatcher01', ipAddr: '192.168.1.101', costMs: 89, status: 0, createTime: '2026-04-20T10:30:00' },
  { id: 4, module: 'RESOURCE', operType: 'CREATE', operDesc: '新增液氢运输车 京A00001', username: 'admin', ipAddr: '192.168.1.100', costMs: 203, status: 0, createTime: '2026-04-15T14:20:00' },
  { id: 5, module: 'ALARM', operType: 'HANDLE', operDesc: '处理告警：车辆超速', username: 'dispatcher01', ipAddr: '192.168.1.101', costMs: 45, status: 0, createTime: '2026-04-23T15:00:00' },
]

// ========== 系统 / 配置 ==========
export const mockConfig = [
  { configGroup: 'amap', configKey: 'amap.key', configValue: 'your-amap-key-please-set-in-env', description: '高德地图API Key' },
  { configGroup: 'system', configKey: 'duty.phone', configValue: '400-000-0000', description: '值班电话' },
  { configGroup: 'system', configKey: 'system.name', configValue: '氢储运管理平台', description: '平台名称' },
  { configGroup: 'security', configKey: 'max.login.fail', configValue: '5', description: '最大登录失败次数' },
  { configGroup: 'notification', configKey: 'alarm.threshold', configValue: '3', description: '告警触发阈值' },
  { configGroup: 'bog', configKey: 'bog.threshold', configValue: '0.50', description: 'BOG蒸发率阈值(%/h)' },
]

// ========== 报表 / 运费 ==========
export const mockFinanceRoutes = [
  { route: '北京 → 上海', totalTrips: 12, avgCost: 8500, totalRevenue: 102000, profitMargin: 18.5 },
  { route: '天津 → 广州', totalTrips: 8, avgCost: 12000, totalRevenue: 96000, profitMargin: 12.3 },
  { route: '上海 → 南京', totalTrips: 15, avgCost: 4200, totalRevenue: 63000, profitMargin: 22.1 },
  { route: '广州 → 深圳', totalTrips: 20, avgCost: 2800, totalRevenue: 56000, profitMargin: 25.0 },
  { route: '成都 → 重庆', totalTrips: 10, avgCost: 3500, totalRevenue: 35000, profitMargin: 15.8 },
]

// ========== 报表 / 月度 ==========
export const mockMonthlyOrders = [
  { month: '2026-04', orderCount: 45, completedCount: 42, totalRevenue: 385000, avgCost: 8550 },
  { month: '2026-03', orderCount: 38, completedCount: 35, totalRevenue: 312000, avgCost: 8910 },
  { month: '2026-02', orderCount: 28, completedCount: 26, totalRevenue: 245000, avgCost: 9380 },
  { month: '2026-01', orderCount: 45, completedCount: 39, totalRevenue: 398000, avgCost: 10180 },
]

// ========== 租户 / 企业 ==========
export const mockTenants = [
  { id: 1, name: '华能氢源科技有限公司', enterpriseType: 'PLATFORM', creditCode: '91110105MA01XXXX1', contactName: '张经理', contactPhone: '13800001111', auditStatus: 1, status: 1, licenseUrl: null },
  { id: 2, name: '绿氢物流集团', enterpriseType: 'INTEGRATED', creditCode: '91310115MA02XXXX2', contactName: '李总', contactPhone: '13900002222', auditStatus: 1, status: 1, licenseUrl: null },
  { id: 3, name: '长三角加氢站', enterpriseType: 'REFUELING_STATION', creditCode: '91320105MA03XXXX3', contactName: '王站长', contactPhone: '13911112222', auditStatus: 0, status: 1, licenseUrl: null },
  { id: 4, name: '西部氢谷供应链', enterpriseType: 'INTEGRATED', creditCode: '91510105MA04XXXX4', contactName: '吴经理', contactPhone: '13977778888', auditStatus: 1, status: 1, licenseUrl: null },
  { id: 5, name: '成都氢能运输', enterpriseType: 'TRANSPORT_PROVIDER', creditCode: '91510105MA05XXXX5', contactName: '赵总', contactPhone: '13955556666', auditStatus: 1, status: 1, licenseUrl: null },
]

// ========== 平台 / 待审核企业 ==========
export const mockPendingAudits = [
  { id: 3, name: '长三角加氢站', enterpriseType: 'REFUELING_STATION', contactName: '王站长', contactPhone: '13911112222', creditCode: '91320105MA03XXXX3', auditStatus: 0, createTime: '2026-04-20 14:30:00' },
  { id: 6, name: '江淮氢能科技', enterpriseType: 'TRANSPORT_PROVIDER', contactName: '周总', contactPhone: '13966667777', creditCode: '91340105MA06XXXX6', auditStatus: 0, createTime: '2026-04-25 16:00:00' },
  { id: 7, name: '氢谷供应链', enterpriseType: 'INTEGRATED', contactName: '吴经理', contactPhone: '13977778888', creditCode: '91510105MA07XXXX7', auditStatus: 0, createTime: '2026-04-28 11:00:00' },
]

// ========== 仪表盘 / 企业驾驶舱 ==========
export const mockDashboardStats = {
  todayTrips: 8, todayTripsChange: 12, onlineVehicles: 4, totalVehicles: 5,
  vehicleOnlineRate: 80, onTimeRate: 91, pendingAlarms: 3, runningOrders: 5
}
export const mockDashboardTrendDays = (() => {
  const days = []; for (let i = 6; i >= 0; i--) { const d = new Date(); d.setDate(d.getDate() - i); days.push({ date: `${d.getMonth()+1}/${d.getDate()}`, count: Math.floor(Math.random() * 10 + 5) }); } return days
})()
export const mockDashboardAlarmStats = { info: 2, warning: 3, critical: 1 }
export const mockDashboardOrderTypes = { '液氢': 35, '高压气氢': 20, 'LNG': 15, '其他': 30 }

// ========== 设施监控卡（简化） ==========
export const mockMonitorTanks = [
  { id: 1, name: 'TK-001', tankType: 'MOBILE', status: 1, pressure: 1.05, temperature: -180.5, liquidLevel: 72, bogRate: 0.32, h2: 0.5, alarm: false },
  { id: 2, name: 'TK-002', tankType: 'MOBILE', status: 1, pressure: 1.35, temperature: -155.0, liquidLevel: 45, bogRate: 0.55, h2: 0.8, alarm: true },
  { id: 3, name: 'TK-003', tankType: 'FIXED', status: 1, pressure: 28.5, temperature: 25.0, liquidLevel: 88, bogRate: 0.62, h2: 1.2, alarm: true },
  { id: 4, name: 'TK-004', tankType: 'MOBILE', status: 1, pressure: 0.98, temperature: -185.0, liquidLevel: 60, bogRate: 0.28, h2: 0.3, alarm: false },
]
