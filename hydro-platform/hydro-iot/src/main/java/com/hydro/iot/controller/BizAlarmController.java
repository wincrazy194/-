package com.hydro.iot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.iot.entity.BizAlarm;
import com.hydro.iot.service.BizAlarmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Objects;

@Tag(name = "告警管理 API")
@RestController
@RequestMapping("/api/alarm")
public class BizAlarmController {

    @Autowired
    private BizAlarmService alarmService;

    @Operation(summary = "告警列表（分页，按当前用户所属企业过滤）")
    @GetMapping("/list")
    public Result<Page<BizAlarm>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String alarmType,
            @RequestParam(required = false) Integer alarmLevel,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizAlarm> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizAlarm::getTenantId, user.getTenantId())
               .eq(alarmType != null && !alarmType.isEmpty(), BizAlarm::getAlarmType, alarmType)
               .eq(alarmLevel != null, BizAlarm::getAlarmLevel, alarmLevel)
               .eq(status != null, BizAlarm::getStatus, status)
               .orderByDesc(BizAlarm::getCreateTime);
        return Result.success(alarmService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "处理告警")
    @PostMapping("/handle/{alarmId}")
    public Result<Void> handle(@PathVariable Long alarmId,
                               @RequestParam String remark) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：验证告警属于当前租户
        BizAlarm alarm = alarmService.getById(alarmId);
        if (alarm == null) return Result.error(404, "告警不存在");
        if (!Objects.equals(alarm.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权处理其他企业告警");
        }
        alarmService.handleAlarm(alarmId, remark, user.getUserId());
        return Result.success(null);
    }

    @Operation(summary = "忽略告警")
    @PostMapping("/ignore/{alarmId}")
    public Result<Void> ignore(@PathVariable Long alarmId,
                               @RequestParam String remark) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：验证告警属于当前租户
        BizAlarm alarm = alarmService.getById(alarmId);
        if (alarm == null) return Result.error(404, "告警不存在");
        if (!Objects.equals(alarm.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权忽略其他企业告警");
        }
        alarmService.ignoreAlarm(alarmId, remark, user.getUserId());
        return Result.success(null);
    }
}
