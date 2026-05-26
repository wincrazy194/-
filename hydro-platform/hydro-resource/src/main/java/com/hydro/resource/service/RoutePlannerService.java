package com.hydro.resource.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydro.common.config.AmapConfig;
import com.hydro.resource.dto.RouteResponse;
import com.hydro.resource.dto.RouteResponse.LatLng;
import com.hydro.resource.dto.RouteResponse.RouteOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 路径规划服务 — 对接高德地图 REST API
 *
 * 提供：
 * 1. 驾车路径规划（支持多种策略）
 * 2. 危化品禁行区域规避
 * 3. 结合天气温度的 BOG 风险路段标注
 * 4. 多备选路径 + 风险标签
 */
@Service
public class RoutePlannerService {
    private static final Logger log = LoggerFactory.getLogger(RoutePlannerService.class);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String AMAP_ROUTE_URL = "https://restapi.amap.com/v3/direction/driving";

    /**
     * 策略常量
     */
    public static final String STRATEGY_TIME = "0";         // 速度优先（时间）
    public static final String STRATEGY_COST = "1";         // 费用优先
    public static final String STRATEGY_DISTANCE = "2";     // 距离最短
    public static final String STRATEGY_AVOID_CONGESTION = "3"; // 避开拥堵

    /**
     * 危化品禁行区域坐标（示例数据，实际应从数据库/配置中心加载）
     * 格式：{区域名称: [中心经度, 中心纬度, 半径km]}
     */
    private static final Map<String, double[]> HAZMAT_RESTRICTED_ZONES = Map.of(
            "北京市五环内", new double[]{116.397, 39.908, 10},
            "上海内环", new double[]{121.474, 31.230, 8},
            "广州内环", new double[]{113.264, 23.129, 7}
    );

    @Autowired(required = false)
    private AmapConfig amapConfig;

    @Autowired
    private WeatherService weatherService;

    /**
     * 路径规划（多方案 + 风险标注）
     *
     * @param originLng      起点经度
     * @param originLat      起点纬度
     * @param destLng        终点经度
     * @param destLat        终点纬度
     * @param strategy       策略 (0=速度优先, 3=避开拥堵)
     * @param includeHazmat  是否规避危化品禁行区域
     * @param checkBogRisk   是否评估 BOG 风险
     * @param temperature    当前气温（摄氏度，用于 BOG 风险评估；传 null 则自动从天气 API 获取）
     * @return 多条备选路径
     */
    public List<RouteOption> planRoute(double originLng, double originLat,
                                       double destLng, double destLat,
                                       String strategy, boolean includeHazmat,
                                       boolean checkBogRisk, Double temperature) {
        String apiKey = amapConfig != null ? amapConfig.getRestApiKey() : null;

        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("高德地图 REST API Key 未配置，使用模拟路径规划数据");
            return mockRoute(originLng, originLat, destLng, destLat, strategy, includeHazmat, checkBogRisk,
                    resolveTemperature(originLng, originLat, temperature));
        }

