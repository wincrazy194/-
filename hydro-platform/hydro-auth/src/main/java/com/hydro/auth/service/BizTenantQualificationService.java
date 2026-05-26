package com.hydro.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.auth.entity.BizTenantQualification;

import java.util.List;

public interface BizTenantQualificationService extends IService<BizTenantQualification> {
    List<BizTenantQualification> getByTenantId(Long tenantId);
    boolean addQualification(BizTenantQualification qualification);

    /**
     * 查询即将过期的企业资质（≤360天）或已过期的
     */
    List<BizTenantQualification> expiringQualifications(int daysWithin);

    /**
     * 批量刷新资质过期状态
     */
    void refreshAllExpiryStatus();
}
