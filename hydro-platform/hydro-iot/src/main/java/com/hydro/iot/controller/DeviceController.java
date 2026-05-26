package com.hydro.iot.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.iot.entity.IotDeviceCommand;
import com.hydro.iot.entity.IotDeviceSession;
import com.hydro.iot.service.BizAlarmService;
import com.hydro.iot.service.IotDeviceCommandService;
import com.hydro.iot.service.IotDeviceSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "设备管理 API")
@RestController
@RequestMapping("/api/iot/device")
public class DeviceController {

    @Autowired
    private IotDeviceSessionService sessionService;

    @Autowired
    private IotDeviceCommandService commandService;
    @Autowired
    private com.hydro.iot.service.BizAlarmService alarmService;

    @Operation(summary = "设备在线状态列表")
    @GetMapping("/online")
    public Result<List<IotDeviceSession>> deviceOnline(@RequestParam(required = false) Integer onlineStatus) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        List<IotDeviceSession> sessions = sessionService.getDeviceOnlineStatus(user.getTenantId(), onlineStatus);
        return Result.success(sessions);
    }

    @Operation(summary = "设备详情（含在线状态）")
    @GetMapping("/{deviceId}")
    public Result<Map<String, Object>> deviceDetail(@PathVariable String deviceId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        IotDeviceSession session = sessionService.lambdaQuery()
                .eq(IotDeviceSession::getDeviceId, deviceId)
                .eq(IotDeviceSession::getTenantId, user.getTenantId())
                .one();
        if (session == null) {
            return Result.error(404, "设备不存在");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("device", session);

        // 查询该设备的指令历史（最近10条）
        List<IotDeviceCommand> commands = commandService.lambdaQuery()
                .eq(IotDeviceCommand::getDeviceId, deviceId)
                .eq(IotDeviceCommand::getTenantId, user.getTenantId())
                .orderByDesc(IotDeviceCommand::getCreateTime)
                .last("LIMIT 10")
                .list();
        result.put("recentCommands", commands);
        return Result.success(result);
    }

    @Operation(summary = "下发远程指令到设备")
    @PostMapping("/{deviceId}/command")
    public Result<IotDeviceCommand> sendCommand(@PathVariable String deviceId,
                                                 @RequestParam String commandType,
                                                 @RequestParam(required = false) String commandContent) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        IotDeviceCommand command = commandService.sendCommand(
                deviceId, user.getTenantId(), commandType, commandContent, user.getUserId());
        return Result.success(command);
    }

    @Operation(summary = "设备指令历史")
    @GetMapping("/{deviceId}/commands")
    public Result<List<IotDeviceCommand>> commandHistory(@PathVariable String deviceId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        List<IotDeviceCommand> commands = commandService.getCommandHistory(deviceId, user.getTenantId());
        return Result.success(commands);
    }

    @Operation(summary = "设备概览统计（设备总数/在线率/类型分布/告警分布）")
    @GetMapping("/overview")
    public Result<Map<String, Object>> deviceOverview() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        Long tenantId = user.getTenantId();

        // 查询租户下所有设备
        List<IotDeviceSession> allDevices = sessionService.getDeviceOnlineStatus(tenantId, null);
        long totalDevices = allDevices.size();
        long onlineCount = allDevices.stream().filter(d -> Integer.valueOf(1).equals(d.getOnlineStatus())).count();
        long offlineCount = allDevices.stream().filter(d -> Integer.valueOf(0).equals(d.getOnlineStatus())).count();
        long faultCount = allDevices.stream().filter(d -> Integer.valueOf(2).equals(d.getOnlineStatus())).count();

        // 设备类型分布
        Map<String, Long> byType = allDevices.stream()
                .collect(Collectors.groupingBy(d -> d.getDeviceType() != null ? d.getDeviceType() : "UNKNOWN",
                        Collectors.counting()));

        // 各类型在线数量
        Map<String, Long> onlineByType = allDevices.stream()
                .filter(d -> Integer.valueOf(1).equals(d.getOnlineStatus()))
                .collect(Collectors.groupingBy(d -> d.getDeviceType() != null ? d.getDeviceType() : "UNKNOWN",
                        Collectors.counting()));

        // 设备告警统计（按设备类型分组）
        long totalAlarms = alarmService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hydro.iot.entity.BizAlarm>()
                        .eq(com.hydro.iot.entity.BizAlarm::getTenantId, tenantId));
        long unhandledAlarms = alarmService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hydro.iot.entity.BizAlarm>()
                        .eq(com.hydro.iot.entity.BizAlarm::getTenantId, tenantId)
                        .eq(com.hydro.iot.entity.BizAlarm::getStatus, 0));

        // 在线率
        double onlineRate = totalDevices > 0 ? Math.round((double) onlineCount / totalDevices * 10000) / 100.0 : 0;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalDevices", totalDevices);
        result.put("onlineCount", onlineCount);
        result.put("offlineCount", offlineCount);
        result.put("faultCount", faultCount);
        result.put("onlineRate", onlineRate + "%");
        result.put("byType", byType);
        result.put("onlineByType", onlineByType);
        result.put("totalAlarms", totalAlarms);
        result.put("unhandledAlarms", unhandledAlarms);
        return Result.success(result);
    }
}
