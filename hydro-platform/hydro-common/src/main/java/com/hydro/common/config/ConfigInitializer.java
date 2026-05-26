package com.hydro.common.config;

import com.hydro.common.service.SysConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 应用启动时自动初始化默认配置
 */
@Component
public class ConfigInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ConfigInitializer.class);

    @Autowired
    private SysConfigService sysConfigService;

    @Override
    public void run(String... args) {
        sysConfigService.initDefaultConfigs();
        log.info("【配置中心】 启动初始化完成");
    }
}
