package com.hydro.common.event;

import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;

/**
 * 中标接受事件
 * 发布: hydro-market 模块在需求方确认报价后发布
 * 监听: hydro-order 模块响应并自动生成运输订单
 */
public class BidAcceptedEvent extends ApplicationEvent {
    private final Long demandId;
    private final Long bidId;
    private final Long bidderTenantId;
    private final BigDecimal bidAmount;
    private final String cargoDesc;

    // 从需求单复制的路线与货物字段，避免订单模块跨模块查库
    private final String startAddress;
    private final String endAddress;
    private final String startLngLat;
    private final String endLngLat;
    private final String goodsType;
    private final BigDecimal quantity;

    public BidAcceptedEvent(Object source, Long demandId, Long bidId, Long bidderTenantId,
                            BigDecimal bidAmount, String cargoDesc,
                            String startAddress, String endAddress,
                            String startLngLat, String endLngLat,
                            String goodsType, BigDecimal quantity) {
        super(source);
        this.demandId = demandId;
        this.bidId = bidId;
        this.bidderTenantId = bidderTenantId;
        this.bidAmount = bidAmount;
        this.cargoDesc = cargoDesc != null ? cargoDesc : "氢能货物";
        this.startAddress = startAddress;
        this.endAddress = endAddress;
        this.startLngLat = startLngLat;
        this.endLngLat = endLngLat;
        this.goodsType = goodsType;
        this.quantity = quantity;
    }

    public Long getDemandId() { return demandId; }
    public Long getBidId() { return bidId; }
    public Long getBidderTenantId() { return bidderTenantId; }
    public BigDecimal getBidAmount() { return bidAmount; }
    public String getCargoDesc() { return cargoDesc; }
    public String getStartAddress() { return startAddress; }
    public String getEndAddress() { return endAddress; }
    public String getStartLngLat() { return startLngLat; }
    public String getEndLngLat() { return endLngLat; }
    public String getGoodsType() { return goodsType; }
    public BigDecimal getQuantity() { return quantity; }
}
