package com.hydro.auth.listener;

import com.hydro.auth.entity.SysTenant;
import com.hydro.auth.service.SysTenantService;
import com.hydro.common.event.TenantAuditCheckEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 租户审核状态事件监听器
 * 响应其他模块发出的审核状态查询
 */
@Component
public class AuditCheckListener {

    private final SysTenantService tenantService;

    public AuditCheckListener(SysTenantService tenantService) {
        this.tenantService = tenantService;
    }

    @EventListener
    public void onTenantAuditCheck(TenantAuditCheckEvent event) {
        SysTenant tenant = tenantService.getById(event.getTenantId());
        event.setApproved(tenant != null && Integer.valueOf(1).equals(tenant.getAuditStatus()));
    }
}
