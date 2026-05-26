package com.hydro.resource.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydro.common.config.AmapConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 天气服务 — 对接高德地图天气 API
 *
 * 根据经纬度获取实时环境温度，供 BOG 风险评估使用。
 * 调用链路: 坐标 → 逆地理编码获取 adcode → 天气 API 获取温度
 * 结果带缓存，避免频繁调用外部 API。
 */
@Service
public class WeatherService {
    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String AMAP_REGEO_URL = "https://restapi.amap.com/v3/geocode/regeo";
    private static final String AMAP_WEATHER_URL = "https://restapi.amap.com/v3/weather/weatherInfo";

    /** 缓存 2 小时（天气不会分钟级变化） */
    private static final long CACHE_TTL_MINUTES = 120;

    /** 内存缓存 fallback: "lng,lat" -> TemperatureInfo */
    private final ConcurrentHashMap<String, TemperatureInfo> memCache = new ConcurrentHashMap<>();

    @Autowired(required = false)
    private AmapConfig amapConfig;

    @Autowired(required = false)
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 获取指定位置的实时环境温度
     *
     * @param longitude 经度
     * @param latitude  纬度
     * @return 温度（摄氏度），失败时返回 null
     */
    public Double getTemperature(double longitude, double latitude) {
        String cacheKey = String.format("%.3f,%.3f", longitude, latitude);

        // 1. 尝试 Redis 缓存
        if (stringRedisTemplate != null) {
            try {
                String cached = stringRedisTemplate.opsForValue().get("weather:" + cacheKey);
                if (cached != null) {
                    log.debug("【天气】 Redis 缓存命中: {} -> {}°C", cacheKey, cached);
                    return Double.parseDouble(cached);
                }
            } catch (Exception e) {
                log.warn("【天气】 Redis 缓存读取失败，降级到内存缓存");
            }
        }

        // 2. 尝试内存缓存
        TemperatureInfo cached = memCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            log.debug("【天气】 内存缓存命中: {} -> {}°C", cacheKey, cached.temperature);
            return cached.temperature;
        }

        // 3. 调用高德 API
        Double temp = fetchTemperature(longitude, latitude);
        if (temp != null) {
            // 写入缓存
            memCache.put(cacheKey, new TemperatureInfo(temp, CACHE_TTL_MINUTES));
            if (stringRedisTemplate != null) {
                try {
                    stringRedisTemplate.opsForValue().set(
                            "weather:" + cacheKey, String.valueOf(temp),
                            CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                } catch (Exception ignored) {}
            }
        }
        return temp;
    }

    /**
     * 高德两步调用: 逆地理编码 → 天气查询
     */
    private Double fetchTemperature(double longitude, double latitude) {
        String apiKey = amapConfig != null ? amapConfig.getRestApiKey() : null;
        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("【天气】 高德 REST API Key 未配置，跳过天气查询");
            return null;
        }

        try {
            // Step 1: 逆地理编码获取 adcode
            String adcode = getAdcode(apiKey, longitude, latitude);
            if (adcode == null) {
                log.warn("【天气】 无法获取 adcode (lng={}, lat={})", longitude, latitude);
                return null;
            }

            // Step 2: 查询天气
            return getWeatherTemp(apiKey, adcode);

        } catch (Exception e) {
            log.error("【天气】 获取温度失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 逆地理编码: 坐标 → adcode
     */
    private String getAdcode(String apiKey, double lng, double lat) throws Exception {
        String url = String.format("%s?location=%s,%s&key=%s",
                AMAP_REGEO_URL, lng, lat, apiKey);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = MAPPER.readTree(response.body());

        if (!"1".equals(json.path("status").asText())) {
            log.warn("【天气】 逆地理编码失败: {}", json.path("info").asText());
            return null;
        }

        JsonNode addressComponent = json.path("regeocode").path("addressComponent");
        String adcode = addressComponent.path("adcode").asText(null);
        if (adcode != null && !adcode.isEmpty()) {
            String city = addressComponent.path("city").asText("");
            log.info("【天气】 逆地理编码: ({}, {}) -> adcode={}, city={}", lng, lat, adcode, city);
        }
        return adcode;
    }

    /**
     * 查询天气温度
     */
    private Double getWeatherTemp(String apiKey, String adcode) throws Exception {
        String url = String.format("%s?city=%s&key=%s&extensions=base",
                AMAP_WEATHER_URL, adcode, apiKey);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = MAPPER.readTree(response.body());

        if (!"1".equals(json.path("status").asText())) {
            log.warn("【天气】 天气 API 调用失败: {}", json.path("info").asText());
            return null;
        }

        JsonNode lives = json.path("lives");
        if (lives.isArray() && lives.size() > 0) {
            String temperature = lives.get(0).path("temperature").asText(null);
            String city = lives.get(0).path("city").asText("");
            if (temperature != null && !temperature.isEmpty()) {
                double temp = Double.parseDouble(temperature);
                log.info("【天气】 {}: {}°C", city, temp);
                return temp;
            }
        }

        log.warn("【天气】 未获取到温度数据");
        return null;
    }

    /** 简单内存缓存条目 */
    private static class TemperatureInfo {
        final double temperature;
        final long expireAt;

        TemperatureInfo(double temperature, long ttlMinutes) {
            this.temperature = temperature;
            this.expireAt = System.currentTimeMillis() + ttlMinutes * 60 * 1000;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expireAt;
        }
    }
}
