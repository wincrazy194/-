package com.hydro.iot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 时序数据库服务 — MySQL 实现
 *
 * 使用 MySQL tsdb_sensor_data 表存储传感器时序数据，
 * 使用 iot_gps_track 表存储 GPS 轨迹数据。
 * 启动时自动建表，无需外部 InfluxDB。
 */
@Service
public class TSDBService {

    private static final Logger log = LoggerFactory.getLogger(TSDBService.class);

    @Autowired
    private JdbcTemplate jdbc;

    @PostConstruct
    public void init() {
        try {
            jdbc.execute("""
                CREATE TABLE IF NOT EXISTS tsdb_sensor_data (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    device_id VARCHAR(100) NOT NULL,
                    sensor_type VARCHAR(50) NOT NULL,
                    value DOUBLE NOT NULL,
                    ts DATETIME NOT NULL
                )
            """);
            jdbc.execute("""
                CREATE TABLE IF NOT EXISTS iot_gps_track (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    device_id VARCHAR(100) NOT NULL,
                    tenant_id BIGINT NOT NULL,
                    lng DOUBLE NOT NULL,
                    lat DOUBLE NOT NULL,
                    speed DOUBLE,
                    direction DOUBLE,
                    gps_time VARCHAR(50),
                    create_time DATETIME NOT NULL
                )
            """);
            log.info("【TSDB】 MySQL 时序存储就绪");
        } catch (Exception e) {
            log.error("【TSDB】 建表失败: {}", e.getMessage());
        }
    }

    // ========== 传感器数据 ==========

    public void saveSensorData(String deviceId, String sensorType, double value) {
        try {
            jdbc.update(
                "INSERT INTO tsdb_sensor_data (device_id, sensor_type, value, ts) VALUES (?,?,?,?)",
                deviceId, sensorType, value, LocalDateTime.now()
            );
        } catch (Exception e) {
            log.error("【TSDB】 传感器写入失败: {}", e.getMessage());
        }
    }

