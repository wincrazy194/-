# 氢储运智能协同平台 V2.0

液氢/高压气氢物流运输管理平台，连接货主、承运方、平台运营商和政府监管机构。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Java 17 + Spring Boot 3.2.5 + MyBatis-Plus + MySQL 8.0 |
| 前端 Web | Vue 3.5 + Vite 8 + Element Plus + ECharts 6 + 高德地图 |
| 移动端 | uni-app（编译到 Android / iOS / 微信小程序） |
| 缓存 | Redis |
| 时序数据 | InfluxDB 2.x（车辆 GPS 轨迹和传感器数据） |
| 消息通信 | MQTT（嵌入式 Moquette Broker） |
| 对象存储 | MinIO |

## 快速启动

### 1. 环境准备

```bash
cp .env.example .env
# 编辑 .env，填入高德地图 Key 等必要配置
```

### 2. 演示模式（推荐入门）

演示模式需要 MySQL 和 Redis：

```bash
# 启动依赖：MySQL + Redis
# 一键启动后端
bash start-demo.sh

# 启动前端
cd hydro-admin
npm install
npm run dev
```

访问 http://localhost:5173

演示账号：`admin_hd` / 密码：`123456`

### 3. 生产模式

```bash
cd hydro-platform
mvn clean package -DskipTests
java -jar hydro-application/target/hydro-application-*.jar
```

生产模式需要 MySQL + Redis + InfluxDB + MinIO + MQTT。

## 项目结构

```
├── hydro-platform/          # 后端 Spring Boot 多模块
│   ├── hydro-application/   # 启动引导
│   ├── hydro-auth/          # 认证、用户、角色
│   ├── hydro-resource/      # 车辆、储罐、路线
│   ├── hydro-market/        # 市场需求、竞价匹配
│   ├── hydro-order/         # 运输订单、状态机
│   ├── hydro-iot/           # MQTT、JT808、告警、BOG
│   └── hydro-common/        # 通用组件
├── hydro-admin/             # 前端 Vue 管理端
├── hydro-app-new/           # 移动端 uni-app
└── sql/                     # 数据库建表与种子数据
```

## 核心功能

- 货主发布需求 → 承运商竞价 → 智能匹配 → 自动生成订单
- 订单状态机：已创建→已指派→装货中→运输中→卸货中→已完成
- IoT 实时监控：MQTT 上报 → BOG 风险评估 → 告警 → WebSocket 推送
- 多租户数据隔离 + JWT 认证

## License

MIT
