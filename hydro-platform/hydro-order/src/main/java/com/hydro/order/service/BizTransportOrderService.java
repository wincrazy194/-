package com.hydro.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.order.entity.BizTransportOrder;

public interface BizTransportOrderService extends IService<BizTransportOrder> {

    /**
     * 接单成功后，由大厅模块通过事件调用，自动裂变为真实的物流排班单
     */
    BizTransportOrder generateOrderFromDemand(com.hydro.common.event.BidAcceptedEvent event);

    /**
     * 调度员指派车辆和司机
     */
    void dispatch(Long orderId, Long driverUserId, Long vehicleId);

    /**
     * 一体化模式快捷派车：生成订单 + 指派运力一步完成
     */
    BizTransportOrder quickDispatch(Long demandId, Long carrierTenantId, java.math.BigDecimal finalFee,
                                    Long driverUserId, Long vehicleId, String cargoDesc,
                                    String startAddress, String endAddress,
                                    String startLngLat, String endLngLat, java.math.BigDecimal quantity);

    /**
     * 装货完成扫码确认
     */
    void loadingConfirm(Long orderId, String location, String snapshotImg);

    /**
     * 发车确认（进入在途状态）
     */
    void departConfirm(Long orderId, String location);

    /**
     * 到达目的地，开始卸货
     */
    void unloadingStart(Long orderId, String location, String snapshotImg);

    /**
     * 卸货完成，签收完结订单
     */
    void signAndFinish(Long orderId, String location, String snapshotImg, String signatureUrl);

    /**
     * 扫码交接确认：校验订单号有效性、确认扫码人是该订单的驾驶员，自动驱动订单状态流转到下一节点
     * @param orderNo 订单编号（二维码内容）
     * @param operatorUserId 操作人用户ID（由调用方传入，避免服务层依赖 ThreadLocal）
     * @param gpsLng 经度
     * @param gpsLat 纬度
     * @param snapshotImg 现场照片 URL
     * @return 更新后的订单信息
     */
    BizTransportOrder scanConfirm(String orderNo, Long operatorUserId, double gpsLng, double gpsLat, String snapshotImg);

    /**
     * 取消订单（仅 CREATED/DISPATCHED 状态可取消）
     */
    void cancelOrder(Long orderId, String reason);
}
