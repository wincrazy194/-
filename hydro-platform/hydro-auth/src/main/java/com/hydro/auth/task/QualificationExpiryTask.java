package com.hydro.auth.task;

import com.hydro.auth.entity.BizPersonCredential;
import com.hydro.auth.entity.BizTenantQualification;
import com.hydro.auth.entity.SysTenant;
import com.hydro.auth.service.BizPersonCredentialService;
import com.hydro.auth.service.BizTenantQualificationService;
import com.hydro.auth.service.SysTenantService;
import com.hydro.common.notification.NotificationChannel;
import com.hydro.common.notification.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 资质到期自动检测定时任务
 * 每天 8:00 执行，扫描人员证书和企业资质的过期状态，并发送通知
 */
@Component
public class QualificationExpiryTask {

    private static final Logger log = LoggerFactory.getLogger(QualificationExpiryTask.class);

    /** 预警天数阈值 */
    private static final int WARNING_DAYS = 360;

    @Autowired
    private BizPersonCredentialService credentialService;

    @Autowired
    private BizTenantQualificationService qualificationService;

    @Autowired
    private SysTenantService tenantService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /**
     * 每天 8:00 执行资质过期检测
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void checkExpiry() {
        log.info("【定时任务】开始执行资质到期检测...");
        checkAndNotify();
        log.info("【定时任务】资质到期检测完成");
    }

    private void checkAndNotify() {
        // 1. 刷新所有证书/资质的过期状态
        credentialService.refreshAllExpiryStatus();
        qualificationService.refreshAllExpiryStatus();

        // 2. 查询即将过期（≤360天）的证书和资质
        var expiringCerts = credentialService.expiringCredentials(WARNING_DAYS);
        var expiringQuals = qualificationService.expiringQualifications(WARNING_DAYS);

        // 3. 按租户分组发送通知
        notifyTenantAboutCerts(expiringCerts);
        notifyTenantAboutQualifications(expiringQuals);
    }

    private void notifyTenantAboutCerts(java.util.List<BizPersonCredential> certs) {
        // 按租户分组
        Map<Long, java.util.List<BizPersonCredential>> byTenant = certs.stream()
                .collect(Collectors.groupingBy(BizPersonCredential::getTenantId));

        byTenant.forEach((tenantId, certList) -> {
            SysTenant tenant = tenantService.getById(tenantId);
            if (tenant == null) return;

            StringBuilder sb = new StringBuilder();
            for (BizPersonCredential c : certList) {
                long days = ChronoUnit.DAYS.between(java.time.LocalDate.now(), c.getExpireDate());
                if (days <= 0) {
                    sb.append(String.format("证书[%s]已过期；", c.getCertNo()));
                } else {
                    sb.append(String.format("证书[%s]将于%s到期（剩余%d天）；",
                            c.getCertNo(), c.getExpireDate(), days));
                }
            }

            String title = "【资质预警】人员证书到期提醒";
            String content = "企业「" + tenant.getName() + "」以下人员证书需要续期：" + sb.toString();

            log.warn("【资质预警】 {}", content);

            // 发送站内通知
            NotificationEvent event = new NotificationEvent(
                    this, title, content, NotificationChannel.IN_APP);
            eventPublisher.publishEvent(event);

            // 如果有联系人手机，同时发送短信
            if (tenant.getContactPhone() != null && !tenant.getContactPhone().isEmpty()) {
                NotificationEvent smsEvent = new NotificationEvent(
                        this, title, content, NotificationChannel.SMS);
                smsEvent.setPhone(tenant.getContactPhone());
                eventPublisher.publishEvent(smsEvent);
            }
        });
    }

    private void notifyTenantAboutQualifications(java.util.List<BizTenantQualification> quals) {
        Map<Long, java.util.List<BizTenantQualification>> byTenant = quals.stream()
                .collect(Collectors.groupingBy(BizTenantQualification::getTenantId));

        byTenant.forEach((tenantId, qualList) -> {
            SysTenant tenant = tenantService.getById(tenantId);
            if (tenant == null) return;

            StringBuilder sb = new StringBuilder();
            for (BizTenantQualification q : qualList) {
                long days = ChronoUnit.DAYS.between(java.time.LocalDate.now(), q.getExpireDate());
                if (days <= 0) {
                    sb.append(String.format("资质[%s]已过期；", q.getCertType()));
                } else {
                    sb.append(String.format("资质[%s]将于%s到期（剩余%d天）；",
                            q.getCertType(), q.getExpireDate(), days));
                }
            }

            String title = "【资质预警】企业资质到期提醒";
            String content = "企业「" + tenant.getName() + "」以下资质需要续期：" + sb.toString();

            log.warn("【资质预警】 {}", content);

            NotificationEvent event = new NotificationEvent(
                    this, title, content, NotificationChannel.IN_APP);
            eventPublisher.publishEvent(event);

            if (tenant.getContactPhone() != null && !tenant.getContactPhone().isEmpty()) {
                NotificationEvent smsEvent = new NotificationEvent(
                        this, title, content, NotificationChannel.SMS);
                smsEvent.setPhone(tenant.getContactPhone());
                eventPublisher.publishEvent(smsEvent);
            }
        });
    }
}
