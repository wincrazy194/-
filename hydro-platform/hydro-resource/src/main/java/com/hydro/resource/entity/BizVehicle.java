package com.hydro.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import java.time.LocalDateTime;

@TableName("biz_vehicle")
public class BizVehicle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String plateNo;
    private String vin;
    private String vehicleType;
    private java.math.BigDecimal maxLoad;
    private Long bindTankId;
    private Integer status;
    /** 实时GPS经度 */
    private java.math.BigDecimal lng;
    /** 实时GPS纬度 */
    private java.math.BigDecimal lat;
    /** 实时速度(km/h) */
    private java.math.BigDecimal speed;
    /** 当前地址 */
    private String currentAddress;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer delFlag;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }
    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public java.math.BigDecimal getMaxLoad() { return maxLoad; }
    public void setMaxLoad(java.math.BigDecimal maxLoad) { this.maxLoad = maxLoad; }
    public Long getBindTankId() { return bindTankId; }
    public void setBindTankId(Long bindTankId) { this.bindTankId = bindTankId; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public Integer getDelFlag() { return delFlag; }
    public void setDelFlag(Integer delFlag) { this.delFlag = delFlag; }
    public java.math.BigDecimal getLng() { return lng; }
    public void setLng(java.math.BigDecimal lng) { this.lng = lng; }
    public java.math.BigDecimal getLat() { return lat; }
    public void setLat(java.math.BigDecimal lat) { this.lat = lat; }
    public java.math.BigDecimal getSpeed() { return speed; }
    public void setSpeed(java.math.BigDecimal speed) { this.speed = speed; }
    public String getCurrentAddress() { return currentAddress; }
    public void setCurrentAddress(String currentAddress) { this.currentAddress = currentAddress; }
}
