package com.hydro.common.event;

import org.springframework.context.ApplicationEvent;

/**
 * 租户审核状态查询事件
 * 发布: 业务模块需要确认当前租户是否已通过审核
 * 监听: hydro-auth 的 AuditCheckListener 响应并设置结果
 */
public class TenantAuditCheckEvent extends ApplicationEvent {
    private final Long tenantId;
    private boolean approved = false;

    public TenantAuditCheckEvent(Object source, Long tenantId) {
        super(source);
        this.tenantId = tenantId;
    }

    public Long getTenantId() { return tenantId; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
}
