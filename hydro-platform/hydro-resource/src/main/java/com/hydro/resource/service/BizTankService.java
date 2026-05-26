package com.hydro.resource.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.resource.entity.BizTank;

public interface BizTankService extends IService<BizTank> {
    boolean bindTankToVehicle(Long tankId, Long vehicleId);
    void updateSensorData(Long tankId, java.math.BigDecimal pressure, java.math.BigDecimal temperature,
                          java.math.BigDecimal liquidLevel, java.math.BigDecimal bogRate,
                          java.math.BigDecimal h2Concentration, Integer sensorStatus);
}
