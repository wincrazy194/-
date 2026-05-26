package com.hydro.market.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("biz_demand_bid")
public class BizDemandBid {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long demandId;
    private Long bidderTenantId;
    private BigDecimal bidAmount;
    private String remark;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // ========== 关联需求详情（非持久化字段，用于前端展示） ==========
    @TableField(exist = false)
    @JsonProperty("demandNo")
    private String demandNo;
    @TableField(exist = false)
    @JsonProperty("goodsType")
    private String goodsType;
    @TableField(exist = false)
    @JsonProperty("quantity")
    private BigDecimal quantity;
    @TableField(exist = false)
    @JsonProperty("startAddress")
    private String startAddress;
    @TableField(exist = false)
    @JsonProperty("endAddress")
    private String endAddress;
    @TableField(exist = false)
    @JsonProperty("biddingType")
    private Integer biddingType;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDemandId() { return demandId; }
    public void setDemandId(Long demandId) { this.demandId = demandId; }
    public Long getBidderTenantId() { return bidderTenantId; }
    public void setBidderTenantId(Long bidderTenantId) { this.bidderTenantId = bidderTenantId; }
    public BigDecimal getBidAmount() { return bidAmount; }
    public void setBidAmount(BigDecimal bidAmount) { this.bidAmount = bidAmount; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }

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
    public Integer getBiddingType() { return biddingType; }
    public void setBiddingType(Integer biddingType) { this.biddingType = biddingType; }
}
