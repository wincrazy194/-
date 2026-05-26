package com.hydro.common.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.OperatingSystemMXBean;
import java.time.LocalDateTime;
import java.util.*;

@Tag(name = "系统健康检查 API")
@RestController
@RequestMapping("/api/system")
public class SystemHealthController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Operation(summary = "系统健康检查（CPU/内存/磁盘/DB/运行时长）")
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "UP");
        result.put("timestamp", LocalDateTime.now().toString());
        result.put("cpu", getCpuInfo());
        result.put("memory", getMemoryInfo());
        result.put("disk", getDiskInfo());
        result.put("database", getDatabaseInfo());
        result.put("uptime", getUptime());
        return Result.success(result);
    }

    private Map<String, Object> getCpuInfo() {
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("availableProcessors", osBean.getAvailableProcessors());
        // 负载可能不可用（Windows 上返回 -1.0）
        double load = osBean.getSystemLoadAverage();
        info.put("systemLoad", load > 0 ? Math.round(load * 100) / 100.0 : "N/A");
        return info;
    }

    private Map<String, Object> getMemoryInfo() {
        MemoryMXBean memBean = ManagementFactory.getMemoryMXBean();
        Map<String, Object> info = new LinkedHashMap<>();
        long used = memBean.getHeapMemoryUsage().getUsed();
        long max = memBean.getHeapMemoryUsage().getMax();
        long init = memBean.getHeapMemoryUsage().getInit();
        info.put("usedMB", used / 1024 / 1024);
        info.put("maxMB", max / 1024 / 1024);
        info.put("initMB", init / 1024 / 1024);
        info.put("usagePercent", max > 0 ? Math.round(used * 100.0 / max) + "%" : "N/A");
        return info;
    }

    private Map<String, Object> getDiskInfo() {
        File root = new File("/");
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("totalGB", root.getTotalSpace() / 1024 / 1024 / 1024);
        info.put("freeGB", root.getFreeSpace() / 1024 / 1024 / 1024);
        info.put("usableGB", root.getUsableSpace() / 1024 / 1024 / 1024);
        long total = root.getTotalSpace();
        if (total > 0) {
            info.put("usagePercent", Math.round((1 - (double) root.getFreeSpace() / total) * 100) + "%");
        }
        return info;
    }

    private Map<String, Object> getDatabaseInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        try {
            // 检查数据库连接
            Integer count = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (count != null && count == 1) {
                info.put("status", "UP");
                info.put("message", "数据库连接正常");
            }
        } catch (Exception e) {
            info.put("status", "DOWN");
            info.put("message", "数据库连接失败: " + e.getMessage());
        }
        // 查询活跃连接数
        try {
            Integer activeCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.processlist WHERE command != 'Sleep'", Integer.class);
            info.put("activeConnections", activeCount);
        } catch (Exception ignored) {
            // 非 root 用户可能无法查询
        }
        return info;
    }

    private String getUptime() {
        long startTime = ManagementFactory.getRuntimeMXBean().getStartTime();
        long uptimeMs = System.currentTimeMillis() - startTime;
        long days = uptimeMs / (24 * 3600 * 1000);
        long hours = (uptimeMs % (24 * 3600 * 1000)) / (3600 * 1000);
        long minutes = (uptimeMs % (3600 * 1000)) / (60 * 1000);
        return String.format("%d天%d小时%d分钟", days, hours, minutes);
    }
}
