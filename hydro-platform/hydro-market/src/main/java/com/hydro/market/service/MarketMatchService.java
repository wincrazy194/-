package com.hydro.market.service;

import java.util.List;

public interface MarketMatchService {

    /**
     * 智能匹配推荐
     * 根据需求单的起点、货物类型、数量等，推荐合适的承运方
     * @param demandId 需求单ID
     * @return 匹配结果列表（按匹配度降序）
     */
    List<CarrierMatchResult> recommendCarriers(Long demandId);

    class CarrierMatchResult {
        private Long tenantId;
        private String tenantName;
        private String enterpriseType;
        private int matchScore;
        private String matchLevel;
        private double distanceKm;
        private int availableVehicles;
        private String reason;

        public Long getTenantId() { return tenantId; }
        public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
        public String getTenantName() { return tenantName; }
        public void setTenantName(String tenantName) { this.tenantName = tenantName; }
        public String getEnterpriseType() { return enterpriseType; }
        public void setEnterpriseType(String enterpriseType) { this.enterpriseType = enterpriseType; }
        public int getMatchScore() { return matchScore; }
        public void setMatchScore(int matchScore) { this.matchScore = matchScore; }
        public String getMatchLevel() { return matchLevel; }
        public void setMatchLevel(String matchLevel) { this.matchLevel = matchLevel; }
        public double getDistanceKm() { return distanceKm; }
        public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
        public int getAvailableVehicles() { return availableVehicles; }
        public void setAvailableVehicles(int availableVehicles) { this.availableVehicles = availableVehicles; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
