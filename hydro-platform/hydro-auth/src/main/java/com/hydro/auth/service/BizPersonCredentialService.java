package com.hydro.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.auth.entity.BizPersonCredential;

import java.util.List;

public interface BizPersonCredentialService extends IService<BizPersonCredential> {
    List<BizPersonCredential> getByUserId(Long userId);
    boolean addCredential(BizPersonCredential credential);
    boolean resetPassword(Long userId);

    /**
     * 查询即将过期的证书（≤360天）或已过期的
     * @param daysWithin 天数阈值
     */
    List<BizPersonCredential> expiringCredentials(int daysWithin);

    /**
     * 批量刷新证书过期状态
     */
    void refreshAllExpiryStatus();
}
