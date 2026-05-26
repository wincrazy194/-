package com.hydro.market.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 需求单状态:
 * -1 = 草稿(未发布,仅自己可见)
 *  0 = 大厅待匹配(公开可见,可投标)
 *  1 = 选标中(已锁定承运方)
 *  2 = 已达成(已确认报价,等待生成运输订单)
 *  9 = 已过期/已撤回
 */
@TableName("biz_demand")
public class BizDemand {
    /** 需求模式: 1=市场大厅(储运分离) 2=内部派发(储运一体) */
    public static final int MODE_MARKET = 1;
    public static final int MODE_INTERNAL = 2;

    public static final int STATUS_DRAFT = -1;
    public static final int STATUS_OPEN = 0;
    public static final int STATUS_BIDDING = 1;
    public static final int STATUS_DONE = 2;
    public static final int STATUS_EXPIRED = 9;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String demandNo;
    private String goodsType;
    private java.math.BigDecimal quantity;
    private String startAddress;
    private String startLngLat;
    private String endAddress;
    private String endLngLat;
    private LocalDateTime expectTimeStart;
    private LocalDateTime expectTimeEnd;
    private Integer biddingType;
    private java.math.BigDecimal budgetAmount;
    /** 需求模式: 1=市场大厅(储运分离) 2=内部派发(储运一体) */
    private Integer demandMode;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // ========== 关联报价数（非持久化字段，用于前端展示） ==========
    @TableField(exist = false)
    private Integer bidCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getDemandNo() { return demandNo; }
    public void setDemandNo(String demandNo) { this.demandNo = demandNo; }
    public String getGoodsType() { return goodsType; }
    public void setGoodsType(String goodsType) { this.goodsType = goodsType; }
    public java.math.BigDecimal getQuantity() { return quantity; }
    public void setQuantity(java.math.BigDecimal quantity) { this.quantity = quantity; }
    public String getStartAddress() { return startAddress; }
    public void setStartAddress(String startAddress) { this.startAddress = startAddress; }
    public String getStartLngLat() { return startLngLat; }
    public void setStartLngLat(String startLngLat) { this.startLngLat = startLngLat; }
    public String getEndAddress() { return endAddress; }
    public void setEndAddress(String endAddress) { this.endAddress = endAddress; }
    public String getEndLngLat() { return endLngLat; }
    public void setEndLngLat(String endLngLat) { this.endLngLat = endLngLat; }
    public LocalDateTime getExpectTimeStart() { return expectTimeStart; }
    public void setExpectTimeStart(LocalDateTime expectTimeStart) { this.expectTimeStart = expectTimeStart; }
    public LocalDateTime getExpectTimeEnd() { return expectTimeEnd; }
    public void setExpectTimeEnd(LocalDateTime expectTimeEnd) { this.expectTimeEnd = expectTimeEnd; }
    public Integer getBiddingType() { return biddingType; }
    public void setBiddingType(Integer biddingType) { this.biddingType = biddingType; }
    public java.math.BigDecimal getBudgetAmount() { return budgetAmount; }
    public void setBudgetAmount(java.math.BigDecimal budgetAmount) { this.budgetAmount = budgetAmount; }
    public Integer getDemandMode() { return demandMode; }
    public void setDemandMode(Integer demandMode) { this.demandMode = demandMode; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }

    public Integer getBidCount() { return bidCount; }
    public void setBidCount(Integer bidCount) { this.bidCount = bidCount; }
}
