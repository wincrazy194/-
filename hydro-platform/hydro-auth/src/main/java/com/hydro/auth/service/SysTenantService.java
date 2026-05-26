package com.hydro.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.auth.entity.SysTenant;

public interface SysTenantService extends IService<SysTenant> {

    /**
     * 审核租户
     * @param id 租户ID
     * @param auditStatus 审核结果: 1=通过, 2=驳回
     * @param remark 审核备注
     * @param auditorId 审核人ID
     */
    void audit(Long id, Integer auditStatus, String remark, Long auditorId);

    /**
     * 企业重新提交审核（被驳回后重新申请）
     */
    void resubmitAudit(Long id);

    /**
     * 根据统一社会信用代码查询已入驻租户
     */
    SysTenant getByCreditCode(String creditCode);
}
