package com.hydro.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.auth.entity.SysTenant;
import com.hydro.auth.mapper.SysTenantMapper;
import com.hydro.auth.service.SysTenantService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class SysTenantServiceImpl extends ServiceImpl<SysTenantMapper, SysTenant> implements SysTenantService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, Integer auditStatus, String remark, Long auditorId) {
        SysTenant tenant = getById(id);
        if (tenant == null) {
            throw new RuntimeException("查无此企业租户，ID: " + id);
        }
        if (auditStatus != SysTenant.AUDIT_APPROVED && auditStatus != SysTenant.AUDIT_REJECTED) {
            throw new RuntimeException("审核状态参数错误，仅支持 " + SysTenant.AUDIT_APPROVED + "=通过 / " + SysTenant.AUDIT_REJECTED + "=驳回");
        }
        // 仅待审核状态的企业允许审核
        if (tenant.getAuditStatus() != SysTenant.AUDIT_PENDING) {
            throw new RuntimeException("该企业当前审核状态为 [" + tenant.getAuditStatus() + "]，非待审核，不可操作");
        }

        tenant.setAuditStatus(auditStatus);
        tenant.setAuditRemark(remark);
        tenant.setAuditTime(LocalDateTime.now());
        tenant.setAuditorId(auditorId);
        // 审核通过则启用，否则停用
        tenant.setStatus(auditStatus == SysTenant.AUDIT_APPROVED ? SysTenant.STATUS_ENABLED : SysTenant.STATUS_DISABLED);
        tenant.setUpdateTime(LocalDateTime.now());
        updateById(tenant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resubmitAudit(Long id) {
        SysTenant tenant = getById(id);
        if (tenant == null) {
            throw new RuntimeException("企业信息不存在，ID: " + id);
        }
        // 仅已驳回状态的允许重新提交
        if (tenant.getAuditStatus() != SysTenant.AUDIT_REJECTED) {
            throw new RuntimeException("仅被驳回的企业可重新提交审核，当前状态: " + tenant.getAuditStatus());
        }
        tenant.setAuditStatus(SysTenant.AUDIT_PENDING);
        tenant.setAuditRemark(null);
        tenant.setUpdateTime(LocalDateTime.now());
        updateById(tenant);
    }

    @Override
    public SysTenant getByCreditCode(String creditCode) {
        return getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getCreditCode, creditCode));
    }
}
