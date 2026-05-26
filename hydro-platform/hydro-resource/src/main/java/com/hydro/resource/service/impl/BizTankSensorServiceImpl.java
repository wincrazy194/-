package com.hydro.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.entity.BizTankSensor;
import com.hydro.resource.mapper.BizTankSensorMapper;
import com.hydro.resource.service.BizTankSensorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BizTankSensorServiceImpl extends ServiceImpl<BizTankSensorMapper, BizTankSensor> implements BizTankSensorService {

    @Override
    public List<BizTankSensor> getByTankId(Long tankId) {
        LambdaQueryWrapper<BizTankSensor> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTankSensor::getTankId, tankId);
        return list(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bindSensor(Long tankId, Long tenantId, String sensorId, String sensorType) {
        LambdaQueryWrapper<BizTankSensor> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTankSensor::getTankId, tankId)
               .eq(BizTankSensor::getSensorId, sensorId);
        if (count(wrapper) > 0) {
            throw new RuntimeException("该传感器已绑定到此储罐");
        }
        BizTankSensor sensor = new BizTankSensor();
        sensor.setTankId(tankId);
        sensor.setTenantId(tenantId);
        sensor.setSensorId(sensorId);
        sensor.setSensorType(sensorType);
        sensor.setStatus(1);
        sensor.setCreateTime(LocalDateTime.now());
        return save(sensor);
    }

    @Override
    public boolean unbindSensor(Long tankId, String sensorId) {
        LambdaQueryWrapper<BizTankSensor> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTankSensor::getTankId, tankId)
               .eq(BizTankSensor::getSensorId, sensorId);
        return remove(wrapper);
    }
}
