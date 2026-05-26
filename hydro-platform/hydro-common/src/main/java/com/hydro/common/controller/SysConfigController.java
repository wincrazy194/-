package com.hydro.common.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.entity.SysConfig;
import com.hydro.common.entity.SysConfigLog;
import com.hydro.common.core.Result;
import com.hydro.common.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "配置中心-平台规则动态配置")
@RestController
@RequestMapping("/api/config")
public class SysConfigController {

    @Autowired
    private SysConfigService sysConfigService;

    @Operation(summary = "查询所有配置 (按分组，需登录)")
    @GetMapping("/list")
    public Result<Map<String, List<SysConfig>>> listGrouped() {
        if (UserContext.get() == null) return Result.error(401, "未登录");
        return Result.success(sysConfigService.listGrouped());
    }

    @Operation(summary = "获取单个配置值 (需登录)")
    @GetMapping("/value")
    public Result<String> getValue(@RequestParam String group, @RequestParam String key) {
        if (UserContext.get() == null) return Result.error(401, "未登录");
        return Result.success(sysConfigService.getValue(group, key));
    }

    @Operation(summary = "更新配置值 (需管理员权限)")
    @PostMapping("/update")
    public Result<Boolean> update(
            @RequestParam String group,
            @RequestParam String key,
            @RequestParam String newValue,
            @RequestParam(required = false) String remark) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (!"ADMIN".equals(user.getRoleCode()) && !"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足，仅管理员或平台运营方可修改系统配置");
        }
        boolean success = sysConfigService.updateValue(group, key, newValue, user.getUserId(), user.getUsername(), remark);
        return success ? Result.success(true) : Result.error(500, "配置更新失败");
    }

    @Operation(summary = "查询配置变更历史（分页，需登录）")
    @GetMapping("/logs")
    public Result<Page<SysConfigLog>> logs(
            @RequestParam Long configId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        if (UserContext.get() == null) return Result.error(401, "未登录");
        return Result.success(sysConfigService.getConfigLogs(configId, page, size));
    }

    @Operation(summary = "初始化默认配置")
    @PostMapping("/init")
    public Result<String> initDefaults() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 仅管理员可初始化配置
        if (!"ADMIN".equals(user.getRoleCode()) && !"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅管理员可初始化默认配置");
        }
        sysConfigService.initDefaultConfigs();
        return Result.success("默认配置初始化完成");
    }
}
