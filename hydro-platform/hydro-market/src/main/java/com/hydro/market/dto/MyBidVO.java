package com.hydro.market.dto;

import java.math.BigDecimal;

/**
 * DTO for my-bids list with joined demand info.
 * Using a dedicated DTO avoids Jackson serialization issues with
 * @TableField(exist = false) on entity classes.
 */
public class MyBidVO {
    private Long id;
    private Long demandId;
    private BigDecimal bidAmount;
    private Integer status;
    // Joined demand fields
    private String demandNo;
    private String goodsType;
    private BigDecimal quantity;
    private String startAddress;
    private String endAddress;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDemandId() { return demandId; }
    public void setDemandId(Long demandId) { this.demandId = demandId; }
    public BigDecimal getBidAmount() { return bidAmount; }
    public void setBidAmount(BigDecimal bidAmount) { this.bidAmount = bidAmount; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getDemandNo() { return demandNo; }
    public void setDemandNo(String demandNo) { this.demandNo = demandNo; }
    public String getGoodsType() { return goodsType; }
    public void setGoodsType(String goodsType) { this.goodsType = goodsType; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getStartAddress() { return startAddress; }
    public void setStartAddress(String startAddress) { this.startAddress = startAddress; }
    public String getEndAddress() { return endAddress; }
    public void setEndAddress(String endAddress) { this.endAddress = endAddress; }
}
