package com.hydro.iot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 设备在线状态表
 * 记录设备连接状态、最后心跳时间、会话信息
 */
@TableName("iot_device_session")
public class IotDeviceSession {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String deviceId;
    private Long tenantId;
    private String deviceType;
    private Integer onlineStatus;
    private String channelInfo;
    private LocalDateTime lastHeartbeat;
    private LocalDateTime connectTime;
    private LocalDateTime disconnectTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
    public Integer getOnlineStatus() { return onlineStatus; }
    public void setOnlineStatus(Integer onlineStatus) { this.onlineStatus = onlineStatus; }
    public String getChannelInfo() { return channelInfo; }
    public void setChannelInfo(String channelInfo) { this.channelInfo = channelInfo; }
    public LocalDateTime getLastHeartbeat() { return lastHeartbeat; }
    public void setLastHeartbeat(LocalDateTime lastHeartbeat) { this.lastHeartbeat = lastHeartbeat; }
    public LocalDateTime getConnectTime() { return connectTime; }
    public void setConnectTime(LocalDateTime connectTime) { this.connectTime = connectTime; }
    public LocalDateTime getDisconnectTime() { return disconnectTime; }
    public void setDisconnectTime(LocalDateTime disconnectTime) { this.disconnectTime = disconnectTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
