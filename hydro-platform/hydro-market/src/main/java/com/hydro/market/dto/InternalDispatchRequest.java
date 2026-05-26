package com.hydro.market.dto;

import java.math.BigDecimal;

public class InternalDispatchRequest {

    private String goodsType;
    private String startAddress;
    private String endAddress;
    private String expectTimeStart;
    private String expectTimeEnd;
    private BigDecimal budgetAmount;
    private BigDecimal quantity;
    private Long driverUserId;
    private Long vehicleId;

    public String getGoodsType() { return goodsType; }
    public void setGoodsType(String goodsType) { this.goodsType = goodsType; }

    public String getStartAddress() { return startAddress; }
    public void setStartAddress(String startAddress) { this.startAddress = startAddress; }

    public String getEndAddress() { return endAddress; }
    public void setEndAddress(String endAddress) { this.endAddress = endAddress; }

    public String getExpectTimeStart() { return expectTimeStart; }
    public void setExpectTimeStart(String expectTimeStart) { this.expectTimeStart = expectTimeStart; }

    public String getExpectTimeEnd() { return expectTimeEnd; }
    public void setExpectTimeEnd(String expectTimeEnd) { this.expectTimeEnd = expectTimeEnd; }

    public BigDecimal getBudgetAmount() { return budgetAmount; }
    public void setBudgetAmount(BigDecimal budgetAmount) { this.budgetAmount = budgetAmount; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public Long getDriverUserId() { return driverUserId; }
    public void setDriverUserId(Long driverUserId) { this.driverUserId = driverUserId; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
}
