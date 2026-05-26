package com.hydro.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.auth.entity.BizPersonCredential;
import com.hydro.auth.entity.SysUser;
import com.hydro.auth.mapper.BizPersonCredentialMapper;
import com.hydro.auth.mapper.SysUserMapper;
import com.hydro.auth.service.BizPersonCredentialService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class BizPersonCredentialServiceImpl extends ServiceImpl<BizPersonCredentialMapper, BizPersonCredential> implements BizPersonCredentialService {

    private static final Logger log = LoggerFactory.getLogger(BizPersonCredentialServiceImpl.class);

    @Autowired
    private SysUserMapper sysUserMapper;

    @Value("${auth.reset-password:}")
    private String configuredResetPassword;

    @Override
    public List<BizPersonCredential> getByUserId(Long userId) {
        LambdaQueryWrapper<BizPersonCredential> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizPersonCredential::getUserId, userId)
               .orderByDesc(BizPersonCredential::getCreateTime);
        return list(wrapper);
    }

    @Override
    public boolean addCredential(BizPersonCredential credential) {
        credential.setCreateTime(LocalDateTime.now());
        credential.setUpdateTime(LocalDateTime.now());
        // 检查是否即将到期
        if (credential.getExpireDate() != null) {
            long daysUntil = ChronoUnit.DAYS.between(LocalDate.now(), credential.getExpireDate());
            if (daysUntil <= 0) {
                credential.setStatus(0); // 已失效
            } else if (daysUntil <= 360) {
                credential.setStatus(2); // 即将到期
            } else {
                credential.setStatus(1); // 正常
            }
        } else {
            credential.setStatus(1);
        }
        return save(credential);
    }

    public boolean resetPassword(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        // 使用配置的默认密码，未配置时随机生成
        String defaultPassword;
        if (org.springframework.util.StringUtils.hasText(configuredResetPassword)) {
            defaultPassword = configuredResetPassword;
        } else {
            defaultPassword = UUID.randomUUID().toString().substring(0, 8);
        }
        String encoded = new BCryptPasswordEncoder().encode(defaultPassword);
        user.setPassword(encoded);
        user.setUpdateTime(LocalDateTime.now());
        return sysUserMapper.updateById(user) > 0;
    }

    @Override
    public List<BizPersonCredential> expiringCredentials(int daysWithin) {
        // 查询状态为正常或即将到期的证书，在内存中过滤即将过期的
        LambdaQueryWrapper<BizPersonCredential> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizPersonCredential::getStatus, 1, 2)
               .isNotNull(BizPersonCredential::getExpireDate)
               .orderByAsc(BizPersonCredential::getExpireDate);
        LocalDate threshold = LocalDate.now().plusDays(daysWithin);
        return list(wrapper).stream()
                .filter(c -> c.getExpireDate() != null && !c.getExpireDate().isAfter(threshold))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshAllExpiryStatus() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<BizPersonCredential> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BizPersonCredential::getStatus, 0, 1, 2)
               .isNotNull(BizPersonCredential::getExpireDate);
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
            if (!Objects.equals(cert.getStatus(), newStatus)) {
                cert.setStatus(newStatus);
                cert.setUpdateTime(LocalDateTime.now());
                updateById(cert);
                if (newStatus == 0) {
                    log.warn("【证书过期】 userId={}, certNo={} 已过期", cert.getUserId(), cert.getCertNo());
                } else if (newStatus == 2) {
                    log.warn("【证书即将过期】 userId={}, certNo={}, 剩余{}天", cert.getUserId(), cert.getCertNo(), daysUntil);
                }
            }
        });
    }
}
