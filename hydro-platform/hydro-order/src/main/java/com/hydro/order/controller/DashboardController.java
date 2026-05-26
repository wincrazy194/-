package com.hydro.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.service.RedisService;
import com.hydro.iot.entity.BizAlarm;
import com.hydro.iot.entity.IotDeviceSession;
import com.hydro.iot.service.BizAlarmService;
import com.hydro.iot.service.IotDeviceSessionService;
import com.hydro.order.core.OrderStateMachine;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.service.BizExceptionReportService;
import com.hydro.order.service.BizTransportOrderService;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.entity.BizVehicle;
import com.hydro.resource.service.BizTankService;
import com.hydro.resource.service.BizVehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Tag(name = "数据驾驶舱 API", description = "企业/平台/监管方多维数据看板")
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private BizTransportOrderService orderService;
    @Autowired
    private BizExceptionReportService exceptionReportService;
    @Autowired
    private BizAlarmService alarmService;
    @Autowired
    private IotDeviceSessionService deviceSessionService;
    @Autowired
    private BizVehicleService vehicleService;
    @Autowired
    private BizTankService tankService;
    @Autowired(required = false)
    private RedisService redisService;

    private static final String DASH_PREFIX = "dash:";
    private static final long DASH_TTL_SECONDS = 60;

    @Operation(summary = "企业驾驶舱：今日运量/车辆在线率/订单准时率/预警数/7日趋势/实时数据")
    @GetMapping("/enterprise")
    public Result<Map<String, Object>> enterpriseDashboard(
            @RequestParam(required = false, defaultValue = "day") String period) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 平台管理员查看所有租户数据
        Long tenantId = "PLATFORM".equals(user.getEnterpriseType()) ? null : user.getTenantId();
        String cacheKey = DASH_PREFIX + "enterprise:" + (tenantId == null ? "all" : tenantId) + ":" + period;
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) cached;
                return Result.success(map);
            }
        }

        LocalDateTime start = calcPeriodStart(period);

        Map<String, Object> result = new LinkedHashMap<>();

        // === 基础统计 ===
        long finished = countByStatus(tenantId, OrderStateMachine.FINISHED);
        long onway = countByStatus(tenantId, OrderStateMachine.ON_WAY);
        long loading = countByStatus(tenantId, OrderStateMachine.LOADING);
        long unloading = countByStatus(tenantId, OrderStateMachine.UNLOADING);
        long dispatched = countByStatus(tenantId, OrderStateMachine.DISPATCHED);
        long created = countByStatus(tenantId, OrderStateMachine.CREATED);
        long totalActive = finished + onway + loading + unloading + dispatched + created;

        result.put("totalOrders", totalActive);
        result.put("finishedOrders", finished);
        result.put("onwayOrders", onway);
        result.put("todayTrips", countTodayOrders(tenantId));

        LambdaQueryWrapper<BizTransportOrder> feeWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) feeWrapper.eq(BizTransportOrder::getTenantId, tenantId);
        feeWrapper.ge(BizTransportOrder::getCreateTime, start);
        BigDecimal totalFee = orderService.list(feeWrapper).stream()
                .map(BizTransportOrder::getTotalFee)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        result.put("totalFee", totalFee);

        // === 车辆在线率 ===
        LambdaQueryWrapper<BizVehicle> vehicleWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) vehicleWrapper.eq(BizVehicle::getTenantId, tenantId);
        List<BizVehicle> vehicles = vehicleService.list(vehicleWrapper);
        long totalVehicleCount = vehicles.size();
        long onlineCount = 0;
        if (!vehicles.isEmpty()) {
            LambdaQueryWrapper<IotDeviceSession> sessionWrapper = new LambdaQueryWrapper<>();
            if (tenantId != null) sessionWrapper.eq(IotDeviceSession::getTenantId, tenantId);
            sessionWrapper.eq(IotDeviceSession::getOnlineStatus, 1);
            List<IotDeviceSession> sessions = deviceSessionService.list(sessionWrapper);
            onlineCount = sessions.size();
        }
        result.put("onlineVehicles", onlineCount);
        result.put("totalVehicles", totalVehicleCount);
        result.put("vehicleOnlineRate", totalVehicleCount > 0
                ? Math.round(onlineCount * 10000.0 / totalVehicleCount) / 100.0 : 0);

        // === 订单准时率 ===
        result.put("onTimeRate", calcOnTimeRate(tenantId));
        result.put("runningOrders", loading + onway + unloading);

        // === 预警数（待处理告警） ===
        LambdaQueryWrapper<BizAlarm> alarmWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) alarmWrapper.eq(BizAlarm::getTenantId, tenantId);
        alarmWrapper.eq(BizAlarm::getStatus, 0);
        long pendingAlarms = alarmService.count(alarmWrapper);
        result.put("pendingAlarms", pendingAlarms);

        // === 7日趋势数据 ===
        result.put("trendData", calc7DayTrend(tenantId));

        // === 告警级别统计 ===
        Map<String, Long> alarmLevelStats = calcAlarmLevelStats(tenantId);
        result.put("alarmLevelStats", alarmLevelStats);

        // === 订单类型统计 ===
        Map<String, Long> orderTypeStats = calcOrderTypeStats(tenantId);
        result.put("orderTypeStats", orderTypeStats);

        // === 最近5条订单 ===
        LambdaQueryWrapper<BizTransportOrder> recentOrderWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) recentOrderWrapper.eq(BizTransportOrder::getTenantId, tenantId);
        recentOrderWrapper.orderByDesc(BizTransportOrder::getCreateTime).last("LIMIT 5");
        List<BizTransportOrder> recentOrders = orderService.list(recentOrderWrapper);
        result.put("recentOrders", recentOrders);

        // === 最近5条未处理告警 ===
        LambdaQueryWrapper<BizAlarm> recentAlarmWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) recentAlarmWrapper.eq(BizAlarm::getTenantId, tenantId);
        recentAlarmWrapper.eq(BizAlarm::getStatus, 0)
                .orderByDesc(BizAlarm::getCreateTime).last("LIMIT 5");
        List<BizAlarm> recentAlarms = alarmService.list(recentAlarmWrapper);
        result.put("recentAlarms", recentAlarms);

        // === 储罐监控数据 ===
        LambdaQueryWrapper<BizTank> tankWrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) tankWrapper.eq(BizTank::getTenantId, tenantId);
        tankWrapper.eq(BizTank::getStatus, 1);
        List<BizTank> tanks = tankService.list(tankWrapper);
        result.put("tanks", tanks);

        // === 环比趋势数据 ===
        long yesterdayTrips = countTodayOrders(tenantId, LocalDate.now().minusDays(1));
        result.put("todayTripsPrev", yesterdayTrips);
        result.put("todayTripsTrend", calcTrendPct(countTodayOrders(tenantId), yesterdayTrips));
        result.put("activeOrdersTrend", calcTrendPct(totalActive, countPrevPeriodActive(tenantId)));

        if (redisService != null) {
            redisService.set(cacheKey, result, DASH_TTL_SECONDS, TimeUnit.SECONDS);
        }
        return Result.success(result);
    }

    /**
     * 计算今日订单数量
     */
    private long countTodayOrders(Long tenantId) {
        return countTodayOrders(tenantId, LocalDate.now());
    }

    private long countTodayOrders(Long tenantId, LocalDate date) {
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) wrapper.eq(BizTransportOrder::getTenantId, tenantId);
        wrapper.ge(BizTransportOrder::getCreateTime, date.atStartOfDay());
        wrapper.lt(BizTransportOrder::getCreateTime, date.plusDays(1).atStartOfDay());
        return orderService.count(wrapper);
    }

    private long countPrevPeriodActive(Long tenantId) {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) wrapper.eq(BizTransportOrder::getTenantId, tenantId);
        wrapper.ge(BizTransportOrder::getCreateTime, yesterday.atStartOfDay());
        wrapper.lt(BizTransportOrder::getCreateTime, LocalDate.now().atStartOfDay());
        return orderService.count(wrapper);
    }

    private double calcTrendPct(long current, long prev) {
        if (prev == 0) return current > 0 ? 100.0 : 0;
        return Math.round((current - prev) * 10000.0 / prev) / 100.0;
    }

    /**
     * 计算订单准时率（近7日 FINISHED 订单中 24h 内完成的占比）
     * 由于订单表无 expectDeliveryTime 字段，用 createTime + 24h 作为 SLA 基准
     */
    private double calcOnTimeRate(Long tenantId) {
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) wrapper.eq(BizTransportOrder::getTenantId, tenantId);
        wrapper.eq(BizTransportOrder::getStateMachine, OrderStateMachine.FINISHED)
                .ge(BizTransportOrder::getCreateTime, weekAgo);
        List<BizTransportOrder> finishedOrders = orderService.list(wrapper);
        if (finishedOrders.isEmpty()) return 0;

        long onTimeCount = 0;
        for (BizTransportOrder order : finishedOrders) {
            if (order.getUpdateTime() != null && order.getCreateTime() != null) {
                long hours = java.time.Duration.between(order.getCreateTime(), order.getUpdateTime()).toHours();
                if (hours <= 24) {
                    onTimeCount++;
                }
            } else {
                onTimeCount++;
            }
        }
        return Math.round(onTimeCount * 10000.0 / finishedOrders.size()) / 100.0;
    }

    /**
     * 近7天每日运量/金额统计
     */
    private List<Map<String, Object>> calc7DayTrend(Long tenantId) {
        List<Map<String, Object>> trend = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("M/d");
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();

            LambdaQueryWrapper<BizTransportOrder> countWrapper = new LambdaQueryWrapper<>();
            if (tenantId != null) countWrapper.eq(BizTransportOrder::getTenantId, tenantId);
            countWrapper.ge(BizTransportOrder::getCreateTime, dayStart)
                    .lt(BizTransportOrder::getCreateTime, dayEnd);
            long dayCount = orderService.count(countWrapper);

            LambdaQueryWrapper<BizTransportOrder> feeWrapper = new LambdaQueryWrapper<>();
            if (tenantId != null) feeWrapper.eq(BizTransportOrder::getTenantId, tenantId);
            feeWrapper.ge(BizTransportOrder::getCreateTime, dayStart)
                    .lt(BizTransportOrder::getCreateTime, dayEnd);
            BigDecimal dayFee = orderService.list(feeWrapper).stream()
                    .map(BizTransportOrder::getTotalFee)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.format(fmt));
            item.put("count", dayCount);
            item.put("fee", dayFee);
            trend.add(item);
        }
        return trend;
    }

    /**
     * 告警级别统计（info=0 / warning=1 / critical=2）
     */
    private Map<String, Long> calcAlarmLevelStats(Long tenantId) {
        Map<String, Long> stats = new LinkedHashMap<>();
        LambdaQueryWrapper<BizAlarm> w0 = new LambdaQueryWrapper<>();
        if (tenantId != null) w0.eq(BizAlarm::getTenantId, tenantId);
        w0.eq(BizAlarm::getAlarmLevel, 0);
        stats.put("info", alarmService.count(w0));
        LambdaQueryWrapper<BizAlarm> w1 = new LambdaQueryWrapper<>();
        if (tenantId != null) w1.eq(BizAlarm::getTenantId, tenantId);
        w1.eq(BizAlarm::getAlarmLevel, 1);
        stats.put("warning", alarmService.count(w1));
        LambdaQueryWrapper<BizAlarm> w2 = new LambdaQueryWrapper<>();
        if (tenantId != null) w2.eq(BizAlarm::getTenantId, tenantId);
        w2.eq(BizAlarm::getAlarmLevel, 2);
        stats.put("critical", alarmService.count(w2));
        return stats;
    }

    /**
     * 订单类型统计（按货物类型分组）
     */
    private Map<String, Long> calcOrderTypeStats(Long tenantId) {
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) wrapper.eq(BizTransportOrder::getTenantId, tenantId);
        List<BizTransportOrder> orders = orderService.list(wrapper);
        return orders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getGoodsType() != null ? o.getGoodsType() : "其他",
                        Collectors.counting()));
    }

    @Operation(summary = "平台运营驾驶舱：GMV/活跃企业数/订单热力图")
    @GetMapping("/platform")
    public Result<Map<String, Object>> platformDashboard(
            @RequestParam(required = false, defaultValue = "day") String period) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "仅平台方可访问");
        }
        String cacheKey = DASH_PREFIX + "platform:" + period;
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) cached;
                return Result.success(map);
            }
        }

        LocalDateTime start = calcPeriodStart(period);
        Map<String, Object> result = new LinkedHashMap<>();
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(BizTransportOrder::getCreateTime, start);
        BigDecimal gmv = orderService.list(wrapper).stream()
                .map(BizTransportOrder::getTotalFee)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        result.put("gmv", gmv);
        result.put("totalOrders", orderService.count(wrapper));
        long activeTenants = orderService.list(wrapper).stream()
                .map(BizTransportOrder::getTenantId)
                .filter(Objects::nonNull)
                .distinct()
                .count();
        result.put("activeTenants", activeTenants);

        if (redisService != null) {
            redisService.set(cacheKey, result, 30, TimeUnit.SECONDS);
        }
        return Result.success(result);
    }

    @Operation(summary = "监管方只读视图：区域总量/安全事件统计")
    @GetMapping("/regulator")
    public Result<Map<String, Object>> regulatorDashboard(
            @RequestParam(required = false) String region,
            @RequestParam(required = false, defaultValue = "day") String period) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        boolean isPlatform = "PLATFORM".equals(user.getEnterpriseType());
        boolean isRegulator = "REGULATOR".equals(user.getRoleCode());
        if (!isPlatform && !isRegulator) {
            return Result.error(403, "仅平台方或监管方可访问");
        }
        String cacheKey = DASH_PREFIX + "regulator:" + region + ":" + period;
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) cached;
                return Result.success(map);
            }
        }

        LocalDateTime start = calcPeriodStart(period);
        Map<String, Object> result = new LinkedHashMap<>();
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(BizTransportOrder::getCreateTime, start);
        result.put("totalOrders", orderService.count(wrapper));
        result.put("onwayOrders", orderService.count(new LambdaQueryWrapper<BizTransportOrder>()
                .eq(BizTransportOrder::getStateMachine, OrderStateMachine.ON_WAY)));
        long exceptionCount = exceptionReportService.count(
                new LambdaQueryWrapper<com.hydro.order.entity.BizExceptionReport>()
                        .ge(com.hydro.order.entity.BizExceptionReport::getReportTime, start));
        result.put("exceptionReports", exceptionCount);

        if (redisService != null) {
            redisService.set(cacheKey, result, DASH_TTL_SECONDS, TimeUnit.SECONDS);
        }
        return Result.success(result);
    }

    private long countByStatus(Long tenantId, String state) {
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) wrapper.eq(BizTransportOrder::getTenantId, tenantId);
        wrapper.eq(BizTransportOrder::getStateMachine, state);
        return orderService.count(wrapper);
    }

    private LocalDateTime calcPeriodStart(String period) {
        LocalDateTime now = LocalDateTime.now();
        return switch (period) {
            case "week" -> now.minusWeeks(1);
            case "month" -> now.minusMonths(1);
            default -> now.toLocalDate().atStartOfDay();
        };
    }
}
