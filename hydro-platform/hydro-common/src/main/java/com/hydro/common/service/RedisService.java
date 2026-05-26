package com.hydro.common.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 常用操作封装
 */
@Component
public class RedisService {

    private static final Logger log = LoggerFactory.getLogger(RedisService.class);

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    public RedisService(RedisTemplate<String, Object> redisTemplate, StringRedisTemplate stringRedisTemplate) {
        this.redisTemplate = redisTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    // ========== String 操作 ==========

    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }

    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }

    public Long getExpire(String key) {
        return redisTemplate.getExpire(key);
    }

    /**
     * 自增（用于限流计数等场景）
     */
    public Long increment(String key) {
        return redisTemplate.opsForValue().increment(key);
    }

    public Long increment(String key, long delta) {
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 自增并设置过期时间（限流常用）
     */
    public Long incrementWithExpire(String key, long timeoutSeconds) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, timeoutSeconds, TimeUnit.SECONDS);
        }
        return count;
    }

    // ========== Hash 操作 ==========

    public void hashSet(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    public Object hashGet(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    public Map<Object, Object> hashGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    public void hashDelete(String key, Object... fields) {
        redisTemplate.opsForHash().delete(key, (Object[]) fields);
    }

    // ========== Set 操作 ==========

    public Long setAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(key, values);
    }

    public Boolean setIsMember(String key, Object value) {
        return redisTemplate.opsForSet().isMember(key, value);
    }

    // ========== ZSet 操作 ==========

    public Boolean zsetAdd(String key, Object value, double score) {
        return redisTemplate.opsForZSet().add(key, value, score);
    }

    public Collection<Object> zsetRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().range(key, start, end);
    }

    public Double zsetScore(String key, Object value) {
        return redisTemplate.opsForZSet().score(key, value);
    }

    /**
     * SETNX - 仅当 key 不存在时设置值（分布式锁基础操作）
     * @return true=获取锁成功，false=锁已被其他线程持有
     */
    public Boolean setIfAbsent(String key, Object value, long timeout, TimeUnit unit) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    /**
     * SETNX（使用 StringRedisTemplate + Lua 脚本，返回 "OK"/"nil" 避免 Lettuce IntegerOutput bug）
     */
    public Boolean setIfAbsentRaw(String key, String value, long timeout, TimeUnit unit) {
        DefaultRedisScript<String> script = new DefaultRedisScript<>(
                "return redis.call('SET', KEYS[1], ARGV[1], 'NX')",
                String.class);
        String result = stringRedisTemplate.execute(script, List.of(key), value);
        if ("OK".equals(result)) {
            stringRedisTemplate.expire(key, timeout, unit);
            return true;
        }
        return false;
    }

    /**
     * 执行 Lua 脚本（使用 StringRedisTemplate，Lua 返回字符串以避免 Lettuce IntegerOutput bug）
     */
    public String executeLua(String script, List<String> keys, List<String> args) {
        DefaultRedisScript<String> redisScript = new DefaultRedisScript<>(script, String.class);
        return stringRedisTemplate.execute(redisScript, keys, args.toArray(new String[0]));
    }

    /**
     * 根据模式删除 key（使用 SCAN 避免 KEYS 阻塞 Redis 主线程）
     * @param pattern 如 "dash:*" 或 "report:*"
     */
    public void deleteByPattern(String pattern) {
        // 使用 SCAN 游标迭代，每次最多扫描 100 个 key，避免全量扫描阻塞
        redisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Void>) connection -> {
            try (org.springframework.data.redis.core.Cursor<byte[]> cursor =
                    connection.scan(org.springframework.data.redis.core.ScanOptions.scanOptions()
                            .match(pattern)
                            .count(100)
                            .build())) {
                while (cursor.hasNext()) {
                    byte[] key = cursor.next();
                    connection.del(key);
                }
            } catch (Exception e) {
                log.warn("【Redis SCAN】清除 pattern={} 时发生异常: {}", pattern, e.getMessage());
            }
            return null;
        });
    }
}