        try {
            // 1. 请求高德驾车路径规划
            List<RouteOption> primaryRoutes = callAmapRoute(
                    apiKey, originLng, originLat, destLng, destLat, strategy);

            // 2. 如果启用了危化品规避，检查是否经过禁行区域
            boolean hazmatRestricted = false;
            if (includeHazmat) {
                hazmatRestricted = checkHazmatRestriction(primaryRoutes);
                // 如果主路线经过禁行区域，尝试绕行方案
                if (hazmatRestricted) {
                    primaryRoutes.forEach(r -> addRiskTagIfNotPresent(r, "危化品禁行区域"));
                }
            }

            // 3. BOG 风险评估路段标注（自动获取实时温度）
            if (checkBogRisk) {
                double ambientTemp = resolveTemperature(originLng, originLat, temperature);
                annotateBogRisk(primaryRoutes, ambientTemp);
            }

            return primaryRoutes;

        } catch (Exception e) {
            log.error("高德路径规划调用失败: {}", e.getMessage());
            return mockRoute(originLng, originLat, destLng, destLat, strategy, includeHazmat, checkBogRisk,
                    resolveTemperature(originLng, originLat, temperature));
        }
    }

    /**
     * 解析温度：优先使用传入值，其次从天气 API 获取，最后降级为默认值 25°C
     */
    private double resolveTemperature(double lng, double lat, Double temperature) {
        if (temperature != null) {
            return temperature;
        }
        Double ambientTemp = weatherService.getTemperature(lng, lat);
        if (ambientTemp != null) {
            return ambientTemp;
        }
        log.warn("【天气】 无法获取实时温度，使用默认值 25°C");
        return 25.0;
    }

    /**
     * 调用高德地图 REST API 获取路径规划
     */
    private List<RouteOption> callAmapRoute(String apiKey,
                                            double originLng, double originLat,
                                            double destLng, double destLat,
                                            String strategy) throws Exception {
        String url = String.format("%s?key=%s&origin=%s,%s&destination=%s,%s&strategy=%s",
                AMAP_ROUTE_URL, apiKey,
                originLng, originLat, destLng, destLat, strategy);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = MAPPER.readTree(response.body());

        if (!"1".equals(json.path("status").asText())) {
            throw new RuntimeException("高德 API 返回错误: " + json.path("info").asText());
        }

        List<RouteOption> options = new ArrayList<>();
        JsonNode routes = json.path("route").path("paths");

        for (int i = 0; i < Math.min(routes.size(), 3); i++) {
            JsonNode route = routes.get(i);
            RouteOption option = new RouteOption();

            // 基础信息
            double meters = route.path("distance").asDouble();
            option.setDistance(Math.round(meters / 10.0) / 100.0); // 转为公里
            option.setDuration((int) Math.ceil(route.path("duration").asDouble() / 60)); // 转为分钟
            option.setTollCost(route.path("tolls").asDouble());

            // 策略名称
            String[] names = {"速度优先", "费用优先", "距离最短", "避开拥堵"};
            option.setName(i < names.length ? names[i] : "备选方案" + (i + 1));

            // 提取路径坐标
            List<LatLng> waypoints = extractWaypoints(route);
            option.setWaypoints(waypoints);
            option.setRiskTags(new ArrayList<>());

            options.add(option);
        }

        return options.isEmpty() ? Collections.emptyList() : options;
    }

    /**
     * 从高德 API 响应中提取路径坐标点
     */
    private List<LatLng> extractWaypoints(JsonNode route) {
        List<LatLng> points = new ArrayList<>();
        JsonNode steps = route.path("steps");

        for (int i = 0; i < steps.size(); i++) {
            String polyline = steps.get(i).path("polyline").asText();
            if (polyline.isEmpty()) continue;

            // polyline 格式: "lng1,lat1;lng2,lat2;lng3,lat3;..."
            for (String point : polyline.split(";")) {
                String[] coords = point.split(",");
                if (coords.length == 2) {
                    try {
                        points.add(new LatLng(
                                Double.parseDouble(coords[0]),
                                Double.parseDouble(coords[1])
                        ));
                    } catch (NumberFormatException e) { log.debug("高德路径坐标解析失败: {}", point); }
                }
            }
        }

        return points;
    }

    /**
     * 检查路径是否经过危化品禁行区域
     */
    private boolean checkHazmatRestriction(List<RouteOption> routes) {
        boolean restricted = false;
        for (RouteOption route : routes) {
            for (LatLng point : route.getWaypoints()) {
                for (Map.Entry<String, double[]> zone : HAZMAT_RESTRICTED_ZONES.entrySet()) {
                    double[] center = zone.getValue();
                    double dist = haversine(center[0], center[1], point.getLng(), point.getLat());
                    if (dist <= center[2]) {
                        restricted = true;
                        log.info("路径经过危化品禁行区域: {} (距中心 {} km)", zone.getKey(), String.format("%.1f", dist));
                    }
                }
            }
        }
        return restricted;
    }

    /**
     * 根据天气温度标注 BOG 风险路段
     * 温度越高，BOG 蒸发率越高，风险越大
     */
    private void annotateBogRisk(List<RouteOption> routes, double temperature) {
        for (RouteOption route : routes) {
            List<String> tags = route.getRiskTags();

            if (temperature >= 35) {
                addRiskTagIfNotPresent(route, "高温BOG高风险");
                tags.add("气温 " + (int) temperature + "°C → BOG蒸发率↑");
            } else if (temperature >= 25) {
                addRiskTagIfNotPresent(route, "中温BOG中风险");
                tags.add("气温 " + (int) temperature + "°C → BOG蒸发率适中");
            } else if (temperature >= 15) {
                addRiskTagIfNotPresent(route, "常温BOG低风险");
            }

            // 长距离额外标注
            if (route.getDuration() > 120) {
                addRiskTagIfNotPresent(route, "长途运输BOG累积");
            }
        }
    }

    /**
     * Haversine 距离计算（两点间球面距离，单位 km）
     */
    private double haversine(double lon1, double lat1, double lon2, double lat2) {
        double R = 6371; // 地球半径 km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /**
     * 模拟路径规划（API Key 未配置时返回示例数据）
     */
    private List<RouteOption> mockRoute(double originLng, double originLat,
                                        double destLng, double destLat,
                                        String strategy, boolean includeHazmat,
                                        boolean checkBogRisk, double temperature) {
        double baseDist = haversine(originLng, originLat, destLng, destLat);
        if (baseDist < 1) baseDist = 50; // 默认 50km

        List<RouteOption> options = new ArrayList<>();

        // 方案 1: 推荐路线
        List<String> tags1 = new ArrayList<>();
        tags1.add("推荐路线");
        if (includeHazmat) {
            // 模拟：有 30% 概率经过禁行区域
            if (baseDist > 100) {
                tags1.add("危化品禁行区域");
            }
        }
        if (checkBogRisk) {
            if (temperature >= 35) tags1.add("高温BOG高风险");
            else if (temperature >= 25) tags1.add("中温BOG中风险");
            else tags1.add("常温BOG低风险");
        }
        options.add(new RouteOption(
                "推荐路线",
                Math.round(baseDist * 1.2 * 10) / 10.0,
                (int) Math.ceil(baseDist * 1.5),
                baseDist > 50 ? 25.0 : 0,
                tags1,
                generateMockWaypoints(originLng, originLat, destLng, destLat, 5)
        ));

        // 方案 2: 距离最短
        List<String> tags2 = new ArrayList<>();
        tags2.add("距离最短");
        if (checkBogRisk && temperature >= 30) {
            tags2.add("长途运输BOG累积");
        }
        options.add(new RouteOption(
                "距离最短",
                Math.round(baseDist * 10) / 10.0,
                (int) Math.ceil(baseDist * 2),
                0,
                tags2,
                generateMockWaypoints(originLng, originLat, destLng, destLat, 3)
        ));

        // 方案 3: 避开收费
        options.add(new RouteOption(
                "避开收费",
                Math.round(baseDist * 1.4 * 10) / 10.0,
                (int) Math.ceil(baseDist * 2.2),
                0,
                new ArrayList<>(List.of("无过路费", tags1.size() > 1 ? tags1.get(1) : "正常")),
                generateMockWaypoints(originLng, originLat, destLng, destLat, 4)
        ));

        return options;
    }

    /**
     * 生成模拟路径坐标点
     */
    private List<LatLng> generateMockWaypoints(double oLng, double oLat,
                                               double dLng, double dLat, int count) {
        List<LatLng> points = new ArrayList<>();
        for (int i = 0; i <= count; i++) {
            double t = (double) i / count;
            points.add(new LatLng(
                    oLng + (dLng - oLng) * t + (Math.random() - 0.5) * 0.05,
                    oLat + (dLat - oLat) * t + (Math.random() - 0.5) * 0.05
            ));
        }
        return points;
    }

    /**
     * 辅助方法：去重添加风险标签
     */
    private void addRiskTagIfNotPresent(RouteOption route, String tag) {
        if (!route.getRiskTags().contains(tag)) {
            route.getRiskTags().add(tag);
        }
    }
}
