package com.hydro.market.service.impl;

import com.hydro.market.entity.BizDemand;
import com.hydro.market.engine.MatchScoringEngine;
import com.hydro.market.mapper.BizDemandMapper;
import com.hydro.market.service.MarketMatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MarketMatchServiceImpl implements MarketMatchService {

    private static final Logger log = LoggerFactory.getLogger(MarketMatchServiceImpl.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BizDemandMapper bizDemandMapper;

    @Autowired
    private MatchScoringEngine matchScoringEngine;

    @Override
    public List<CarrierMatchResult> recommendCarriers(Long demandId) {
        BizDemand demand = bizDemandMapper.selectById(demandId);
        if (demand == null) {
            throw new RuntimeException("需求单不存在: " + demandId);
        }
        if (demand.getStartLngLat() == null || demand.getStartLngLat().isEmpty()) {
            throw new RuntimeException("需求单缺少起点坐标，无法计算距离");
        }

        String[] startCoords = demand.getStartLngLat().split(",");
        if (startCoords.length < 2
                || startCoords[0].trim().isEmpty()
                || startCoords[1].trim().isEmpty()) {
            throw new RuntimeException("起点坐标格式错误（需为 \"经度,纬度\"）: " + demand.getStartLngLat());
        }
        double startLat = Double.parseDouble(startCoords[1].trim());
        double startLon = Double.parseDouble(startCoords[0].trim());
        BigDecimal quantity = demand.getQuantity();

        // 计算路线距离（起点到终点的直线距离），作为承运方匹配依据
        double routeDistanceKm;
        if (demand.getEndLngLat() != null && !demand.getEndLngLat().isEmpty()) {
            String[] endCoords = demand.getEndLngLat().split(",");
            if (endCoords.length < 2
                    || endCoords[0].trim().isEmpty()
                    || endCoords[1].trim().isEmpty()) {
                throw new RuntimeException("终点坐标格式错误（需为 \"经度,纬度\"）: " + demand.getEndLngLat());
            }
            double endLat = Double.parseDouble(endCoords[1].trim());
            double endLon = Double.parseDouble(endCoords[0].trim());
            routeDistanceKm = haversineKm(startLat, startLon, endLat, endLon);
        } else {
            routeDistanceKm = 50.0; // 无终点坐标时的默认值
        }

        // 查询所有审核通过且状态启用的物流/一体化企业
        List<Map<String, Object>> tenants = jdbcTemplate.queryForList(
                "SELECT id, name, enterprise_type, DATEDIFF(NOW(), create_time) AS days_since_join " +
                "FROM sys_tenant WHERE audit_status = 1 AND status = 1 AND del_flag = 0 " +
                "AND enterprise_type IN ('LOGISTICS', 'INTEGRATED')"
        );

        List<CarrierMatchResult> results = new ArrayList<>();

        for (Map<String, Object> tenant : tenants) {
            Long tenantId = ((Number) tenant.get("id")).longValue();
            String tenantName = (String) tenant.get("name");
            String enterpriseType = (String) tenant.get("enterprise_type");
            int daysSinceJoin = ((Number) tenant.get("days_since_join")).intValue();

            // 查询该租户下可用车辆 (status=0, del_flag=0)
            List<Map<String, Object>> vehicles = jdbcTemplate.queryForList(
                    "SELECT id, max_load FROM biz_vehicle " +
                    "WHERE tenant_id = ? AND status = 0 AND del_flag = 0 AND max_load >= ?",
                    tenantId, quantity
            );

            if (vehicles.isEmpty()) {
                continue;
            }

            int availableVehicles = vehicles.size();

            // 计算平均载量匹配率
            double avgLoadRatio = vehicles.stream()
                    .mapToDouble(v -> ((Number) v.get("max_load")).doubleValue() / quantity.doubleValue())
                    .average().orElse(1.0);

            // 使用路线距离而非随机值，评分基于承运方的路线覆盖能力
            int score = matchScoringEngine.calcScore(routeDistanceKm, avgLoadRatio, availableVehicles, daysSinceJoin);
            String level = matchScoringEngine.matchLevel(score);

            CarrierMatchResult result = new CarrierMatchResult();
            result.setTenantId(tenantId);
            result.setTenantName(tenantName);
            result.setEnterpriseType(enterpriseType);
            result.setMatchScore(score);
            result.setMatchLevel(level);
            result.setDistanceKm(Math.round(routeDistanceKm * 10.0) / 10.0);
            result.setAvailableVehicles(availableVehicles);
            result.setReason(String.format("路线%.1fkm，%d辆可用车辆匹配，平均载量比%.2f，入驻%d天",
                    routeDistanceKm, availableVehicles, avgLoadRatio, daysSinceJoin));

            results.add(result);
        }

        // 按匹配分数降序排序，取 Top 10
        List<CarrierMatchResult> sorted = results.stream()
                .sorted(Comparator.comparingInt(CarrierMatchResult::getMatchScore).reversed())
                .limit(10)
                .collect(Collectors.toList());

        log.info("【智能匹配】 需求单 {} 共匹配 {} 家承运方，Top3: {}",
                demandId, sorted.size(),
                sorted.stream().limit(3).map(r -> r.getTenantName() + "(" + r.getMatchScore() + "分)").collect(Collectors.joining(", ")));

        return sorted;
    }

    /**
     * Haversine 公式计算两点间球面距离 (km)
     */
    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
