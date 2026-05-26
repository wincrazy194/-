package com.hydro.iot.service;

import com.hivemq.client.mqtt.datatypes.MqttQos;
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient;
import com.hydro.iot.config.MqttBrokerConfig;
import com.hydro.iot.entity.IotDeviceCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * 通过 MQTT 下发设备指令
 * Topic: hydro/command/{deviceId}
 */
@Service
public class MqttCommandService {
    private static final Logger log = LoggerFactory.getLogger(MqttCommandService.class);
    private static final String COMMAND_TOPIC_PREFIX = "hydro/command/";

    @Autowired
    private MqttBrokerConfig mqttBrokerConfig;

    @Autowired
    private IotDeviceCommandService deviceCommandService;

    /**
     * 通过 MQTT 向设备下发指令
     *
     * @param deviceId      设备 ID
     * @param tenantId      租户 ID
     * @param commandType   指令类型（如 QUERY_LOCATION, REBOOT, PARAM_SET）
     * @param payload       指令内容（JSON）
     * @param operatorId    操作人 ID
     * @return 指令记录
     */
    public IotDeviceCommand sendMqttCommand(String deviceId, Long tenantId,
                                            String commandType, String payload, Long operatorId) {
        Mqtt3AsyncClient client = mqttBrokerConfig.getClient();
        if (client == null || !client.getState().isConnected()) {
            throw new RuntimeException("MQTT 客户端未连接，无法下发指令");
        }

        String topic = COMMAND_TOPIC_PREFIX + deviceId;
        byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);

        try {
            client.publishWith()
                    .topic(topic)
                    .qos(MqttQos.AT_LEAST_ONCE)
                    .payload(payloadBytes)
                    .send()
                    .thenRun(() -> log.info("[MQTT] Command sent to {}: {}", deviceId, payload))
                    .get(5, java.util.concurrent.TimeUnit.SECONDS);

            // 记录指令到数据库
            IotDeviceCommand command = new IotDeviceCommand();
            command.setDeviceId(deviceId);
            command.setTenantId(tenantId);
            command.setCommandType(commandType);
            command.setCommandContent(payload);
            command.setSendStatus(1); // 已发送
            command.setOperatorId(String.valueOf(operatorId));
            command.setSendTime(LocalDateTime.now());
            command.setCreateTime(LocalDateTime.now());
            command.setUpdateTime(LocalDateTime.now());
            deviceCommandService.save(command);

            return command;
        } catch (Exception e) {
            log.error("[MQTT] Failed to send command to {}: {}", deviceId, e.getMessage());
            throw new RuntimeException("指令下发失败: " + e.getMessage());
        }
    }
}
