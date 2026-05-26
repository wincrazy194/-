package com.hydro.iot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hydro.iot.entity.IotDeviceCommand;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IotDeviceCommandMapper extends BaseMapper<IotDeviceCommand> {
}
