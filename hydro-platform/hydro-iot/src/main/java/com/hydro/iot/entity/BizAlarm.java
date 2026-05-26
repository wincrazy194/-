package com.hydro.iot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import java.time.LocalDateTime;

/**
 * 告警记录实体 - 记录设备/运输过程中的各类告警事件
 */
@TableName("biz_alarm")
public class BizAlarm {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long vehicleId;
    /** 告警类型: PRESSURE(压力异常) / TEMP(温度异常) / GPS_DEVIATION(偏航) / SPEED(超速) / BOG(蒸发率超标) / OTHER */
    private String alarmType;
    /** 告警级别: 0-提示 1-警告 2-严重 */
    private Integer alarmLevel;
    private String alarmContent;
    /** 告警值 */
    private Double alarmValue;
    /** 阈值 */
    private Double thresholdValue;
    /** 位置信息 */
    private String location;
    /** 0-未处理 1-已处理 2-已忽略 */
    private Integer status;
    private String handlerRemark;
    private Long handlerUserId;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
    @TableLogic
    private Integer delFlag;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getAlarmType() { return alarmType; }
    public void setAlarmType(String alarmType) { this.alarmType = alarmType; }
    public Integer getAlarmLevel() { return alarmLevel; }
    public void setAlarmLevel(Integer alarmLevel) { this.alarmLevel = alarmLevel; }
    public String getAlarmContent() { return alarmContent; }
    public void setAlarmContent(String alarmContent) { this.alarmContent = alarmContent; }
    public Double getAlarmValue() { return alarmValue; }
    public void setAlarmValue(Double alarmValue) { this.alarmValue = alarmValue; }
    public Double getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(Double thresholdValue) { this.thresholdValue = thresholdValue; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getHandlerRemark() { return handlerRemark; }
    public void setHandlerRemark(String handlerRemark) { this.handlerRemark = handlerRemark; }
    public Long getHandlerUserId() { return handlerUserId; }
    public void setHandlerUserId(Long handlerUserId) { this.handlerUserId = handlerUserId; }
    public LocalDateTime getHandleTime() { return handleTime; }
    public void setHandleTime(LocalDateTime handleTime) { this.handleTime = handleTime; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public Integer getDelFlag() { return delFlag; }
    public void setDelFlag(Integer delFlag) { this.delFlag = delFlag; }
}
