package com.hydro.iot.handler;

import com.hivemq.client.mqtt.mqtt3.message.publish.Mqtt3Publish;
import com.hydro.iot.event.GpsLocationEvent;
import com.hydro.iot.event.IotEventPublisher;
import com.hydro.iot.event.SensorDataEvent;
import com.hydro.iot.service.IotDeviceSessionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * MQTT 数据处理器
 * 订阅设备 Topic，解析 JSON 载荷，发布 Spring 事件桥接到现有数据处理流程。
 *
 * Topic 约定：
 *   hydro/sensor/{deviceId}   — 传感器数据（压力、温度等）
 *   hydro/gps/{deviceId}      — GPS 位置数据
 *   hydro/device/register/{deviceId} — 设备注册/心跳
 */
@Component
public class MqttMessageHandler {
    private static final Logger log = LoggerFactory.getLogger(MqttMessageHandler.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired(required = false)
    private IotDeviceSessionService sessionService;

    /**
     * 处理传感器数据 Topic: hydro/sensor/{deviceId}
     *
     * 预期 JSON 格式：
     * {
     *   "pressure": 12.5,
     *   "temperature": 285.3,
     *   "timestamp": "2026-04-22T10:30:00"
     * }
     */
    public void onSensorData(Mqtt3Publish message) {
        try {
            String topic = message.getTopic().toString();
            String deviceId = extractDeviceId(topic, "hydro/sensor/");
            String payload = new String(message.getPayloadAsBytes());

            log.debug("[MQTT] Sensor data from {}: {}", deviceId, payload);

            // 发布 Spring 事件（与现有 TSDBPersistListener 对接）
            IotEventPublisher.publishSensorData(payload);

        } catch (Exception e) {
            log.error("[MQTT] Failed to process sensor data: {}", e.getMessage());
        }
    }

    /**
     * 处理 GPS 数据 Topic: hydro/gps/{deviceId}
     *
     * 预期 JSON 格式：
     * {
     *   "lon": 116.4074,
     *   "lat": 39.9042,
     *   "alt": 50,
     *   "speed": 60,
     *   "direction": 180,
     *   "timestamp": "2026-04-22T10:30:00"
     * }
     */
    public void onGpsData(Mqtt3Publish message) {
        try {
            String topic = message.getTopic().toString();
            String deviceId = extractDeviceId(topic, "hydro/gps/");
            String payload = new String(message.getPayloadAsBytes());

            log.debug("[MQTT] GPS data from {}: {}", deviceId, payload);

            JsonNode json = MAPPER.readTree(payload);
            double lon = json.has("lon") ? json.get("lon").asDouble() : 0;
            double lat = json.has("lat") ? json.get("lat").asDouble() : 0;
            short alt = (short) json.path("alt").asInt(0);
            short speed = (short) json.path("speed").asInt(0);
            short direction = (short) json.path("direction").asInt(0);
            String timestamp = json.path("timestamp").asText(System.currentTimeMillis() + "");
            String alarmFlag = json.path("alarm").asText("");

            // 发布 Spring 事件（与现有 TSDBPersistListener 对接）
            IotEventPublisher.publishGpsLocation(
                    deviceId, lon, lat, alt, speed, direction, timestamp, alarmFlag);

        } catch (Exception e) {
            log.error("[MQTT] Failed to process GPS data: {}", e.getMessage());
        }
    }

    /**
     * 处理设备注册 Topic: hydro/device/register/{deviceId}
     *
     * 预期 JSON 格式：
     * {
     *   "type": "VEHICLE",
     *   "tenantId": 1
     * }
     */
    public void onDeviceRegister(Mqtt3Publish message) {
        try {
            String topic = message.getTopic().toString();
            String deviceId = extractDeviceId(topic, "hydro/device/register/");
            String payload = new String(message.getPayloadAsBytes());

            log.info("[MQTT] Device registered: {} - {}", deviceId, payload);

            if (sessionService != null) {
                try {
                    JsonNode json = MAPPER.readTree(payload);
                    String deviceType = json.path("type").asText("UNKNOWN");
                    Long tenantId = json.path("tenantId").asLong(0);
                    sessionService.deviceOnline(deviceId, tenantId, deviceType, "mqtt:" + deviceId);
                } catch (Exception e) {
                    sessionService.deviceOnline(deviceId, 0L, "UNKNOWN", "mqtt:" + deviceId);
                }
            }

        } catch (Exception e) {
            log.error("[MQTT] Failed to process device register: {}", e.getMessage());
        }
    }

    /**
     * 从 Topic 中提取设备 ID
     */
    private String extractDeviceId(String topic, String prefix) {
        if (topic.startsWith(prefix)) {
            String remainder = topic.substring(prefix.length());
            // 支持子路径: hydro/sensor/vehicle01/engine
            int slashIdx = remainder.indexOf('/');
            return slashIdx > 0 ? remainder.substring(0, slashIdx) : remainder;
        }
        return "unknown";
    }
}
