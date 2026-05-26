package com.hydro.resource.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.resource.entity.BizTankSensor;

import java.util.List;

public interface BizTankSensorService extends IService<BizTankSensor> {
    List<BizTankSensor> getByTankId(Long tankId);
    boolean bindSensor(Long tankId, Long tenantId, String sensorId, String sensorType);
    boolean unbindSensor(Long tankId, String sensorId);
}
