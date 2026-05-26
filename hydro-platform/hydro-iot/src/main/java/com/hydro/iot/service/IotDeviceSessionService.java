package com.hydro.iot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.iot.entity.IotDeviceSession;

import java.util.List;

public interface IotDeviceSessionService extends IService<IotDeviceSession> {

    /**
     * 设备上线（记录连接信息）
     */
    void deviceOnline(String deviceId, Long tenantId, String deviceType, String channelInfo);

    /**
     * 设备下线（更新断开时间和状态）
     */
    void deviceOffline(String deviceId);

    /**
     * 更新心跳时间
     */
    void heartbeat(String deviceId);

    /**
     * 查询租户下所有设备的在线状态
     */
    List<IotDeviceSession> getDeviceOnlineStatus(Long tenantId, Integer onlineStatus);
}
