package com.hydro.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("biz_transport_order")
public class BizTransportOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long demandId;
    private String orderNo;
    private String displayNo;
    private String cargoDesc;
    private String goodsType;
    private String startAddress;
    private String endAddress;
    private java.math.BigDecimal startLng;
    private java.math.BigDecimal startLat;
    private java.math.BigDecimal endLng;
    private java.math.BigDecimal endLat;
    private java.math.BigDecimal cargoWeight;
    private Long driverUserId;
    private String driverName;
    private Long vehicleId;
    private String plateNo;
    private String stateMachine;
    private String contractUrl;
    private String receiptUrl;
    private java.math.BigDecimal totalFee;
    private String cancelReason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer delFlag;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getDemandId() { return demandId; }
    public void setDemandId(Long demandId) { this.demandId = demandId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getDisplayNo() { return displayNo; }
    public void setDisplayNo(String displayNo) { this.displayNo = displayNo; }
    public String getCargoDesc() { return cargoDesc; }
    public void setCargoDesc(String cargoDesc) { this.cargoDesc = cargoDesc; }
    public String getGoodsType() { return goodsType; }
    public void setGoodsType(String goodsType) { this.goodsType = goodsType; }
    public String getStartAddress() { return startAddress; }
    public void setStartAddress(String startAddress) { this.startAddress = startAddress; }
    public String getEndAddress() { return endAddress; }
    public void setEndAddress(String endAddress) { this.endAddress = endAddress; }
    public java.math.BigDecimal getStartLng() { return startLng; }
    public void setStartLng(java.math.BigDecimal startLng) { this.startLng = startLng; }
    public java.math.BigDecimal getStartLat() { return startLat; }
    public void setStartLat(java.math.BigDecimal startLat) { this.startLat = startLat; }
    public java.math.BigDecimal getEndLng() { return endLng; }
    public void setEndLng(java.math.BigDecimal endLng) { this.endLng = endLng; }
    public java.math.BigDecimal getEndLat() { return endLat; }
    public void setEndLat(java.math.BigDecimal endLat) { this.endLat = endLat; }
    public java.math.BigDecimal getCargoWeight() { return cargoWeight; }
    public void setCargoWeight(java.math.BigDecimal cargoWeight) { this.cargoWeight = cargoWeight; }
    public Long getDriverUserId() { return driverUserId; }
    public void setDriverUserId(Long driverUserId) { this.driverUserId = driverUserId; }
    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }
    public String getStateMachine() { return stateMachine; }
    public void setStateMachine(String stateMachine) { this.stateMachine = stateMachine; }
    public String getContractUrl() { return contractUrl; }
    public void setContractUrl(String contractUrl) { this.contractUrl = contractUrl; }
    public String getReceiptUrl() { return receiptUrl; }
    public void setReceiptUrl(String receiptUrl) { this.receiptUrl = receiptUrl; }
    public java.math.BigDecimal getTotalFee() { return totalFee; }
    public void setTotalFee(java.math.BigDecimal totalFee) { this.totalFee = totalFee; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public Integer getDelFlag() { return delFlag; }
    public void setDelFlag(Integer delFlag) { this.delFlag = delFlag; }
}
