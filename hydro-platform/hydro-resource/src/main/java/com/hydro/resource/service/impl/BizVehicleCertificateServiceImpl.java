package com.hydro.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.resource.entity.BizVehicleCertificate;
import com.hydro.resource.mapper.BizVehicleCertificateMapper;
import com.hydro.resource.service.BizVehicleCertificateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BizVehicleCertificateServiceImpl extends ServiceImpl<BizVehicleCertificateMapper, BizVehicleCertificate> implements BizVehicleCertificateService {

    private static final Logger log = LoggerFactory.getLogger(BizVehicleCertificateServiceImpl.class);

    @Override
    public List<BizVehicleCertificate> expiringCerts(int daysWithin) {
        LambdaQueryWrapper<BizVehicleCertificate> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizVehicleCertificate::getStatus, 1, 2)
               .isNotNull(BizVehicleCertificate::getExpireDate)
               .orderByAsc(BizVehicleCertificate::getExpireDate);
        LocalDate threshold = LocalDate.now().plusDays(daysWithin);
        return list(wrapper).stream()
                .filter(c -> c.getExpireDate() != null && !c.getExpireDate().isAfter(threshold))
                .toList();
    }

    @Override
    public void refreshAllExpiryStatus() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<BizVehicleCertificate> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizVehicleCertificate::getStatus, 0, 1, 2)
               .isNotNull(BizVehicleCertificate::getExpireDate);
        list(wrapper).forEach(cert -> {
            long daysUntil = ChronoUnit.DAYS.between(today, cert.getExpireDate());
            int newStatus;
            if (daysUntil <= 0) {
                newStatus = 0; // 已失效
            } else if (daysUntil <= 360) {
                newStatus = 2; // 即将到期
            } else {
                newStatus = 1; // 正常
            }
            if (!cert.getStatus().equals(newStatus)) {
                cert.setStatus(newStatus);
                cert.setUpdateTime(LocalDateTime.now());
                updateById(cert);
                if (newStatus == 0) {
                    log.warn("【车辆证书过期】 vehicleId={}, certNo={} 已过期", cert.getVehicleId(), cert.getCertNo());
                } else if (newStatus == 2) {
                    log.warn("【车辆证书即将过期】 vehicleId={}, certNo={}, 剩余{}天", cert.getVehicleId(), cert.getCertNo(), daysUntil);
                }
            }
        });
    }
}
