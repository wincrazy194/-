package com.hydro.resource.dto;

import java.util.List;

/**
 * 高德路径规划响应
 */
public class RouteResponse {

    /** 路径规划结果列表（多方案） */
    private List<RouteOption> options;

    /** 是否包含禁行区域规避 */
    private boolean hazmatRestricted;

    public RouteResponse() {}

    public RouteResponse(List<RouteOption> options, boolean hazmatRestricted) {
        this.options = options;
        this.hazmatRestricted = hazmatRestricted;
    }

    public List<RouteOption> getOptions() { return options; }
    public void setOptions(List<RouteOption> options) { this.options = options; }
    public boolean isHazmatRestricted() { return hazmatRestricted; }
    public void setHazmatRestricted(boolean hazmatRestricted) { this.hazmatRestricted = hazmatRestricted; }

    /**
     * 单条路径规划方案
     */
    public static class RouteOption {
        /** 方案名称 */
        private String name;
        /** 总距离（公里） */
        private double distance;
        /** 预计耗时（分钟） */
        private int duration;
        /** 过路费（元） */
        private double tollCost;
        /** 风险标签列表 */
        private List<String> riskTags;
        /** 路径坐标点 (lng,lat) */
        private List<LatLng> waypoints;

        public RouteOption() {}

        public RouteOption(String name, double distance, int duration, double tollCost,
                          List<String> riskTags, List<LatLng> waypoints) {
            this.name = name;
            this.distance = distance;
            this.duration = duration;
            this.tollCost = tollCost;
            this.riskTags = riskTags;
            this.waypoints = waypoints;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public double getDistance() { return distance; }
        public void setDistance(double distance) { this.distance = distance; }
        public int getDuration() { return duration; }
        public void setDuration(int duration) { this.duration = duration; }
        public double getTollCost() { return tollCost; }
        public void setTollCost(double tollCost) { this.tollCost = tollCost; }
        public List<String> getRiskTags() { return riskTags; }
        public void setRiskTags(List<String> riskTags) { this.riskTags = riskTags; }
        public List<LatLng> getWaypoints() { return waypoints; }
        public void setWaypoints(List<LatLng> waypoints) { this.waypoints = waypoints; }
    }

    /**
     * 经纬度坐标
     */
    public static class LatLng {
        private double lng;
        private double lat;

        public LatLng() {}
        public LatLng(double lng, double lat) {
            this.lng = lng;
            this.lat = lat;
        }

        public double getLng() { return lng; }
        public void setLng(double lng) { this.lng = lng; }
        public double getLat() { return lat; }
        public void setLat(double lat) { this.lat = lat; }
    }
}
