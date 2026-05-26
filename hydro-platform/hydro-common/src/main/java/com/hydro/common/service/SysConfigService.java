package com.hydro.common.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.entity.SysConfig;
import com.hydro.common.entity.SysConfigLog;

import java.util.List;
import java.util.Map;

public interface SysConfigService {

    /**
     * 按分组查询所有配置
     */
    Map<String, List<SysConfig>> listGrouped();

    /**
     * 根据分组和键获取配置值
     */
    String getValue(String group, String key);

    /**
     * 更新配置值 (同时记录审计日志)
     */
    boolean updateValue(String group, String key, String newValue, Long operatorId, String operatorName, String remark);

    /**
     * 查询配置变更历史（分页）
     */
    Page<SysConfigLog> getConfigLogs(Long configId, int page, int size);

    /**
     * 初始化默认配置 (首次启动时调用)
     */
    void initDefaultConfigs();
}
