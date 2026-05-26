package com.hydro.iot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.iot.entity.IotDeviceSession;
import com.hydro.iot.mapper.IotDeviceSessionMapper;
import com.hydro.iot.service.IotDeviceSessionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IotDeviceSessionServiceImpl extends ServiceImpl<IotDeviceSessionMapper, IotDeviceSession> implements IotDeviceSessionService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deviceOnline(String deviceId, Long tenantId, String deviceType, String channelInfo) {
        LambdaQueryWrapper<IotDeviceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IotDeviceSession::getDeviceId, deviceId);
        IotDeviceSession session = this.getOne(wrapper);

        LocalDateTime now = LocalDateTime.now();
        if (session == null) {
            session = new IotDeviceSession();
            session.setDeviceId(deviceId);
            session.setTenantId(tenantId);
            session.setDeviceType(deviceType);
            session.setConnectTime(now);
            session.setOnlineStatus(1);
            session.setLastHeartbeat(now);
            session.setChannelInfo(channelInfo);
            session.setCreateTime(now);
            session.setUpdateTime(now);
            this.save(session);
        } else {
            session.setOnlineStatus(1);
            session.setLastHeartbeat(now);
            session.setChannelInfo(channelInfo);
            session.setUpdateTime(now);
            this.updateById(session);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deviceOffline(String deviceId) {
        LambdaQueryWrapper<IotDeviceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IotDeviceSession::getDeviceId, deviceId);
        IotDeviceSession session = this.getOne(wrapper);
        if (session != null) {
            session.setOnlineStatus(0);
            session.setDisconnectTime(LocalDateTime.now());
            session.setUpdateTime(LocalDateTime.now());
            this.updateById(session);
        }
    }

    @Override
    public void heartbeat(String deviceId) {
        LambdaQueryWrapper<IotDeviceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IotDeviceSession::getDeviceId, deviceId);
        IotDeviceSession session = this.getOne(wrapper);
        if (session != null) {
            session.setLastHeartbeat(LocalDateTime.now());
            session.setOnlineStatus(1);
            session.setUpdateTime(LocalDateTime.now());
            this.updateById(session);
        }
    }

    @Override
    public List<IotDeviceSession> getDeviceOnlineStatus(Long tenantId, Integer onlineStatus) {
        LambdaQueryWrapper<IotDeviceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IotDeviceSession::getTenantId, tenantId)
               .eq(onlineStatus != null, IotDeviceSession::getOnlineStatus, onlineStatus)
               .orderByDesc(IotDeviceSession::getLastHeartbeat);
        return this.list(wrapper);
    }
}
