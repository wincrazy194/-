package com.hydro.app;

import com.hydro.auth.entity.BizPersonCredential;
import com.hydro.auth.entity.BizTenantQualification;
import com.hydro.auth.service.BizPersonCredentialService;
import com.hydro.auth.service.BizTenantQualificationService;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.resource.entity.BizVehicleCertificate;
import com.hydro.resource.service.BizVehicleCertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 证书到期预警聚合 API
 */
@Tag(name = "证书到期预警", description = "聚合查询人员证书、车辆证书、企业资质的到期预警信息")
@RestController
@RequestMapping("/api/warning/certificate")
public class CertificateWarningController {

    @Autowired(required = false)
    private BizPersonCredentialService credentialService;

    @Autowired(required = false)
    private BizTenantQualificationService qualificationService;

    @Autowired(required = false)
    private BizVehicleCertificateService vehicleCertService;

    @Operation(summary = "获取所有到期预警（聚合）")
    @GetMapping("/all")
    public Result<Map<String, Object>> getAllWarnings(
            @RequestParam(defaultValue = "360") int daysWithin) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        Long tenantId = user.getTenantId();
        Map<String, Object> result = new LinkedHashMap<>();

        // 1. 人员证书
        List<Map<String, Object>> personCerts = new ArrayList<>();
        if (credentialService != null) {
            credentialService.expiringCredentials(daysWithin).stream()
                    .filter(c -> c.getTenantId().equals(tenantId))
                    .forEach(c -> personCerts.add(toWarningItem("PERSON", c)));
        }
        result.put("personCredentials", personCerts);

        // 2. 企业资质
        List<Map<String, Object>> qualifications = new ArrayList<>();
        if (qualificationService != null) {
            qualificationService.expiringQualifications(daysWithin).stream()
                    .filter(q -> q.getTenantId().equals(tenantId))
                    .forEach(q -> qualifications.add(toQualWarningItem(q)));
        }
        result.put("tenantQualifications", qualifications);

        // 3. 车辆证书
        List<Map<String, Object>> vehicleCerts = new ArrayList<>();
        if (vehicleCertService != null) {
            vehicleCertService.expiringCerts(daysWithin).stream()
                    .filter(c -> c.getTenantId().equals(tenantId))
                    .forEach(c -> vehicleCerts.add(toVehicleWarningItem(c)));
        }
        result.put("vehicleCertificates", vehicleCerts);

        // 统计
        result.put("totalExpired", personCerts.size() + qualifications.size() + vehicleCerts.size());
        result.put("personCount", personCerts.size());
        result.put("qualificationCount", qualifications.size());
        result.put("vehicleCount", vehicleCerts.size());

        return Result.success(result);
    }

    @Operation(summary = "获取即将过期的预警（≤指定天数）")
    @GetMapping("/expiring")
    public Result<List<Map<String, Object>>> getExpiringWarnings(
            @RequestParam(defaultValue = "30") int daysWithin) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        Long tenantId = user.getTenantId();
        List<Map<String, Object>> all = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(daysWithin);

        // 人员证书
        if (credentialService != null) {
            credentialService.expiringCredentials(daysWithin).stream()
                    .filter(c -> c.getTenantId().equals(tenantId))
                    .filter(c -> c.getExpireDate() != null && !c.getExpireDate().isAfter(threshold))
                    .forEach(c -> all.add(toWarningItem("PERSON", c)));
        }

        // 企业资质
        if (qualificationService != null) {
            qualificationService.expiringQualifications(daysWithin).stream()
                    .filter(q -> q.getTenantId().equals(tenantId))
                    .filter(q -> q.getExpireDate() != null && !q.getExpireDate().isAfter(threshold))
                    .forEach(q -> all.add(toQualWarningItem(q)));
        }

        // 车辆证书
        if (vehicleCertService != null) {
            vehicleCertService.expiringCerts(daysWithin).stream()
                    .filter(c -> c.getTenantId().equals(tenantId))
                    .filter(c -> c.getExpireDate() != null && !c.getExpireDate().isAfter(threshold))
                    .forEach(c -> all.add(toVehicleWarningItem(c)));
        }

        // 按剩余天数升序排列
        all.sort((a, b) -> Integer.compare(
                (Integer) a.get("daysLeft"), (Integer) b.get("daysLeft")));

        return Result.success(all);
    }

    @Operation(summary = "手动触发全量状态刷新")
    @PostMapping("/refresh")
    public Result<String> refreshAll() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        if (credentialService != null) credentialService.refreshAllExpiryStatus();
        if (qualificationService != null) qualificationService.refreshAllExpiryStatus();
        if (vehicleCertService != null) vehicleCertService.refreshAllExpiryStatus();

        return Result.success("已刷新所有证书/资质的到期状态");
    }

    private Map<String, Object> toWarningItem(String sourceType, BizPersonCredential cert) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("sourceType", sourceType);
        item.put("id", cert.getId());
        item.put("certType", cert.getCertType());
        item.put("certNo", cert.getCertNo());
        item.put("certUrl", cert.getCertUrl());
        item.put("expireDate", cert.getExpireDate());
        item.put("status", cert.getStatus());
        LocalDate today = LocalDate.now();
        long daysLeft = cert.getExpireDate() != null
                ? ChronoUnit.DAYS.between(today, cert.getExpireDate()) : -1;
        item.put("daysLeft", (int) daysLeft);
        item.put("expiring", daysLeft <= 30);
        item.put("expired", daysLeft <= 0);
        item.put("subjectName", "人员ID:" + cert.getUserId());
        return item;
    }

    private Map<String, Object> toQualWarningItem(BizTenantQualification qual) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("sourceType", "QUALIFICATION");
        item.put("id", qual.getId());
        item.put("certType", qual.getCertType());
        item.put("certNo", "");
        item.put("certUrl", qual.getCertUrl());
        item.put("expireDate", qual.getExpireDate());
        item.put("status", qual.getStatus());
        LocalDate today = LocalDate.now();
        long daysLeft = qual.getExpireDate() != null
                ? ChronoUnit.DAYS.between(today, qual.getExpireDate()) : -1;
        item.put("daysLeft", (int) daysLeft);
        item.put("expiring", daysLeft <= 30);
        item.put("expired", daysLeft <= 0);
        item.put("subjectName", "企业资质:" + qual.getCertType());
        return item;
    }

    private Map<String, Object> toVehicleWarningItem(BizVehicleCertificate cert) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("sourceType", "VEHICLE");
        item.put("id", cert.getId());
        item.put("certType", cert.getCertType());
        item.put("certNo", cert.getCertNo());
        item.put("certUrl", cert.getCertUrl());
        item.put("vehicleId", cert.getVehicleId());
        item.put("expireDate", cert.getExpireDate());
        item.put("status", cert.getStatus());
        LocalDate today = LocalDate.now();
        long daysLeft = cert.getExpireDate() != null
                ? ChronoUnit.DAYS.between(today, cert.getExpireDate()) : -1;
        item.put("daysLeft", (int) daysLeft);
        item.put("expiring", daysLeft <= 30);
        item.put("expired", daysLeft <= 0);
        item.put("subjectName", "车辆ID:" + cert.getVehicleId());
        return item;
    }
}
