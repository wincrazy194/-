package com.hydro.iot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.iot.entity.IotDeviceCommand;

import java.util.List;

public interface IotDeviceCommandService extends IService<IotDeviceCommand> {

    /**
     * 下发远程指令到设备
     * @return 指令记录
     */
    IotDeviceCommand sendCommand(String deviceId, Long tenantId, String commandType, String commandContent, Long operatorId);

    /**
     * 更新指令执行结果
     */
    void updateCommandResponse(Long commandId, Integer sendStatus, String responseContent);

    /**
     * 查询设备的指令历史
     */
    List<IotDeviceCommand> getCommandHistory(String deviceId, Long tenantId);
}
