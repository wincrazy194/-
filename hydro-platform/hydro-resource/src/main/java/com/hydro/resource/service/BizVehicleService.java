package com.hydro.resource.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.resource.entity.BizVehicle;

public interface BizVehicleService extends IService<BizVehicle> {
    BizVehicle registerVehicle(BizVehicle vehicle);
    BizVehicle getById(Long id);
    boolean updateVehicle(BizVehicle vehicle);
    boolean deleteVehicle(Long id);
    boolean unbindTank(Long vehicleId);
}
