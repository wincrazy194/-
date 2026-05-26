package com.hydro.iot.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.iot.entity.BizAlarmRule;
import com.hydro.iot.service.BizAlarmRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@Tag(name = "告警规则管理 API")
@RestController
@RequestMapping("/api/alarm/rule")
public class BizAlarmRuleController {

    @Autowired
    private BizAlarmRuleService alarmRuleService;

    @Operation(summary = "告警规则列表（按租户过滤）")
    @GetMapping("/list")
    public Result<List<BizAlarmRule>> list(@RequestParam(required = false) String alarmType,
                                            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizAlarmRule> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(BizAlarmRule::getTenantId, user.getTenantId())
               .eq(alarmType != null, BizAlarmRule::getAlarmType, alarmType)
               .eq(status != null, BizAlarmRule::getStatus, status)
               .orderByDesc(BizAlarmRule::getCreateTime);
        return Result.success(alarmRuleService.list(wrapper));
    }

    @Operation(summary = "新增告警规则")
    @PostMapping("/add")
    public Result<BizAlarmRule> add(@RequestBody BizAlarmRule rule) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        rule.setTenantId(user.getTenantId());
        rule.setCreateTime(java.time.LocalDateTime.now());
        rule.setUpdateTime(java.time.LocalDateTime.now());
        alarmRuleService.save(rule);
        return Result.success(rule);
    }

    @Operation(summary = "更新告警规则")
    @PostMapping("/update/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody BizAlarmRule rule) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizAlarmRule existing = alarmRuleService.getById(id);
        if (existing == null) return Result.error(404, "告警规则不存在");
        // 租户隔离：仅能更新本企业规则
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权修改其他企业规则");
        }
        rule.setId(id);
        rule.setTenantId(user.getTenantId());
        rule.setUpdateTime(java.time.LocalDateTime.now());
        alarmRuleService.updateById(rule);
        return Result.success(null);
    }

    @Operation(summary = "启用/禁用告警规则")
    @PostMapping("/toggle/{id}")
    public Result<Void> toggle(@PathVariable Long id, @RequestParam Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizAlarmRule rule = alarmRuleService.getById(id);
        if (rule == null) return Result.error(404, "告警规则不存在");
        // 租户隔离：仅能操作本企业规则
        if (!Objects.equals(rule.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业规则");
        }
        rule.setStatus(status);
        rule.setUpdateTime(java.time.LocalDateTime.now());
        alarmRuleService.updateById(rule);
        return Result.success(null);
    }

    @Operation(summary = "删除告警规则")
    @PostMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizAlarmRule rule = alarmRuleService.getById(id);
        if (rule == null) return Result.error(404, "告警规则不存在");
        // 租户隔离：仅能删除本企业规则
        if (!Objects.equals(rule.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业规则");
        }
        alarmRuleService.removeById(id);
        return Result.success(null);
    }

    @Operation(summary = "测试规则触发（校验当前值是否触发规则告警）")
    @GetMapping("/test")
    public Result<Boolean> testRule(@RequestParam Long ruleId, @RequestParam double currentValue) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizAlarmRule rule = alarmRuleService.getById(ruleId);
        if (rule == null) return Result.error(404, "告警规则不存在");
        // 租户隔离：仅能测试本企业规则
        if (!Objects.equals(rule.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权测试其他企业规则");
        }
        boolean triggered = alarmRuleService.evaluateRule(rule, currentValue);
        return Result.success(triggered);
    }
}
