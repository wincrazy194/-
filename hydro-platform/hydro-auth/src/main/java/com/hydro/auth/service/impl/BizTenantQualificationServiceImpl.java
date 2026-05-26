package com.hydro.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.auth.entity.BizTenantQualification;
import com.hydro.auth.mapper.BizTenantQualificationMapper;
import com.hydro.auth.service.BizTenantQualificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Service
public class BizTenantQualificationServiceImpl extends ServiceImpl<BizTenantQualificationMapper, BizTenantQualification> implements BizTenantQualificationService {

    private static final Logger log = LoggerFactory.getLogger(BizTenantQualificationServiceImpl.class);

    @Override
    public List<BizTenantQualification> getByTenantId(Long tenantId) {
        LambdaQueryWrapper<BizTenantQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTenantQualification::getTenantId, tenantId)
               .orderByDesc(BizTenantQualification::getCreateTime);
        return list(wrapper);
    }

    @Override
    public boolean addQualification(BizTenantQualification qualification) {
        qualification.setCreateTime(LocalDateTime.now());
        qualification.setUpdateTime(LocalDateTime.now());
        // 检查是否即将到期
        if (qualification.getExpireDate() != null) {
            long daysUntil = ChronoUnit.DAYS.between(LocalDate.now(), qualification.getExpireDate());
            if (daysUntil <= 0) {
                qualification.setStatus(0); // 已失效
            } else if (daysUntil <= 360) {
                qualification.setStatus(2); // 即将到期
            } else {
                qualification.setStatus(1); // 正常
            }
        } else {
            qualification.setStatus(1);
        }
        return save(qualification);
    }

    @Override
    public List<BizTenantQualification> expiringQualifications(int daysWithin) {
        LambdaQueryWrapper<BizTenantQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizTenantQualification::getStatus, 1, 2)
               .isNotNull(BizTenantQualification::getExpireDate)
               .orderByAsc(BizTenantQualification::getExpireDate);
        LocalDate threshold = LocalDate.now().plusDays(daysWithin);
        return list(wrapper).stream()
                .filter(q -> q.getExpireDate() != null && !q.getExpireDate().isAfter(threshold))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshAllExpiryStatus() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<BizTenantQualification> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizTenantQualification::getStatus, 0, 1, 2)
               .isNotNull(BizTenantQualification::getExpireDate);
        list(wrapper).forEach(qual -> {
            long daysUntil = ChronoUnit.DAYS.between(today, qual.getExpireDate());
            int newStatus;
            if (daysUntil <= 0) {
                newStatus = 0; // 已失效
            } else if (daysUntil <= 360) {
                newStatus = 2; // 即将到期
            } else {
                newStatus = 1; // 正常
            }
            if (!Objects.equals(qual.getStatus(), newStatus)) {
                qual.setStatus(newStatus);
                qual.setUpdateTime(LocalDateTime.now());
                updateById(qual);
                if (newStatus == 0) {
                    log.warn("【企业资质过期】 tenantId={}, type={} 已过期", qual.getTenantId(), qual.getCertType());
                } else if (newStatus == 2) {
                    log.warn("【企业资质即将过期】 tenantId={}, type={}, 剩余{}天", qual.getTenantId(), qual.getCertType(), daysUntil);
                }
            }
        });
    }
}
