package com.hydro.resource.task;

import com.hydro.common.notification.NotificationChannel;
import com.hydro.common.notification.NotificationEvent;
import com.hydro.resource.entity.BizVehicleCertificate;
import com.hydro.resource.service.BizVehicleCertificateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 车辆证书到期自动检测定时任务
 * 每天 8:00 执行，扫描车辆证书的过期状态，并发送通知
 */
@Component
public class VehicleCertificateExpiryTask {

    private static final Logger log = LoggerFactory.getLogger(VehicleCertificateExpiryTask.class);

    /** 预警天数阈值 */
    private static final int WARNING_DAYS = 360;

    @Autowired
    private BizVehicleCertificateService certService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /**
     * 每天 8:00 执行车辆证书过期检测
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void checkExpiry() {
        log.info("【定时任务】开始执行车辆证书到期检测...");
        checkAndNotify();
        log.info("【定时任务】车辆证书到期检测完成");
    }

    private void checkAndNotify() {
        // 1. 刷新所有车辆证书的过期状态
        certService.refreshAllExpiryStatus();

        // 2. 查询即将过期（≤360天）的证书
        List<BizVehicleCertificate> expiringCerts = certService.expiringCerts(WARNING_DAYS);

        // 3. 按租户分组发送通知
        notifyTenantAboutCerts(expiringCerts);
    }

    private void notifyTenantAboutCerts(List<BizVehicleCertificate> certs) {
        if (certs.isEmpty()) return;

        Map<Long, List<BizVehicleCertificate>> byTenant = certs.stream()
                .collect(Collectors.groupingBy(BizVehicleCertificate::getTenantId));

        byTenant.forEach((tenantId, certList) -> {
            StringBuilder sb = new StringBuilder();
            LocalDate today = LocalDate.now();
            for (BizVehicleCertificate c : certList) {
                long days = ChronoUnit.DAYS.between(today, c.getExpireDate());
                if (days <= 0) {
                    sb.append(String.format("证书[%s-%s]已过期；", c.getCertType(), c.getCertNo()));
                } else {
                    sb.append(String.format("证书[%s-%s]将于%s到期（剩余%d天）；",
                            c.getCertType(), c.getCertNo(), c.getExpireDate(), days));
                }
            }

            String title = "【资质预警】车辆证书到期提醒";
            String content = "企业ID[" + tenantId + "]以下车辆证书需要续期：" + sb.toString();

            log.warn("【资质预警】 {}", content);

            // 发送站内通知
            NotificationEvent event = new NotificationEvent(
                    this, title, content, NotificationChannel.IN_APP);
            eventPublisher.publishEvent(event);
        });
    }
}
