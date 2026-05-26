package com.hydro.market.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.market.dto.MyBidVO;
import com.hydro.market.entity.BizDemandBid;

public interface BizDemandBidService extends IService<BizDemandBid> {
    Page<BizDemandBid> getByDemandId(Long demandId, Integer page, Integer size);
    Page<MyBidVO> getMyBids(Long tenantId, Integer page, Integer size);
    boolean bid(Long demandId, java.math.BigDecimal bidAmount, String remark, Long tenantId);
    /**
     * 接受报价（含租户隔离校验）
     * @param bidId 报价记录 ID
     * @param requestTenantId 请求方租户 ID（用于防御性校验）
     */
    boolean acceptBid(Long bidId, Long requestTenantId);
    int rejectOtherBids(Long demandId, Long excludeBidId);

    /**
     * 市场参考价查询：按货物类型统计历史中标均价/最高/最低/单量
     * @param daysWithin 查询天数范围（默认30天）
     * @return 各货物类型的参考价格统计
     */
    java.util.List<java.util.Map<String, Object>> getReferencePrices(int daysWithin);
}
