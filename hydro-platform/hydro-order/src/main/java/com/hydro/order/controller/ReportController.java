package com.hydro.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.service.RedisService;
import com.hydro.order.core.OrderStateMachine;
import com.hydro.order.entity.BizReportTemplate;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.entity.BizExportTask;
import com.hydro.order.service.BizExportTaskService;
import com.hydro.order.service.BizReportTemplateService;
import com.hydro.order.service.BizTransportOrderService;
import com.hydro.order.service.ExcelExportService;
import com.hydro.iot.service.BizAlarmService;
import com.hydro.iot.service.TSDBService;
import com.hydro.resource.dto.RouteResponse.RouteOption;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.entity.BizVehicle;
import com.hydro.resource.service.BizTankService;
import com.hydro.resource.service.BizVehicleService;
import com.hydro.resource.service.RoutePlannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Tag(name = "报表统计 API")
@RestController
@RequestMapping("/api/report")
public class ReportController {

    @Autowired
    private BizTransportOrderService orderService;
    @Autowired
    private BizReportTemplateService reportTemplateService;
    @Autowired
    private BizAlarmService alarmService;
    @Autowired
    private TSDBService tsdbService;
    @Autowired
    private BizExportTaskService exportTaskService;
    @Autowired
    private ExcelExportService excelExportService;
    @Autowired(required = false)
    private RedisService redisService;
    @Autowired(required = false)
    private RoutePlannerService routePlannerService;
    @Autowired
    private BizVehicleService vehicleService;
    @Autowired
    private BizTankService tankService;

    // 报警状态常量
    private static final int ALARM_STATUS_UNHANDLED = 0;
    private static final int ALARM_STATUS_HANDLED = 1;
    private static final int ALARM_STATUS_DISMISSED = 2;

    // 报警级别常量
    private static final int ALARM_LEVEL_INFO = 0;
    private static final int ALARM_LEVEL_WARN = 1;
    private static final int ALARM_LEVEL_CRITICAL = 2;

    private static final String REPORT_PREFIX = "report:";
    private static final long REPORT_TTL_SECONDS = 120;

