package com.hydro.market.engine;

import com.hydro.common.service.SysConfigService;
import com.hydro.common.service.impl.SysConfigServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * 智能匹配评分引擎
 * 权重参数从配置中心动态读取，支持热更新
 */
@Component
public class MatchScoringEngine {

    @Autowired
    private SysConfigService sysConfigService;

    // 运行时缓存的权重和参数
    private volatile double distanceWeight = 0.4;
    private volatile double loadWeight = 0.3;
    private volatile double fleetWeight = 0.15;
    private volatile double creditWeight = 0.15;
    private volatile double maxDistanceKm = 500;
    private volatile int excellentMin = 85;
    private volatile int recommendMin = 70;
    private volatile int availableMin = 50;

    @PostConstruct
    public void loadWeights() {
        try {
            distanceWeight = parseDouble("MATCH_SCORE", "distance_weight", 0.4);
            loadWeight = parseDouble("MATCH_SCORE", "load_weight", 0.3);
            fleetWeight = parseDouble("MATCH_SCORE", "fleet_weight", 0.15);
            creditWeight = parseDouble("MATCH_SCORE", "credit_weight", 0.15);
            maxDistanceKm = parseDouble("MATCH_SCORE", "max_distance_km", 500);
            excellentMin = parseInt("MATCH_LEVEL", "excellent_min", 85);
            recommendMin = parseInt("MATCH_LEVEL", "recommend_min", 70);
            availableMin = parseInt("MATCH_LEVEL", "available_min", 50);
        } catch (Exception e) {
            // 配置尚未初始化，使用默认值
        }
    }

    @EventListener(SysConfigServiceImpl.ConfigChangeEvent.class)
    public void onConfigChange(SysConfigServiceImpl.ConfigChangeEvent event) {
        if ("MATCH_SCORE".equals(event.getGroup()) || "MATCH_LEVEL".equals(event.getGroup())) {
            loadWeights();
        }
    }

    private double parseDouble(String group, String key, double defaultVal) {
        String v = sysConfigService.getValue(group, key);
        return v != null ? Double.parseDouble(v) : defaultVal;
    }

    private int parseInt(String group, String key, int defaultVal) {
        String v = sysConfigService.getValue(group, key);
        return v != null ? Integer.parseInt(v) : defaultVal;
    }

    /**
     * Haversine 公式计算两点距离 (km)
     */
    public double calcDistance(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * 计算综合匹配分数 (0-100)
     */
    public int calcScore(double distance, double loadRatio, int vehicleCount, int daysSinceJoin) {
        // 距离评分: 0km=100分, maxDistanceKm=0分
        double distanceScore = Math.max(0, 100 - (distance / maxDistanceKm) * 100);

        // 运力匹配评分: loadRatio=1.0 最优, >1.5 浪费运力扣分
        double loadScore;
        if (loadRatio >= 1.0 && loadRatio <= 1.5) {
            loadScore = 100 - Math.abs(loadRatio - 1.2) * 100;
        } else if (loadRatio < 1.0) {
            loadScore = 0;
        } else {
            loadScore = Math.max(0, 100 - (loadRatio - 1.5) * 50);
        }

        // 车队规模评分: 1辆车=30分, 5+辆=100分
        double fleetScore = Math.min(100, 30 + (vehicleCount - 1) * 17.5);

        // 信用评分: 入驻时间, 30天=30分, 365天=100分
        double creditScore = Math.min(100, 30 + (daysSinceJoin / 365.0) * 70);

        return (int) Math.min(100, Math.round(
                distanceScore * distanceWeight
                + loadScore * loadWeight
                + fleetScore * fleetWeight
                + creditScore * creditWeight
        ));
    }

    /**
     * 匹配等级描述 (阈值从配置中心读取)
     */
    public String matchLevel(int score) {
        if (score >= excellentMin) return "极佳";
        if (score >= recommendMin) return "推荐";
        if (score >= availableMin) return "可用";
        return "一般";
    }
}