    public List<SensorRecord> querySensorData(String deviceId, String sensorType, String startTime) {
        try {
            String sql = "SELECT device_id, sensor_type, value, ts FROM tsdb_sensor_data WHERE device_id=?";
            List<Object> params = new ArrayList<>();
            params.add(deviceId);
            if (sensorType != null) { sql += " AND sensor_type=?"; params.add(sensorType); }
            if (startTime != null && !startTime.isEmpty()) {
                try { sql += " AND ts >= ?"; params.add(LocalDateTime.now().minusHours(Long.parseLong(startTime.replaceAll("[^0-9]", "")))); }
                catch (NumberFormatException e) { log.debug("TSDB startTime 格式忽略: {}", startTime); }
            }
            sql += " ORDER BY ts DESC LIMIT 1000";
            return jdbc.query(sql, (rs, rowNum) -> {
                SensorRecord r = new SensorRecord();
                r.setDeviceId(rs.getString("device_id"));
                r.setSensorType(rs.getString("sensor_type"));
                r.setValue(rs.getDouble("value"));
                r.setTimestamp(rs.getString("ts"));
                return r;
            }, params.toArray());
        } catch (Exception e) {
            log.error("【TSDB】 传感器查询失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    // ========== GPS 数据 ==========

    public void saveGpsTracking(String deviceId, Long tenantId, double lng, double lat, short altitude, short speed, short direction, String gpsTime) {
        try {
            jdbc.update(
                "INSERT INTO iot_gps_track (device_id, tenant_id, lng, lat, speed, direction, gps_time, create_time) VALUES (?,?,?,?,?,?,?,NOW())",
                deviceId, tenantId != null ? tenantId : 0L, lng, lat, speed, direction, gpsTime
            );
        } catch (Exception e) {
            log.debug("【TSDB】 GPS 写入失败(表可能不存在): {}", e.getMessage());
        }
    }

    public List<GpsPoint> queryGpsTracking(String deviceId, String startTime, String endTime) {
        try {
            String sql = "SELECT device_id, lng, lat, speed, direction, gps_time FROM iot_gps_track WHERE device_id=? ORDER BY gps_time DESC LIMIT 500";
            return jdbc.query(sql, (rs, rowNum) -> {
                GpsPoint p = new GpsPoint();
                p.setDeviceId(rs.getString("device_id"));
                p.setLongitude(rs.getDouble("lng"));
                p.setLatitude(rs.getDouble("lat"));
                p.setSpeed((short) rs.getInt("speed"));
                p.setDirection((short) rs.getInt("direction"));
                p.setGpsTime(rs.getString("gps_time"));
                return p;
            }, deviceId);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    // ========== 实时设备数据 ==========

    public List<Map<String, Object>> getLatestGpsForAllDevices() {
        try {
            return jdbc.query(
                "SELECT device_id, lng, lat, speed, direction, gps_time FROM iot_gps_track WHERE gps_time >= DATE_SUB(NOW(), INTERVAL 1 HOUR) ORDER BY gps_time DESC LIMIT 100",
                (rs, rowNum) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("deviceId", rs.getString("device_id"));
                    m.put("longitude", rs.getDouble("lng"));
                    m.put("latitude", rs.getDouble("lat"));
                    m.put("speed", rs.getInt("speed"));
                    m.put("ts", rs.getString("gps_time"));
                    return m;
                }
            );
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public List<Map<String, Object>> getLatestSensorData(String deviceId) {
        try {
            return jdbc.query(
                "SELECT t1.sensor_type, t1.value, t1.ts FROM tsdb_sensor_data t1 INNER JOIN (SELECT sensor_type, MAX(ts) AS max_ts FROM tsdb_sensor_data WHERE device_id=? GROUP BY sensor_type) t2 ON t1.sensor_type=t2.sensor_type AND t1.ts=t2.max_ts WHERE t1.device_id=?",
                (rs, rowNum) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("sensorType", rs.getString("sensor_type"));
                    m.put("value", rs.getDouble("value"));
                    m.put("ts", rs.getString("ts"));
                    return m;
                }, deviceId, deviceId
            );
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    // ========== 健康状态 ==========

    public String getFallbackStatus() {
        try {
            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM tsdb_sensor_data", Integer.class);
            return "usingMemoryFallback=false, storedRecords=" + (count != null ? count : 0);
        } catch (Exception e) {
            return "usingMemoryFallback=false, storedRecords=0";
        }
    }

    // ========== DTOs (unchanged interface) ==========

    public static class GpsPoint {
        private String deviceId;
        private double longitude;
        private double latitude;
        private short altitude;
        private short speed;
        private short direction;
        private String gpsTime;
        private String timestamp;
        public String getDeviceId() { return deviceId; }
        public void setDeviceId(String d) { this.deviceId = d; }
        public double getLongitude() { return longitude; }
        public void setLongitude(double v) { this.longitude = v; }
        public double getLatitude() { return latitude; }
        public void setLatitude(double v) { this.latitude = v; }
        public short getAltitude() { return altitude; }
        public void setAltitude(short v) { this.altitude = v; }
        public short getSpeed() { return speed; }
        public void setSpeed(short v) { this.speed = v; }
        public short getDirection() { return direction; }
        public void setDirection(short v) { this.direction = v; }
        public String getGpsTime() { return gpsTime; }
        public void setGpsTime(String v) { this.gpsTime = v; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String v) { this.timestamp = v; }
    }

    public static class SensorRecord {
        private String deviceId;
        private String sensorType;
        private double value;
        private String timestamp;
        public String getDeviceId() { return deviceId; }
        public void setDeviceId(String v) { this.deviceId = v; }
        public String getSensorType() { return sensorType; }
        public void setSensorType(String v) { this.sensorType = v; }
        public double getValue() { return value; }
        public void setValue(double v) { this.value = v; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String v) { this.timestamp = v; }
    }
}