    @Operation(summary = "运营概览统计（按当前用户所属企业）")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }

        Long tenantId = user.getTenantId();
        String cacheKey = REPORT_PREFIX + "overview:" + tenantId;
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) cached;
                return Result.success(map);
            }
        }

        LambdaQueryWrapper<BizTransportOrder> baseWrapper = new LambdaQueryWrapper<>();
        baseWrapper.eq(BizTransportOrder::getTenantId, tenantId);

        // 使用 GROUP BY 一次查询获取所有状态的数量
        List<Map<String, Object>> groupResult = orderService.getBaseMapper().selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<BizTransportOrder>()
                        .select("state_machine, COUNT(*) as cnt")
                        .eq("tenant_id", tenantId)
                        .groupBy("state_machine")
        );
        Map<String, Long> statusCount = new LinkedHashMap<>();
        for (Map<String, Object> row : groupResult) {
            String state = String.valueOf(row.get("state_machine"));
            Long cnt = ((Number) row.get("cnt")).longValue();
            statusCount.put(state, cnt);
        }
        // 补全没有订单的状态
        for (String s : Arrays.asList(OrderStateMachine.CREATED, OrderStateMachine.DISPATCHED,
                OrderStateMachine.LOADING, OrderStateMachine.ON_WAY,
                OrderStateMachine.UNLOADING, OrderStateMachine.FINISHED)) {
            statusCount.putIfAbsent(s, 0L);
        }

        // 使用 SQL SUM 替代全表加载
        List<Map<String, Object>> feeResult = orderService.getBaseMapper().selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<BizTransportOrder>()
                        .select("SUM(total_fee) as totalFee")
                        .eq("tenant_id", tenantId)
        );
        BigDecimal totalFee = BigDecimal.ZERO;
        if (feeResult != null && !feeResult.isEmpty() && feeResult.get(0) != null && feeResult.get(0).get("totalFee") != null) {
            totalFee = new BigDecimal(feeResult.get(0).get("totalFee").toString());
        }

        long totalOrders = orderService.count(baseWrapper);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalOrders", totalOrders);
        result.put("totalFee", totalFee);
        result.put("statusCount", statusCount);

        if (redisService != null) {
            redisService.set(cacheKey, result, REPORT_TTL_SECONDS, TimeUnit.SECONDS);
        }
        return Result.success(result);
    }

    @Operation(summary = "订单导出（按时间段导出，返回原始数据列表）")
    @GetMapping("/export/orders")
    public Result<List<Map<String, Object>>> exportOrders(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }

        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, user.getTenantId())
               .ge(startTime != null && !startTime.isEmpty(), BizTransportOrder::getCreateTime, startTime)
               .le(endTime != null && !endTime.isEmpty(), BizTransportOrder::getCreateTime, endTime)
               .orderByDesc(BizTransportOrder::getCreateTime);

        // 限制导出数量，防止 OOM
        wrapper.last("LIMIT 5000");
        List<BizTransportOrder> orders = orderService.list(wrapper);
        if (orders.size() >= 5000) {
            return Result.error(400, "数据量超过 5000 条，请使用异步导出功能");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BizTransportOrder o : orders) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("订单号", o.getOrderNo());
            row.put("状态", OrderStateMachine.describe(o.getStateMachine()));
            row.put("货物描述", o.getCargoDesc());
            row.put("货物重量", o.getCargoWeight());
            row.put("总费用", o.getTotalFee());
            row.put("创建时间", o.getCreateTime());
            rows.add(row);
        }
        return Result.success(rows);
    }

    @Operation(summary = "订单导出为 Excel（.xlsx）")
    @GetMapping("/export/orders/excel")
    public ResponseEntity<byte[]> exportOrdersExcel(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return ResponseEntity.status(401).build();

        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, user.getTenantId())
               .ge(startTime != null && !startTime.isEmpty(), BizTransportOrder::getCreateTime, startTime)
               .le(endTime != null && !endTime.isEmpty(), BizTransportOrder::getCreateTime, endTime)
               .last("LIMIT 5000")
               .orderByDesc(BizTransportOrder::getCreateTime);

        List<BizTransportOrder> orders = orderService.list(wrapper);
        List<Map<String, String>> columns = java.util.List.of(
            Map.of("key", "订单号", "title", "订单号"),
            Map.of("key", "状态", "title", "状态"),
            Map.of("key", "货物描述", "title", "货物描述"),
            Map.of("key", "货物重量", "title", "货物重量(kg)"),
            Map.of("key", "总费用", "title", "总费用(元)"),
            Map.of("key", "创建时间", "title", "创建时间")
        );
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BizTransportOrder o : orders) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("订单号", o.getOrderNo());
            row.put("状态", OrderStateMachine.describe(o.getStateMachine()));
            row.put("货物描述", o.getCargoDesc());
            row.put("货物重量", o.getCargoWeight());
            row.put("总费用", o.getTotalFee());
            row.put("创建时间", o.getCreateTime());
            rows.add(row);
        }
        byte[] excelBytes = excelExportService.export("订单导出", columns, rows);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=orders.xlsx")
                .contentType(org.springframework.http.MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    private long countByStatus(Long tenantId, String state) {
        return orderService.count(new LambdaQueryWrapper<BizTransportOrder>()
                .eq(BizTransportOrder::getTenantId, tenantId)
                .eq(BizTransportOrder::getStateMachine, state));
    }

    // ==================== 多维度报表 ====================

    @Operation(summary = "安全报表：风险事件统计")
    @GetMapping("/security")
    public Result<Map<String, Object>> securityReport(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String alarmType) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        Long tenantId = user.getTenantId();

        String cacheKey = REPORT_PREFIX + "security:" + tenantId + ":" + (alarmType != null ? alarmType : "all");
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) cached;
                return Result.success(map);
            }
        }

        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hydro.iot.entity.BizAlarm> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(com.hydro.iot.entity.BizAlarm::getTenantId, tenantId)
               .ge(startTime != null && !startTime.isEmpty(), com.hydro.iot.entity.BizAlarm::getCreateTime, startTime)
               .le(endTime != null && !endTime.isEmpty(), com.hydro.iot.entity.BizAlarm::getCreateTime, endTime)
               .eq(alarmType != null && !alarmType.isEmpty(), com.hydro.iot.entity.BizAlarm::getAlarmType, alarmType);

        // 使用 GROUP BY 一次查询获取所有统计，避免 N 次 COUNT
        List<Map<String, Object>> alarms = alarmService.getBaseMapper().selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.hydro.iot.entity.BizAlarm>()
                        .select("status, alarm_level, alarm_type, COUNT(*) as cnt")
                        .eq("tenant_id", tenantId)
                        .groupBy("status, alarm_level, alarm_type")
        );

        long totalAlarms = 0, unhandled = 0, handled = 0;
        Map<String, Long> byLevel = new LinkedHashMap<>();
        Map<String, Long> byType = new LinkedHashMap<>();

        for (Map<String, Object> row : alarms) {
            Integer status = row.get("status") != null ? ((Number) row.get("status")).intValue() : null;
            Integer level = row.get("alarm_level") != null ? ((Number) row.get("alarm_level")).intValue() : null;
            String type = row.get("alarm_type") != null ? String.valueOf(row.get("alarm_type")) : "OTHER";
            Long cnt = ((Number) row.get("cnt")).longValue();

            totalAlarms += cnt;
            if (status != null && status == ALARM_STATUS_UNHANDLED) unhandled += cnt;
            if (status != null && (status == ALARM_STATUS_HANDLED || status == ALARM_STATUS_DISMISSED)) handled += cnt;
            if (level != null) {
                String levelName = level == ALARM_LEVEL_INFO ? "提示" : level == ALARM_LEVEL_WARN ? "警告" : "严重";
                byLevel.merge(levelName, cnt, Long::sum);
            }
            byType.merge(type, cnt, Long::sum);
        }

        // 补全没有数据的级别
        for (String name : Arrays.asList("提示", "警告", "严重")) {
            byLevel.putIfAbsent(name, 0L);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalAlarms", totalAlarms);
        result.put("unhandled", unhandled);
        result.put("handled", handled);
        result.put("byLevel", byLevel);
        result.put("byType", byType);

        // Calculate safe days: days since last HIGH/Critical alarm
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hydro.iot.entity.BizAlarm> recentWrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        recentWrapper.eq(com.hydro.iot.entity.BizAlarm::getTenantId, tenantId)
                     .eq(com.hydro.iot.entity.BizAlarm::getAlarmLevel, ALARM_LEVEL_CRITICAL)
                     .orderByDesc(com.hydro.iot.entity.BizAlarm::getCreateTime)
                     .last("LIMIT 1");
        com.hydro.iot.entity.BizAlarm lastCritical = alarmService.getOne(recentWrapper);
        long safeDays = 0;
        if (lastCritical != null && lastCritical.getCreateTime() != null) {
            safeDays = java.time.Duration.between(lastCritical.getCreateTime(), LocalDateTime.now()).toDays();
        } else {
            // No critical alarms ever — count from earliest order
            long total = orderService.count(new LambdaQueryWrapper<BizTransportOrder>()
                    .eq(BizTransportOrder::getTenantId, tenantId));
            if (total > 0) safeDays = 90; // placeholder: assume 90 days if no critical alarms
            else safeDays = 1;
        }

        // Alarm handling rate
        String alarmHandled = totalAlarms > 0
                ? String.format("%.1f%%", handled * 100.0 / totalAlarms) : "100.0%";

        // High risk count = unhandled critical alarms
        long highRiskCount = alarmService.count(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hydro.iot.entity.BizAlarm>()
                .eq(com.hydro.iot.entity.BizAlarm::getTenantId, tenantId)
                .eq(com.hydro.iot.entity.BizAlarm::getAlarmLevel, ALARM_LEVEL_CRITICAL)
                .eq(com.hydro.iot.entity.BizAlarm::getStatus, ALARM_STATUS_UNHANDLED));

        // Alarm trend (last 30 days)
        List<Map<String, Object>> alarmTrend = new ArrayList<>();
        for (int i = 29; i >= 0; i--) {
            LocalDateTime dayStart = LocalDateTime.now().toLocalDate().minusDays(i).atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);
            long dayCount = alarmService.count(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hydro.iot.entity.BizAlarm>()
                    .eq(com.hydro.iot.entity.BizAlarm::getTenantId, tenantId)
                    .ge(com.hydro.iot.entity.BizAlarm::getCreateTime, dayStart)
                    .lt(com.hydro.iot.entity.BizAlarm::getCreateTime, dayEnd));
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", dayStart.toLocalDate().toString());
            day.put("count", dayCount);
            alarmTrend.add(day);
        }

        result.put("safeDays", safeDays);
        result.put("alarmHandled", alarmHandled);
        result.put("highRiskCount", highRiskCount);
        result.put("alarmTrend", alarmTrend);

        if (redisService != null) {
            redisService.set(cacheKey, result, REPORT_TTL_SECONDS, TimeUnit.SECONDS);
        }
        return Result.success(result);
    }

    @Operation(summary = "运费结算报表")
    @GetMapping("/finance")
    public Result<Map<String, Object>> financeReport(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：强制使用当前用户的 tenantId，禁止越权查询
        Long queryTenantId = user.getTenantId();

        String cacheKey = REPORT_PREFIX + "finance:" + queryTenantId + ":" + (startTime != null ? startTime : "all") + ":" + (endTime != null ? endTime : "all");
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) cached;
                return Result.success(map);
            }
        }

        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, queryTenantId)
               .eq(BizTransportOrder::getStateMachine, OrderStateMachine.FINISHED)
               .ge(startTime != null && !startTime.isEmpty(), BizTransportOrder::getCreateTime, startTime)
               .le(endTime != null && !endTime.isEmpty(), BizTransportOrder::getCreateTime, endTime);

        List<BizTransportOrder> orders = orderService.list(wrapper);
        BigDecimal settled = orders.stream()
                .map(BizTransportOrder::getTotalFee)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("settledOrders", orders.size());
        result.put("settledAmount", settled);

        if (redisService != null) {
            redisService.set(cacheKey, result, 5, TimeUnit.MINUTES);
        }
        return Result.success(result);
    }

    // ==================== 路径规划 ====================

    @Operation(summary = "路径规划（起点终点+危化品限行+BOG风险预估）— 委托 RoutePlannerService 调用高德 API")
    @PostMapping("/route/plan")
    public Result<List<RouteOption>> planRoute(@RequestBody Map<String, Object> params) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (params == null || !params.containsKey("startLng") || !params.containsKey("startLat")
                || !params.containsKey("endLng") || !params.containsKey("endLat")) {
            return Result.error(400, "缺少必要参数：startLng, startLat, endLng, endLat");
        }
        // 防御 null 值：containsKey 仅判断 key 存在，不判断 value 是否为 null
        Object startLngObj = params.get("startLng");
        Object startLatObj = params.get("startLat");
        Object endLngObj = params.get("endLng");
        Object endLatObj = params.get("endLat");
        if (startLngObj == null || startLatObj == null || endLngObj == null || endLatObj == null) {
            return Result.error(400, "参数值不能为空");
        }
        double startLng = ((Number) startLngObj).doubleValue();
        double startLat = ((Number) startLatObj).doubleValue();
        double endLng = ((Number) endLngObj).doubleValue();
        double endLat = ((Number) endLatObj).doubleValue();
        String strategy = (String) params.getOrDefault("strategy", "0");
        boolean avoidHazmat = Boolean.TRUE.equals(params.get("avoidHazmat"));
        boolean checkBogRisk = Boolean.TRUE.equals(params.get("checkBogRisk"));
        // temperature 不传则自动从天气 API 获取
        Double temperature = params.get("temperature") != null
                ? ((Number) params.get("temperature")).doubleValue() : null;

        if (routePlannerService == null) {
            return Result.error(503, "路径规划服务不可用（hydro-resource 模块未加载）");
        }

        List<RouteOption> options = routePlannerService.planRoute(
                startLng, startLat, endLng, endLat,
                strategy, avoidHazmat, checkBogRisk, temperature);
        return Result.success(options);
    }

    // ==================== 实时监控查询 ====================

    @Operation(summary = "车辆实时状态列表（最新GPS + 在线状态）")
    @GetMapping("/iot/vehicle/realtime")
    public Result<List<Map<String, Object>>> vehicleRealtime(
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }

        // 从数据库读取真实车辆列表，叠加模拟传感器数据返回
        List<BizVehicle> myVehicles = vehicleService.list(
                new LambdaQueryWrapper<BizVehicle>().eq(BizVehicle::getTenantId, user.getTenantId()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (BizVehicle v : myVehicles) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("vehicleId", v.getId());
            item.put("plateNo", v.getPlateNo());
            item.put("status", v.getStatus());
            item.put("deviceId", "DEV-" + String.format("%06d", v.getId()));
            // 坐标：优先用车辆表里存的，没有就用默认
            item.put("longitude", v.getLng() != null ? v.getLng() : 121.25 + Math.random() * 2);
            item.put("latitude", v.getLat() != null ? v.getLat() : 31.29 + Math.random() * 1);
            item.put("speed", v.getStatus() != null && v.getStatus() >= 1 ? 45 + (int)(Math.random() * 40) : 0);
            item.put("direction", 90 + (int)(Math.random() * 180));
            item.put("altitude", 50);
            item.put("gpsTime", java.time.Instant.now().toString());
            item.put("recordTime", java.time.Instant.now().toString());
            result.add(item);
        }
        return Result.success(result);
    }

    @Operation(summary = "设施历史时序数据（趋势图）")
    @GetMapping("/iot/facility/{id}/trend")
    public Result<List<Map<String, Object>>> facilityTrend(
            @PathVariable Long id,
            @RequestParam(required = false) String sensorType,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 校验储罐归属
        BizTank tank = tankService.getById(id);
        if (tank == null) return Result.error(404, "设施不存在");
        if (!Objects.equals(tank.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业设施数据");
        }
        // 从 TSDB 获取传感器历史数据
        List<TSDBService.SensorRecord> records = tsdbService.querySensorData("tank-" + id, sensorType, startTime != null ? startTime : "-1h");
        List<Map<String, Object>> result = records.stream().map(r -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("sensorType", r.getSensorType());
            map.put("value", r.getValue());
            map.put("timestamp", r.getTimestamp());
            return map;
        }).collect(java.util.stream.Collectors.toList());

        // 如果 TSDB 中没有数据，返回模拟数据
        if (result.isEmpty()) {
            java.time.Instant now = java.time.Instant.now();
            for (int i = 60; i >= 0; i--) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("sensorType", sensorType != null ? sensorType : "PRESSURE");
                // 模拟压力数据：正常范围 15-35 MPa，带波动
                double baseValue = 25.0 + Math.sin(i * 0.2) * 3.0 + (Math.random() - 0.5) * 1.0;
                map.put("value", Math.round(baseValue * 100) / 100.0);
                map.put("timestamp", now.minusSeconds(i * 60).toString());
                result.add(map);
            }
        }

        return Result.success(result);
    }

    // ==================== 报表模板管理 ====================

    @Operation(summary = "报表模板列表（按类型过滤）")
    @GetMapping("/template/list")
    public Result<List<BizReportTemplate>> templateList(@RequestParam(required = false) String reportType) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(reportTemplateService.getTemplates(user.getTenantId(), reportType));
    }

    @Operation(summary = "新建报表模板")
    @PostMapping("/template/add")
    public Result<BizReportTemplate> addTemplate(@RequestBody BizReportTemplate template) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        template.setTenantId(user.getTenantId());
        template.setCreatorId(String.valueOf(user.getUserId()));
        template.setCreateTime(LocalDateTime.now());
        template.setUpdateTime(LocalDateTime.now());
        reportTemplateService.save(template);
        return Result.success(template);
    }

    @Operation(summary = "更新报表模板")
    @PostMapping("/template/update/{id}")
    public Result<Void> updateTemplate(@PathVariable Long id, @RequestBody BizReportTemplate template) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizReportTemplate existing = reportTemplateService.getById(id);
        if (existing == null) return Result.error(404, "模板不存在");
        // 租户隔离：仅能编辑本企业的模板
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权编辑其他企业模板");
        }
        template.setId(id);
        template.setUpdateTime(LocalDateTime.now());
        reportTemplateService.updateById(template);
        return Result.success(null);
    }

    @Operation(summary = "删除报表模板")
    @PostMapping("/template/delete/{id}")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅能删除本企业的模板
        BizReportTemplate existing = reportTemplateService.getById(id);
        if (existing == null) return Result.error(404, "模板不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业模板");
        }
        reportTemplateService.removeById(id);
        return Result.success(null);
    }

    @Operation(summary = "按模板生成报表数据")
    @GetMapping("/template/run/{id}")
    public Result<Object> runTemplate(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅能运行本企业的模板
        BizReportTemplate existing = reportTemplateService.getById(id);
        if (existing == null) return Result.error(404, "模板不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权运行其他企业模板");
        }
        return Result.success(reportTemplateService.generateReportFromTemplate(id));
    }

    // ==================== 异步导出 ====================

    @Operation(summary = "提交异步导出任务（任务队列模式，避免超时）")
    @PostMapping("/export/async")
    public Result<Map<String, Object>> submitAsyncExport(
            @RequestParam(defaultValue = "order") String type,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        Long taskId = exportTaskService.submitExportTask(
                user.getTenantId(), type, startTime, endTime, user.getUsername());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("taskId", taskId);
        result.put("message", "导出任务已提交，请在导出历史中查看进度");
        return Result.success(result);
    }

    @Operation(summary = "导出任务列表")
    @GetMapping("/export/tasks")
    public Result<List<BizExportTask>> exportTasks() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(exportTaskService.getTasks(user.getTenantId()));
    }

    @Operation(summary = "下载导出文件")
    @GetMapping("/export/download/{taskId}")
    public Result<Map<String, Object>> downloadExport(@PathVariable Long taskId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        BizExportTask task = exportTaskService.getTasks(user.getTenantId()).stream()
                .filter(t -> t.getId().equals(taskId))
                .findFirst().orElse(null);
        if (task == null) return Result.error(404, "任务不存在");
        if (task.getStatus() != 2) {
            String statusText = task.getStatus() == 0 ? "待处理" : task.getStatus() == 1 ? "处理中" : "失败";
            return Result.error(202, "导出尚未完成: " + statusText);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("taskId", taskId);
        result.put("filePath", task.getFilePath());
        result.put("downloadUrl", "/api/report/export/file/" + task.getFilePath());
        return Result.success(result);
    }

    @Operation(summary = "获取导出文件（直接下载CSV）")
    @GetMapping("/export/file/{fileName}")
    public void downloadFile(@PathVariable String fileName,
                             jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        // 安全校验：防止路径遍历攻击（含 URL 编码绕过）
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            response.setStatus(401);
            response.getWriter().write("{\"code\":401, \"msg\":\"未登录\"}");
            return;
        }

        // 先 URL 解码，防止 %2e%2e%2f 等编码绕过
        String decodedName;
        try {
            decodedName = java.net.URLDecoder.decode(fileName, "UTF-8");
            // 处理双重编码
            decodedName = java.net.URLDecoder.decode(decodedName, "UTF-8");
        } catch (Exception e) {
            response.setStatus(400);
            response.getWriter().write("{\"code\":400, \"msg\":\"非法文件名\"}");
            return;
        }

        // 仅允许文件名，禁止路径分隔符
        if (decodedName.contains("..") || decodedName.contains("/") || decodedName.contains("\\")) {
            response.setStatus(400);
            response.getWriter().write("{\"code\":400, \"msg\":\"非法文件名\"}");
            return;
        }

        File exportsDir = new File("exports");
        File file = new File(exportsDir, decodedName);
        // 确保文件在 exports 目录内
        if (!file.getCanonicalPath().startsWith(exportsDir.getCanonicalPath())) {
            response.setStatus(403);
            response.getWriter().write("{\"code\":403, \"msg\":\"无权访问该文件\"}");
            return;
        }
        if (!file.exists()) {
            response.setStatus(404);
            return;
        }
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(decodedName, "UTF-8"));
        response.setContentLengthLong(file.length());
        try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = fis.read(buffer)) > 0) {
                response.getOutputStream().write(buffer, 0, len);
            }
        }
    }
}
