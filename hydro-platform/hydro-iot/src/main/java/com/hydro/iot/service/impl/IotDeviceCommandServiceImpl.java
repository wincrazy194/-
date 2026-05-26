package com.hydro.iot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hivemq.client.mqtt.datatypes.MqttQos;
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient;
import com.hydro.iot.entity.IotDeviceCommand;
import com.hydro.iot.entity.IotDeviceSession;
import com.hydro.iot.mapper.IotDeviceCommandMapper;
import com.hydro.iot.service.ChannelRegistry;
import com.hydro.iot.service.IotDeviceCommandService;
import com.hydro.iot.service.IotDeviceSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class IotDeviceCommandServiceImpl extends ServiceImpl<IotDeviceCommandMapper, IotDeviceCommand> implements IotDeviceCommandService {

    private static final Logger log = LoggerFactory.getLogger(IotDeviceCommandServiceImpl.class);

    @Autowired
    private IotDeviceSessionService sessionService;

    @Autowired(required = false)
    private Mqtt3AsyncClient mqttClient;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public IotDeviceCommand sendCommand(String deviceId, Long tenantId, String commandType, String commandContent, Long operatorId) {
        // 1. 校验设备是否在线
        LambdaQueryWrapper<IotDeviceSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IotDeviceSession::getDeviceId, deviceId)
               .eq(IotDeviceSession::getOnlineStatus, 1);
        IotDeviceSession session = sessionService.getOne(wrapper);
        if (session == null) {
            throw new RuntimeException("设备离线，无法下发指令: " + deviceId);
        }

        // 2. 创建指令记录
        LocalDateTime now = LocalDateTime.now();
        IotDeviceCommand command = new IotDeviceCommand();
        command.setDeviceId(deviceId);
        command.setTenantId(tenantId);
        command.setCommandType(commandType);
        command.setCommandContent(commandContent);
        command.setSendStatus(0);
        command.setOperatorId(String.valueOf(operatorId));
        command.setSendTime(now);
        command.setCreateTime(now);
        command.setUpdateTime(now);
        this.save(command);

        // 3. 实际下发指令：优先 JT808 Netty，备选 MQTT
        boolean sent = false;
        String sentVia = "";

        ChannelRegistry registry = ChannelRegistry.getInstance();
        if (registry != null) {
            byte[] payload = commandContent.getBytes(StandardCharsets.UTF_8);
            // 0x8300 = JT808 文本信息下发指令
            sent = registry.dispatchCommand(deviceId, 0x8300, payload);
            if (sent) sentVia = "JT808/Netty";
        }

        if (!sent && mqttClient != null && mqttClient.getState().isConnected()) {
            try {
                String topic = "hydro/command/" + deviceId;
                mqttClient.publishWith()
                        .topic(topic)
                        .qos(MqttQos.AT_LEAST_ONCE)
                        .payload(commandContent.getBytes(StandardCharsets.UTF_8))
                        .send()
                        .thenRun(() -> log.info("[MQTT] Command sent to {}: {}", deviceId, commandContent));
                sent = true;
                sentVia = "MQTT";
            } catch (Exception mqttEx) {
                log.warn("[指令下发] MQTT也失败: {}", mqttEx.getMessage());
            }
        }

        // 4. 更新发送状态
        command.setSendStatus(sent ? 1 : 2);
        this.updateById(command);

        log.info("[指令下发] device={}, cmd={}, via={}, result={}", deviceId, commandType, sentVia, sent ? "OK" : "FAIL");
        return command;
    }

    @Override
    public void updateCommandResponse(Long commandId, Integer sendStatus, String responseContent) {
        IotDeviceCommand command = this.getById(commandId);
        if (command != null) {
            command.setSendStatus(sendStatus);
            command.setResponseContent(responseContent);
            command.setResponseTime(LocalDateTime.now());
            command.setUpdateTime(LocalDateTime.now());
            this.updateById(command);
        }
    }

    @Override
    public List<IotDeviceCommand> getCommandHistory(String deviceId, Long tenantId) {
        LambdaQueryWrapper<IotDeviceCommand> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IotDeviceCommand::getDeviceId, deviceId)
               .eq(IotDeviceCommand::getTenantId, tenantId)
               .orderByDesc(IotDeviceCommand::getCreateTime);
        return this.list(wrapper);
    }
}
