package com.hydro.app;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import redis.embedded.RedisServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * 内嵌 Redis 配置。
 *
 * 优先使用外部 Redis（已配置 spring.data.redis.host/port 时跳过启动）；
 * 其次尝试使用嵌入式 Redis 库；
 * 最后回退到直接启动本地 redis-server.exe 进程。
 */
@Configuration
@ConditionalOnProperty(name = "hydro.redis.embedded", havingValue = "true", matchIfMissing = true)
public class EmbeddedRedisConfig {

    private static final Logger log = LoggerFactory.getLogger(EmbeddedRedisConfig.class);

    @Value("${hydro.redis.embedded.port:16379}")
    private int redisPort;

    @Value("${spring.data.redis.host:127.0.0.1}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int springRedisPort;

    private RedisServer redisServer;
    private Process redisProcess;

    @PostConstruct
    public void startRedis() {
        // 如果外部 Redis 已配置且端口与嵌入式不同，跳过
        if (!"127.0.0.1".equals(redisHost) || springRedisPort != redisPort) {
            log.info("检测到外部 Redis 配置 ({}:{})，跳过内嵌 Redis 启动", redisHost, springRedisPort);
            return;
        }

        // 先检查端口是否已有 Redis 在运行
        if (isPortInUse(redisPort)) {
            log.info("端口 {} 已有 Redis 运行，无需启动内嵌 Redis", redisPort);
            return;
        }

        // 方案1：嵌入式 Redis 库
        try {
            redisServer = new redis.embedded.RedisServer(redisPort);
            redisServer.start();
            log.info("内嵌 Redis 已启动 (embedded-redis 库, 端口 {})", redisPort);
            return;
        } catch (Throwable e) {
            log.warn("嵌入式 Redis 库启动失败 ({}), 尝试方案2: 本地 redis-server.exe", e.getMessage());
        }

        // 方案2：直接启动本地 redis-server.exe
        try {
            redisProcess = startRedisProcess(redisPort);
            if (redisProcess != null && redisProcess.isAlive()) {
                // 等待 Redis 就绪
                long start = System.currentTimeMillis();
                while (System.currentTimeMillis() - start < 10000) {
                    if (isPortInUse(redisPort)) {
                        log.info("内嵌 Redis 已启动 (本地进程, 端口 {})", redisPort);
                        return;
                    }
                    try { Thread.sleep(200); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
                }
            }
        } catch (Throwable e) {
            log.warn("本地 redis-server.exe 启动也失败: {}", e.getMessage());
        }

        if (redisServer == null && redisProcess == null) {
            log.warn("所有 Redis 启动方案均失败，系统将在无 Redis 模式下运行（分布式锁/缓存功能不可用）");
        }
    }

    @PreDestroy
    public void stopRedis() {
        if (redisServer != null && redisServer.isActive()) {
            try {
                redisServer.stop();
                log.info("内嵌 Redis (库) 已停止");
            } catch (IOException e) {
                log.error("停止嵌入式 Redis 失败: {}", e.getMessage());
            }
        }
        if (redisProcess != null && redisProcess.isAlive()) {
            redisProcess.destroy();
            try {
                redisProcess.waitFor(5, TimeUnit.SECONDS);
                redisProcess.destroyForcibly();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            log.info("内嵌 Redis (进程) 已停止");
        }
    }

    private boolean isPortInUse(int port) {
        try (java.net.Socket s = new java.net.Socket("127.0.0.1", port)) {
            s.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private Process startRedisProcess(int port) {
        String[] candidates = {
            "e:/redis/redis-server.exe",
            "C:/Program Files/Redis/redis-server.exe",
            "./redis/redis-server.exe"
        };
        for (String path : candidates) {
            try {
                ProcessBuilder pb = new ProcessBuilder(path, "--port", String.valueOf(port), "--save", "\"\"", "--appendonly", "no");
                pb.redirectErrorStream(true);
                Process p = pb.start();
                // 快速检查进程是否立即退出（启动失败）
                try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                if (p.isAlive()) {
                    log.debug("redis-server 进程已启动: {}", path);
                    // 后台线程读取输出，防止缓冲区满阻塞进程
                    Thread reader = new Thread(() -> {
                        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                            String line;
                            while ((line = r.readLine()) != null) log.trace("[redis] {}", line);
                        } catch (IOException ignored) {}
                    }, "redis-stdout-reader");
                    reader.setDaemon(true);
                    reader.start();
                    return p;
                }
            } catch (IOException ignored) {}
        }
        return null;
    }
}
