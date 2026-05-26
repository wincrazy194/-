package com.hydro.resource.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.entity.BizVehicle;
import com.hydro.resource.mapper.BizTankMapper;
import com.hydro.resource.mapper.BizVehicleMapper;
import com.hydro.resource.service.BizTankService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class BizTankServiceImpl extends ServiceImpl<BizTankMapper, BizTank> implements BizTankService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BizTankServiceImpl.class);

    @Autowired
    private BizVehicleMapper bizVehicleMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bindTankToVehicle(Long tankId, Long vehicleId) {
        BizTank tank = this.getById(tankId);
        if (tank == null) {
            throw new RuntimeException("操作受阻：查无此储罐设备");
        }

        BizVehicle vehicle = bizVehicleMapper.selectById(vehicleId);
        if (vehicle == null) {
            throw new RuntimeException("操作受阻：查无此运输车辆");
        }

        // 如果车辆已绑定其他罐体，先解绑旧罐体并重置其状态
        if (vehicle.getBindTankId() != null) {
            BizTank oldTank = this.getById(vehicle.getBindTankId());
            if (oldTank != null) {
                oldTank.setStatus(0);
                oldTank.setUpdateTime(LocalDateTime.now());
                this.updateById(oldTank);
            }
        }

        // 同时更新两端：储罐状态 + 车辆绑定关系
        tank.setStatus(1);
        tank.setUpdateTime(LocalDateTime.now());
        this.updateById(tank);

        vehicle.setBindTankId(tankId);
        vehicle.setUpdateTime(LocalDateTime.now());
        bizVehicleMapper.updateById(vehicle);

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSensorData(Long tankId, java.math.BigDecimal pressure, java.math.BigDecimal temperature,
                                 java.math.BigDecimal liquidLevel, java.math.BigDecimal bogRate,
                                 java.math.BigDecimal h2Concentration, Integer sensorStatus) {
        BizTank tank = this.getById(tankId);
        if (tank == null) {
            log.warn("传感器数据上报的储罐不存在: tankId={}", tankId);
            return;
        }
        tank.setCurrentPressure(pressure);
        tank.setCurrentTemperature(temperature);
        tank.setCurrentLiquidLevel(liquidLevel);
        tank.setBogRate(bogRate);
        tank.setH2Concentration(h2Concentration);
        tank.setSensorStatus(sensorStatus);
        tank.setUpdateTime(LocalDateTime.now());
        this.updateById(tank);
    }
}
