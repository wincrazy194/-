package com.hydro.order.listener;

import com.hydro.common.event.BidAcceptedEvent;
import com.hydro.order.service.BizTransportOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 中标自动建单监听器
 * 监听市场模块发出的 BidAcceptedEvent，自动生成运输订单
 */
@Component
public class BidAcceptedOrderListener {

    private static final Logger log = LoggerFactory.getLogger(BidAcceptedOrderListener.class);

    private final BizTransportOrderService orderService;

    public BidAcceptedOrderListener(BizTransportOrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 在 acceptBid 事务提交前同步处理订单生成。
     * 如果订单生成失败，市场事务（报价接受/需求状态变更）一并回滚，避免产生"报价已接受但无运输订单"的孤儿状态。
     */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onBidAccepted(BidAcceptedEvent event) {
        log.info("[中标建单] 收到中标事件: demandId={}, bidId={}, carrierTenantId={}, amount={}",
                event.getDemandId(), event.getBidId(), event.getBidderTenantId(), event.getBidAmount());
        orderService.generateOrderFromDemand(event);
        log.info("[中标建单] 订单生成成功: demandId={}", event.getDemandId());
    }
}
