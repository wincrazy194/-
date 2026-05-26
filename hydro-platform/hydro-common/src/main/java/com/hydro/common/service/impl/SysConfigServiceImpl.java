package com.hydro.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.entity.SysConfig;
import com.hydro.common.entity.SysConfigLog;
import com.hydro.common.mapper.SysConfigLogMapper;
import com.hydro.common.mapper.SysConfigMapper;
import com.hydro.common.service.RedisService;
import com.hydro.common.service.SysConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class SysConfigServiceImpl implements SysConfigService {

    private static final Logger log = LoggerFactory.getLogger(SysConfigServiceImpl.class);

    private static final String CACHE_KEY_PREFIX = "config:";
    private static final String CACHE_ALL_KEY = "config:all";

    @Autowired
    private SysConfigMapper sysConfigMapper;

    @Autowired
    private SysConfigLogMapper sysConfigLogMapper;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired(required = false)
    private RedisService redisService;

    @Override
    public Map<String, List<SysConfig>> listGrouped() {
        if (redisService != null) {
            Object cached = redisService.get(CACHE_ALL_KEY);
            if (cached instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, List<SysConfig>> map = (Map<String, List<SysConfig>>) cached;
                return map;
            }
        }
        List<SysConfig> all = sysConfigMapper.selectList(null);
        Map<String, List<SysConfig>> result = all.stream().collect(Collectors.groupingBy(SysConfig::getConfigGroup));
        if (redisService != null) {
            redisService.set(CACHE_ALL_KEY, result, 30, TimeUnit.MINUTES);
        }
        return result;
    }

    @Override
    public String getValue(String group, String key) {
        String cacheKey = CACHE_KEY_PREFIX + group + ":" + key;
        if (redisService != null) {
            Object cached = redisService.get(cacheKey);
            if (cached != null) {
                return cached.toString();
            }
        }
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigGroup, group)
               .eq(SysConfig::getConfigKey, key);
        SysConfig config = sysConfigMapper.selectOne(wrapper);
        String value = config != null ? config.getConfigValue() : null;
        if (redisService != null && value != null) {
            redisService.set(cacheKey, value, 30, TimeUnit.MINUTES);
        }
        return value;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateValue(String group, String key, String newValue, Long operatorId, String operatorName, String remark) {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigGroup, group)
               .eq(SysConfig::getConfigKey, key);
        SysConfig existing = sysConfigMapper.selectOne(wrapper);

        if (existing == null) {
            throw new RuntimeException("配置不存在: " + group + "." + key);
        }

        String oldValue = existing.getConfigValue();
        existing.setConfigValue(newValue);
        existing.setVersion(existing.getVersion() + 1);
        existing.setUpdateTime(LocalDateTime.now());

        int updated = sysConfigMapper.updateById(existing);

        if (updated > 0) {
            // 清除缓存
            evictConfigCache(group, key);

            // 记录审计日志
            SysConfigLog configLog = new SysConfigLog();
            configLog.setConfigId(existing.getId());
            configLog.setConfigGroup(group);
            configLog.setConfigKey(key);
            configLog.setOldValue(oldValue);
            configLog.setNewValue(newValue);
            configLog.setOperatorId(operatorId);
            configLog.setOperatorName(operatorName);
            configLog.setRemark(remark);
            configLog.setCreateTime(LocalDateTime.now());
            sysConfigLogMapper.insert(configLog);

            // 发布配置变更事件，其他服务可监听
            eventPublisher.publishEvent(new ConfigChangeEvent(this, group, key, newValue));

            log.info("【配置中心】 配置变更: {}.{} = {} (操作人: {})", group, key, newValue, operatorName);
        }

        return updated > 0;
    }

    @Override
    public Page<SysConfigLog> getConfigLogs(Long configId, int page, int size) {
        LambdaQueryWrapper<SysConfigLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfigLog::getConfigId, configId)
               .orderByDesc(SysConfigLog::getCreateTime);
        return sysConfigLogMapper.selectPage(new Page<>(page, size), wrapper);
    }

    @Override
    public void initDefaultConfigs() {
        List<SysConfig> defaults = Arrays.asList(
                // 智能匹配权重
                makeConfig("MATCH_SCORE", "distance_weight", "0.4", "距离因子权重 (0-1)"),
                makeConfig("MATCH_SCORE", "load_weight", "0.3", "载量匹配因子权重 (0-1)"),
                makeConfig("MATCH_SCORE", "fleet_weight", "0.15", "车队规模因子权重 (0-1)"),
                makeConfig("MATCH_SCORE", "credit_weight", "0.15", "信用因子权重 (0-1)"),
                makeConfig("MATCH_SCORE", "max_distance_km", "500", "最大匹配距离 (km)"),
                makeConfig("MATCH_SCORE", "top_n", "10", "返回推荐承运方数量上限"),

                // 匹配等级阈值
                makeConfig("MATCH_LEVEL", "excellent_min", "85", "极佳等级最低分"),
                makeConfig("MATCH_LEVEL", "recommend_min", "70", "推荐等级最低分"),
                makeConfig("MATCH_LEVEL", "available_min", "50", "可用等级最低分"),

                // BOG风险阈值
                makeConfig("BOG_RISK", "pressure_weight", "0.6", "压力因子权重 (0-1)"),
                makeConfig("BOG_RISK", "temperature_weight", "0.4", "温度因子权重 (0-1)"),
                makeConfig("BOG_RISK", "high_threshold", "80", "高风险阈值 (>=此分为HIGH)"),
                makeConfig("BOG_RISK", "mid_threshold", "40", "中风险阈值 (>=此分为MID)"),
                makeConfig("BOG_RISK", "overpressure_mpa", "35.0", "超压告警阈值 (MPa)"),

                // 系统开关
                makeConfig("SYSTEM", "market_enabled", "true", "市场大厅是否开放"),
                makeConfig("SYSTEM", "bid_enabled", "true", "竞标功能是否开放")
        );

        for (SysConfig config : defaults) {
            LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysConfig::getConfigGroup, config.getConfigGroup())
                   .eq(SysConfig::getConfigKey, config.getConfigKey());
            if (sysConfigMapper.selectCount(wrapper) == 0) {
                sysConfigMapper.insert(config);
                log.info("【配置中心】 初始化默认配置: {}.{} = {}", config.getConfigGroup(), config.getConfigKey(), config.getConfigValue());
            }
        }
    }

    /**
     * 清除单个配置缓存
     */
    private void evictConfigCache(String group, String key) {
        if (redisService == null) return;
        redisService.delete(CACHE_KEY_PREFIX + group + ":" + key);
        redisService.delete(CACHE_ALL_KEY);
    }

    /**
     * 监听配置变更事件，自动清除缓存（支持跨模块热更新）
     */
    @EventListener
    public void onConfigChange(ConfigChangeEvent event) {
        evictConfigCache(event.getGroup(), event.getKey());
        log.debug("【配置缓存】 已清除缓存: {}.{} = {}", event.getGroup(), event.getKey(), event.getNewValue());
    }

    private SysConfig makeConfig(String group, String key, String value, String desc) {
        SysConfig c = new SysConfig();
        c.setConfigGroup(group);
        c.setConfigKey(key);
        c.setConfigValue(value);
        c.setConfigDesc(desc);
        c.setVersion(1);
        c.setCreateTime(LocalDateTime.now());
        c.setUpdateTime(LocalDateTime.now());
        return c;
    }

    /**
     * 配置变更事件，其他模块可监听实现热更新
     */
    public static class ConfigChangeEvent extends org.springframework.context.ApplicationEvent {
        private final String group;
        private final String key;
        private final String newValue;

        public ConfigChangeEvent(Object source, String group, String key, String newValue) {
            super(source);
            this.group = group;
            this.key = key;
            this.newValue = newValue;
        }

        public String getGroup() { return group; }
        public String getKey() { return key; }
        public String getNewValue() { return newValue; }
    }
}
