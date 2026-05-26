package com.hydro.resource.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.resource.entity.BizVehicleCertificate;

import java.util.List;

public interface BizVehicleCertificateService extends IService<BizVehicleCertificate> {

    /**
     * 查询即将过期的车辆证书（≤360天）或已过期的
     */
    List<BizVehicleCertificate> expiringCerts(int daysWithin);

    /**
     * 批量刷新车辆证书过期状态
     */
    void refreshAllExpiryStatus();
}
