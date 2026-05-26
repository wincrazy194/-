package com.hydro.resource.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.context.UserContext;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.entity.BizVehicle;
import com.hydro.resource.mapper.BizTankMapper;
import com.hydro.resource.mapper.BizVehicleMapper;
import com.hydro.resource.service.BizVehicleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class BizVehicleServiceImpl extends ServiceImpl<BizVehicleMapper, BizVehicle> implements BizVehicleService {

    @Autowired
    private BizTankMapper bizTankMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizVehicle registerVehicle(BizVehicle vehicle) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            throw new RuntimeException("用户未登录，无法注册车辆");
        }
        vehicle.setTenantId(user.getTenantId());
        vehicle.setStatus(1);
        vehicle.setCreateTime(LocalDateTime.now());
        vehicle.setUpdateTime(LocalDateTime.now());
        this.save(vehicle);
        return vehicle;
    }

    @Override
    public BizVehicle getById(Long id) {
        BizVehicle vehicle = baseMapper.selectById(id);
        if (vehicle == null) {
            throw new RuntimeException("车辆不存在: " + id);
        }
        return vehicle;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateVehicle(BizVehicle vehicle) {
        if (vehicle.getId() == null) {
            throw new RuntimeException("车辆ID不能为空");
        }
        BizVehicle existing = baseMapper.selectById(vehicle.getId());
        if (existing == null) {
            throw new RuntimeException("车辆不存在: " + vehicle.getId());
        }
        vehicle.setUpdateTime(LocalDateTime.now());
        return baseMapper.updateById(vehicle) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteVehicle(Long id) {
        BizVehicle existing = baseMapper.selectById(id);
        if (existing == null) {
            throw new RuntimeException("车辆不存在: " + id);
        }
        return baseMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean unbindTank(Long vehicleId) {
        BizVehicle vehicle = baseMapper.selectById(vehicleId);
        if (vehicle == null) {
            throw new RuntimeException("车辆不存在: " + vehicleId);
        }
        if (vehicle.getBindTankId() == null) {
            throw new RuntimeException("车辆未绑定储罐");
        }
        Long tankId = vehicle.getBindTankId();
        vehicle.setBindTankId(null);
        vehicle.setUpdateTime(LocalDateTime.now());
        baseMapper.updateById(vehicle);

        // 同步重置罐体状态为可用（status=0）
        BizTank tank = bizTankMapper.selectById(tankId);
        if (tank != null) {
            tank.setStatus(0);
            tank.setUpdateTime(LocalDateTime.now());
            bizTankMapper.updateById(tank);
        }
        return true;
    }
}
