package com.hydro.iot.listener;

import com.hydro.iot.event.GpsLocationEvent;
import com.hydro.iot.event.SensorDataEvent;
import com.hydro.iot.service.TSDBService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 时序数据持久化监听器
 * 监听 GPS 和传感器事件，写入 InfluxDB 时序数据库
 */
@Component
public class TSDBPersistListener {

    private static final Logger log = LoggerFactory.getLogger(TSDBPersistListener.class);
    private static final Pattern PRESSURE_PATTERN = Pattern.compile("pressure[:\\s]*([\\d.]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TEMP_PATTERN = Pattern.compile("temp(?:erature)?[:\\s]*([\\d.-]+)", Pattern.CASE_INSENSITIVE);

    @Autowired
    private TSDBService tsdbService;

    /**
     * 持久化 GPS 位置数据到 InfluxDB
     */
    @EventListener
    public void onGpsLocation(GpsLocationEvent event) {
        try {
            tsdbService.saveGpsTracking(
                    event.getTerminalPhone(),
                    event.getTenantId(),
                    event.getLongitude(),
                    event.getLatitude(),
                    event.getAltitude(),
                    event.getSpeed(),
                    event.getDirection(),
                    event.getGpsTime()
            );
        } catch (Exception e) {
            log.error("【TSDB 持久化】 GPS 数据持久化失败: {}", e.getMessage());
        }
    }

    /**
     * 解析传感器原始数据并持久化到 InfluxDB
     * 尝试从原始文本中提取 pressure 和 temperature 值
     */
    @EventListener
    public void onSensorData(SensorDataEvent event) {
        String rawData = event.getRawData();
        if (rawData == null || rawData.isEmpty()) return;

        try {
            // 尝试解析压力值
            Matcher pressureMatcher = PRESSURE_PATTERN.matcher(rawData);
            if (pressureMatcher.find()) {
                double pressure = Double.parseDouble(pressureMatcher.group(1));
                tsdbService.saveSensorData("iot-device", "pressure", pressure);
            }

            // 尝试解析温度值
            Matcher tempMatcher = TEMP_PATTERN.matcher(rawData);
            if (tempMatcher.find()) {
                double temp = Double.parseDouble(tempMatcher.group(1));
                tsdbService.saveSensorData("iot-device", "temperature", temp);
            }
        } catch (Exception e) {
            log.debug("【TSDB 持久化】 传感器数据解析失败 (原始格式不支持): {}", e.getMessage());
        }
    }
}
