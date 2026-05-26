package com.hydro.common.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.entity.SysOperLog;
import com.hydro.common.service.SysOperLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Tag(name = "操作日志审计 API")
@RestController
@RequestMapping("/api/audit/log")
public class SysOperLogController {

    @Autowired
    private SysOperLogService operLogService;

    @Operation(summary = "操作日志列表（分页，按当前用户所属企业过滤）")
    @GetMapping("/list")
    public Result<Page<SysOperLog>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String operType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOperLog::getTenantId, user.getTenantId())
               .eq(module != null && !module.isEmpty(), SysOperLog::getModule, module)
               .eq(operType != null && !operType.isEmpty(), SysOperLog::getOperType, operType)
               .eq(status != null, SysOperLog::getStatus, status)
               .ge(startTime != null && !startTime.isEmpty(), SysOperLog::getCreateTime, startTime)
               .le(endTime != null && !endTime.isEmpty(), SysOperLog::getCreateTime, endTime)
               .orderByDesc(SysOperLog::getCreateTime);
        return Result.success(operLogService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "操作日志导出（CSV格式，按过滤条件）")
    @GetMapping("/export")
    public Result<List<Map<String, Object>>> export(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String operType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOperLog::getTenantId, user.getTenantId())
               .eq(module != null && !module.isEmpty(), SysOperLog::getModule, module)
               .eq(operType != null && !operType.isEmpty(), SysOperLog::getOperType, operType)
               .eq(status != null, SysOperLog::getStatus, status)
               .ge(startTime != null && !startTime.isEmpty(), SysOperLog::getCreateTime, startTime)
               .le(endTime != null && !endTime.isEmpty(), SysOperLog::getCreateTime, endTime)
               .orderByDesc(SysOperLog::getCreateTime)
               .last("LIMIT 10000");
        List<SysOperLog> logs = operLogService.list(wrapper);
        List<Map<String, Object>> rows = logs.stream().map(l -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("时间", l.getCreateTime());
            row.put("用户", l.getUsername());
            row.put("模块", l.getModule());
            row.put("操作类型", l.getOperType());
            row.put("描述", l.getOperDesc());
            row.put("请求URL", l.getRequestUrl());
            row.put("IP", l.getIpAddr());
            row.put("耗时(ms)", l.getCostMs());
            row.put("状态", l.getStatus() == 0 ? "成功" : "失败");
            row.put("错误信息", l.getErrorMsg());
            return row;
        }).collect(Collectors.toList());
        return Result.success(rows);
    }

    @Operation(summary = "集中日志查询（从日志文件读取最近条目，支持关键词搜索）")
    @GetMapping("/system")
    public Result<Map<String, Object>> systemLogs(
            @RequestParam(defaultValue = "100") Integer limit,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String level) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (!"ADMIN".equals(user.getRoleCode()) && !"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足，仅管理员或平台运营方可查看系统日志");
        }
        File logFile = new File("logs/hydro-platform.log");
        List<String> lines = new ArrayList<>();
        if (logFile.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(logFile))) {
                String line;
                List<String> allLines = new ArrayList<>();
                while ((line = reader.readLine()) != null) {
                    if (keyword != null && !line.toLowerCase().contains(keyword.toLowerCase())) {
                        continue;
                    }
                    if (level != null && !line.contains(level.toUpperCase())) {
                        continue;
                    }
                    allLines.add(line);
                }
                // 取最后 N 行
                int start = Math.max(0, allLines.size() - limit);
                lines = allLines.subList(start, allLines.size());
            } catch (IOException e) {
                lines.add("日志文件读取失败: " + e.getMessage());
            }
        } else {
            lines.add("日志文件不存在，请检查 logs/hydro-platform.log 路径");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalLines", lines.size());
        result.put("logPath", logFile.getAbsolutePath());
        result.put("lines", lines);
        return Result.success(result);
    }
}
