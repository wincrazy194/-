package com.hydro.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import java.time.LocalDateTime;

@TableName("biz_tank")
public class BizTank {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String tankNo;
    private String tankType;
    private java.math.BigDecimal capacity;
    private java.math.BigDecimal maxPressure;
    private java.math.BigDecimal insulationFactor;
    private Integer status;
    private java.math.BigDecimal currentPressure;
    private java.math.BigDecimal currentTemperature;
    private java.math.BigDecimal currentLiquidLevel;
    private java.math.BigDecimal bogRate;
    private java.math.BigDecimal h2Concentration;
    private Integer sensorStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer delFlag;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getTankNo() { return tankNo; }
    public void setTankNo(String tankNo) { this.tankNo = tankNo; }
    public String getTankType() { return tankType; }
    public void setTankType(String tankType) { this.tankType = tankType; }
    public java.math.BigDecimal getCapacity() { return capacity; }
    public void setCapacity(java.math.BigDecimal capacity) { this.capacity = capacity; }
    public java.math.BigDecimal getMaxPressure() { return maxPressure; }
    public void setMaxPressure(java.math.BigDecimal maxPressure) { this.maxPressure = maxPressure; }
    public java.math.BigDecimal getInsulationFactor() { return insulationFactor; }
    public void setInsulationFactor(java.math.BigDecimal insulationFactor) { this.insulationFactor = insulationFactor; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public java.math.BigDecimal getCurrentPressure() { return currentPressure; }
    public void setCurrentPressure(java.math.BigDecimal currentPressure) { this.currentPressure = currentPressure; }
    public java.math.BigDecimal getCurrentTemperature() { return currentTemperature; }
    public void setCurrentTemperature(java.math.BigDecimal currentTemperature) { this.currentTemperature = currentTemperature; }
    public java.math.BigDecimal getCurrentLiquidLevel() { return currentLiquidLevel; }
    public void setCurrentLiquidLevel(java.math.BigDecimal currentLiquidLevel) { this.currentLiquidLevel = currentLiquidLevel; }
    public java.math.BigDecimal getBogRate() { return bogRate; }
    public void setBogRate(java.math.BigDecimal bogRate) { this.bogRate = bogRate; }
    public java.math.BigDecimal getH2Concentration() { return h2Concentration; }
    public void setH2Concentration(java.math.BigDecimal h2Concentration) { this.h2Concentration = h2Concentration; }
    public Integer getSensorStatus() { return sensorStatus; }
    public void setSensorStatus(Integer sensorStatus) { this.sensorStatus = sensorStatus; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public Integer getDelFlag() { return delFlag; }
    public void setDelFlag(Integer delFlag) { this.delFlag = delFlag; }
}
