package com.hydro.order.service;

import com.hydro.order.entity.BizOrderNodeLog;
import com.hydro.order.entity.BizTransportOrder;

import java.util.List;

/**
 * 电子合同生成服务：生成 PDF 合同（含防伪水印、时间戳、电子签名）
 */
public interface ContractPdfService {

    /**
     * 为已完结的运输订单生成电子合同 PDF
     *
     * @param order 运输订单
     * @return 合同文件本地路径
     */
    String generateContract(BizTransportOrder order);

    /**
     * 获取合同文件
     *
     * @param orderId 订单 ID
     * @return 合同文件路径，未生成则返回 null
     */
    String getContractPath(Long orderId);

    /**
     * 生成电子回单 PDF（含节点时间轴、签收签名、GPS轨迹）
     *
     * @param order 运输订单
     * @param nodeLogs 订单节点日志
     * @return 回单文件本地路径
     */
    String generateReceipt(BizTransportOrder order, List<BizOrderNodeLog> nodeLogs);

    /**
     * 按订单号获取回单路径
     */
    String getReceiptPathByOrderNo(String orderNo);

    /**
     * 按订单 ID 获取回单路径
     */
    String getReceiptPath(Long orderId);
}
