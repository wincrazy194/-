package com.hydro.iot.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * IoT 数据事件发布器，供 Netty 非 Spring Handler 调用
 */
@Component
public class IotEventPublisher {

    private static ApplicationEventPublisher publisher;

    public IotEventPublisher(ApplicationEventPublisher publisher) {
        IotEventPublisher.publisher = publisher;
    }

    /**
     * 发布传感器数据事件
     */
    public static void publishSensorData(String rawData) {
        if (publisher != null) {
            publisher.publishEvent(new SensorDataEvent(IotEventPublisher.class, rawData));
        }
    }

    /**
     * 发布 GPS 位置事件（无租户信息，兼容旧调用方）
     */
    public static void publishGpsLocation(String terminalPhone, double longitude,
                                          double latitude, short altitude, short speed,
                                          short direction, String timestamp, String alarmFlag) {
        publishGpsLocation(terminalPhone, longitude, latitude, altitude, speed, direction, timestamp, alarmFlag, null);
    }

    /**
     * 发布 GPS 位置事件（含租户信息）
     */
    public static void publishGpsLocation(String terminalPhone, double longitude,
                                          double latitude, short altitude, short speed,
                                          short direction, String timestamp, String alarmFlag,
                                          Long tenantId) {
        if (publisher != null) {
            publisher.publishEvent(new GpsLocationEvent(
                    IotEventPublisher.class, terminalPhone, longitude, latitude,
                    altitude, speed, direction, timestamp, alarmFlag, tenantId));
        }
    }
}
