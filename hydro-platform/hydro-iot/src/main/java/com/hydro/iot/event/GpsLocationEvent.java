package com.hydro.iot.event;

import org.springframework.context.ApplicationEvent;

/**
 * GPS 位置上报事件
 * JT/T 808 0x0200 位置信息上报触发
 */
public class GpsLocationEvent extends ApplicationEvent {

    private final String terminalPhone;
    private final double longitude;
    private final double latitude;
    private final short altitude;
    private final short speed;
    private final short direction;
    private final String gpsTime;
    private final String alarmFlag;
    private final Long tenantId;

    public GpsLocationEvent(Object source, String terminalPhone, double longitude,
                            double latitude, short altitude, short speed,
                            short direction, String gpsTime, String alarmFlag) {
        this(source, terminalPhone, longitude, latitude, altitude, speed, direction, gpsTime, alarmFlag, null);
    }

    public GpsLocationEvent(Object source, String terminalPhone, double longitude,
                            double latitude, short altitude, short speed,
                            short direction, String gpsTime, String alarmFlag, Long tenantId) {
        super(source);
        this.terminalPhone = terminalPhone;
        this.longitude = longitude;
        this.latitude = latitude;
        this.altitude = altitude;
        this.speed = speed;
        this.direction = direction;
        this.gpsTime = gpsTime;
        this.alarmFlag = alarmFlag;
        this.tenantId = tenantId;
    }

    public String getTerminalPhone() { return terminalPhone; }
    public double getLongitude() { return longitude; }
    public double getLatitude() { return latitude; }
    public short getAltitude() { return altitude; }
    public short getSpeed() { return speed; }
    public short getDirection() { return direction; }
    public String getGpsTime() { return gpsTime; }
    public String getAlarmFlag() { return alarmFlag; }
    public Long getTenantId() { return tenantId; }

    /**
     * 转为 JSON 字符串（供 SSE 推送用）
     */
    public String toJson() {
        return String.format(
                "{\"terminalPhone\":\"%s\",\"lon\":%.6f,\"lat\":%.6f,\"alt\":%d,\"speed\":%.1f,\"dir\":%d,\"time\":\"%s\",\"alarm\":\"%s\"}",
                terminalPhone, longitude, latitude, altitude, speed / 10.0, direction, gpsTime, alarmFlag);
    }
}
