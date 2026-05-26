package com.hydro.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 高德地图配置
 */
@Component
public class AmapConfig {

    @Value("${hydro.amap.js-api-key:}")
    private String jsApiKey;

    @Value("${hydro.amap.rest-api-key:}")
    private String restApiKey;

    public String getJsApiKey() {
        return jsApiKey;
    }

    public String getRestApiKey() {
        return restApiKey;
    }
}
