package com.hydro.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.auth.entity.BizTenantQualification;
import com.hydro.auth.entity.SysTenant;
import com.hydro.auth.service.BizTenantQualificationService;
import com.hydro.auth.service.SysTenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Tag(name = "企业/租户管理 API", description = "租户 CRUD 与状态管理")
@RestController
@RequestMapping("/api/tenant")
public class SysTenantController {

    @Autowired
    private SysTenantService tenantService;
    @Autowired
    private BizTenantQualificationService qualificationService;

    @Operation(summary = "查询租户列表（分页，仅平台运营官）")
    @GetMapping("/list")
    public Result<Page<SysTenant>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅平台运营官可操作");
        }
        return Result.success(tenantService.page(new Page<>(page, size)));
    }

    @Operation(summary = "根据ID查询租户详情（需登录）")
    @GetMapping("/detail")
    public Result<SysTenant> detail(@RequestParam Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：普通用户只能查看本企业详情，平台运营官可查看所有
        if (!"PLATFORM".equals(user.getEnterpriseType()) && !Objects.equals(id, user.getTenantId())) {
            return Result.error(403, "无权查看其他企业详情");
        }
        return Result.success(tenantService.getById(id));
    }

    @Operation(summary = "新增租户（平台运营官手动添加）")
    @PostMapping("/add")
    public Result<Void> add(@RequestBody SysTenant tenant) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "仅平台运营官可手动添加租户");
        }
        // 安全校验：仅允许提交指定字段，防止 Mass Assignment 攻击
        tenant.setId(null);
        tenant.setStatus(SysTenant.STATUS_DISABLED);
        tenant.setAuditStatus(SysTenant.AUDIT_PENDING);
        tenant.setCreateTime(LocalDateTime.now());
        tenant.setUpdateTime(LocalDateTime.now());
        tenant.setCreditCode(tenant.getCreditCode());
        // 查重：统一社会信用代码不能重复
        if (tenant.getCreditCode() != null && !tenant.getCreditCode().isEmpty()) {
            long count = tenantService.count(new LambdaQueryWrapper<SysTenant>()
                    .eq(SysTenant::getCreditCode, tenant.getCreditCode()));
            if (count > 0) {
                return Result.error(400, "该企业统一社会信用代码已存在，请勿重复入驻");
            }
        }
        tenantService.save(tenant);
        return Result.success(null);
    }

    @Operation(summary = "更新租户信息")
    @PostMapping("/update")
    public Result<Void> update(@RequestBody SysTenant tenant) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (tenant.getId() == null) {
            return Result.error(400, "租户ID不能为空");
        }
        // 租户隔离：仅能编辑本企业
        SysTenant existing = tenantService.getById(tenant.getId());
        if (existing == null) {
            return Result.error(404, "租户不存在");
        }
        if (!Objects.equals(existing.getId(), user.getTenantId())) {
            return Result.error(403, "无权编辑其他企业信息");
        }
        tenant.setUpdateTime(LocalDateTime.now());
        tenantService.updateById(tenant);
        return Result.success(null);
    }

    @Operation(summary = "企业重新提交审核（被驳回后修改资料可再次提交）")
    @PostMapping("/resubmit-audit")
    public Result<Void> resubmitAudit() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        SysTenant tenant = tenantService.getById(user.getTenantId());
        if (tenant == null) {
            return Result.error(404, "企业信息不存在");
        }
        if (tenant.getAuditStatus() == SysTenant.AUDIT_APPROVED) {
            return Result.error(400, "企业已通过审核，无需重复提交");
        }
        tenantService.resubmitAudit(tenant.getId());
        return Result.success(null);
    }

    @Operation(summary = "停用/启用租户")
    @PostMapping("/status")
    public Result<Void> changeStatus(@RequestParam Long id, @RequestParam Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅平台运营官可操作");
        }
        SysTenant tenant = new SysTenant();
        tenant.setId(id);
        tenant.setStatus(status);
        tenant.setUpdateTime(LocalDateTime.now());
        tenantService.updateById(tenant);
        return Result.success(null);
    }

    @Operation(summary = "删除租户（逻辑删除）")
    @PostMapping("/delete")
    public Result<Void> delete(@RequestParam Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅平台运营官可操作");
        }
        tenantService.removeById(id);
        return Result.success(null);
    }

    @Operation(summary = "查询待审核租户列表（分页，仅平台运营官）")
    @GetMapping("/pending-audit")
    public Result<Page<SysTenant>> listPendingAudit(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅平台运营官可操作");
        }
        return Result.success(tenantService.page(new Page<>(page, size),
                new LambdaQueryWrapper<SysTenant>()
                        .eq(SysTenant::getAuditStatus, 0)
                        .orderByDesc(SysTenant::getCreateTime)
        ));
    }
    @Operation(summary = "审核租户（通过/驳回） — 仅平台运营官可操作")
    @PostMapping("/audit")
    public Result<Void> audit(@RequestParam Long id,
                              @RequestParam Integer auditStatus,
                              @RequestParam(required = false) String remark) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (!"PLATFORM".equals(user.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅平台运营官可审核企业");
        }
        tenantService.audit(id, auditStatus, remark, user.getUserId());
        return Result.success(null);
    }

    @Operation(summary = "上传并关联企业资质文件")
    @PostMapping("/{tenantId}/qualification")
    public Result<BizTenantQualification> addQualification(@PathVariable Long tenantId,
                                                            @RequestBody BizTenantQualification qualification) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：仅能为本企业添加资质
        if (!Objects.equals(tenantId, user.getTenantId())) {
            return Result.error(403, "无权为其他企业添加资质");
        }
        qualification.setTenantId(tenantId);
        qualificationService.addQualification(qualification);
        return Result.success(qualification);
    }

    @Operation(summary = "查看企业资质列表及有效期")
    @GetMapping("/{tenantId}/qualifications")
    public Result<List<BizTenantQualification>> getQualifications(@PathVariable Long tenantId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：仅能查看本企业资质
        if (!Objects.equals(tenantId, user.getTenantId())) {
            return Result.error(403, "无权查看其他企业资质");
        }
        return Result.success(qualificationService.getByTenantId(tenantId));
    }

    @Operation(summary = "删除资质文件")
    @DeleteMapping("/qualification/{id}")
    public Result<Void> deleteQualification(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：仅能删除本企业资质
        BizTenantQualification existing = qualificationService.getById(id);
        if (existing == null) {
            return Result.error(404, "资质不存在");
        }
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业资质");
        }
        qualificationService.removeById(id);
        return Result.success(null);
    }
}
