package com.hydro.market.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.market.entity.BizDemand;

import java.util.Map;

public interface BizDemandService extends IService<BizDemand> {

    /**
     * 加氢站/气源厂发布运输需求单
     */
    BizDemand publishDemand(BizDemand demand);

    /**
     * 保存需求草稿（未发布，仅自己可见）
     */
    BizDemand saveDraft(BizDemand demand);

    /**
     * 更新草稿
     */
    void updateDraft(BizDemand demand);

    /**
     * 将草稿发布到市场大厅
     */
    void publishDraft(Long demandId);

    /**
     * 撤回已发布的需求回草稿
     */
    void withdrawDemand(Long demandId);

    /**
     * 删除草稿
     */
    void deleteDraft(Long demandId);

    /**
     * 物流承运车队进行运力投标/抢单
     */
    boolean bidForDemand(Long demandId, java.math.BigDecimal bidAmount);

    /**
     * 储运一体模式：内部派发需求，直接生成订单并指派运力
     */
    Map<String, Object> internalDispatch(BizDemand demand, Long tenantId, Long driverUserId, Long vehicleId);
}
