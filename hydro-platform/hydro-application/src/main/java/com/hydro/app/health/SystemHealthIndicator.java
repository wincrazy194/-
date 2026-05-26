package com.hydro.app.health;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统健康检查
 * 包含：应用状态、数据库连接、JVM内存、磁盘空间
 */
@Component
public class SystemHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(SystemHealthIndicator.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired(required = false)
    private RedisConnectionFactory redisConnectionFactory;

    @Override
    public Health health() {
        Map<String, Object> details = new LinkedHashMap<>();

        // 1. 数据库连通性检查
        details.put("database", checkDatabase());

        // 2. Redis 连通性检查
        details.put("redis", checkRedis());

        // 3. JVM 内存
        details.put("jvm", checkJvmMemory());

        // 4. 磁盘空间
        details.put("disk", checkDiskSpace());

        // 4. 应用运行时长
        details.put("uptime", getUptime());

        // 整体状态判断
        boolean dbOk = ((Map<?, ?>) details.get("database")).get("status").equals("UP");
        boolean redisOk = ((Map<?, ?>) details.get("redis")).get("status").equals("UP");
        boolean diskOk = ((Map<?, ?>) details.get("disk")).get("status").equals("UP");

        if (dbOk && redisOk && diskOk) {
            return Health.up().withDetails(details).build();
        }
        return Health.down().withDetails(details).build();
    }

    private Map<String, Object> checkDatabase() {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Integer count = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            result.put("status", count != null ? "UP" : "DOWN");
            result.put("pool", dataSource.getClass().getSimpleName());
            // 连接池活跃连接数（HikariCP）
            try {
                var hikari = dataSource.unwrap(com.zaxxer.hikari.HikariDataSource.class);
                result.put("activeConnections", hikari.getHikariPoolMXBean().getActiveConnections());
                result.put("idleConnections", hikari.getHikariPoolMXBean().getIdleConnections());
                result.put("totalConnections", hikari.getHikariPoolMXBean().getTotalConnections());
            } catch (Exception e) {
                result.put("poolInfo", "unavailable");
            }
        } catch (Exception e) {
            result.put("status", "DOWN");
            result.put("error", e.getMessage());
        }
        return result;
    }

    private Map<String, Object> checkRedis() {
        Map<String, Object> result = new LinkedHashMap<>();
        if (redisConnectionFactory == null) {
            result.put("status", "UNKNOWN");
            result.put("message", "Redis not configured");
            return result;
        }
        try {
            var connection = redisConnectionFactory.getConnection();
            String pong = connection.ping();
            connection.close();
            result.put("status", "PONG".equals(pong) ? "UP" : "DOWN");
            result.put("client", redisConnectionFactory.getClass().getSimpleName());
        } catch (Exception e) {
            result.put("status", "DOWN");
            result.put("error", e.getMessage());
        }
        return result;
    }

    private Map<String, Object> checkJvmMemory() {
        MemoryMXBean memBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heap = memBean.getHeapMemoryUsage();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("usedMb", heap.getUsed() / 1024 / 1024);
        result.put("maxMb", heap.getMax() / 1024 / 1024);
        result.put("usagePercent", Math.round(heap.getUsed() * 100.0 / heap.getMax()));
        return result;
    }

    private Map<String, Object> checkDiskSpace() {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            java.io.File root = new java.io.File("/");
            long totalGb = root.getTotalSpace() / 1024 / 1024 / 1024;
            long freeGb = root.getFreeSpace() / 1024 / 1024 / 1024;
            result.put("totalGb", totalGb);
            result.put("freeGb", freeGb);
            result.put("status", freeGb > 1 ? "UP" : "DOWN");
        } catch (Exception e) {
            result.put("status", "UNKNOWN");
            result.put("error", e.getMessage());
        }
        return result;
    }

    private String getUptime() {
        long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
        long days = uptimeMs / 86400000;
        long hours = (uptimeMs % 86400000) / 3600000;
        long minutes = (uptimeMs % 3600000) / 60000;
        return String.format("%d天%d小时%d分钟", days, hours, minutes);
    }
}
