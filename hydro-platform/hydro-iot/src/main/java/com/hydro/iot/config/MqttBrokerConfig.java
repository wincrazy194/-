package com.hydro.iot.config;

import com.hivemq.client.mqtt.MqttClient;
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient;
import com.hivemq.client.mqtt.datatypes.MqttQos;
import io.moquette.broker.Server;
import io.moquette.broker.config.IConfig;
import io.moquette.broker.config.MemoryConfig;
import com.hydro.iot.handler.MqttMessageHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Properties;

/**
 * 嵌入式 MQTT Broker + 内部客户端
 *
 * 架构说明：
 * 1. Moquette 嵌入式 Broker 随 Spring Boot 启动（默认端口 1883）
 * 2. HiveMQ MQTT Client 连接到本地 Broker，订阅设备 Topic
 * 3. 收到消息后通过 Spring Event 总线桥接到现有数据处理流程
 */
@Component
public class MqttBrokerConfig {
    private static final Logger log = LoggerFactory.getLogger(MqttBrokerConfig.class);

    @Value("${hydro.mqtt.enabled:true}")
    private boolean enabled;

    @Value("${hydro.mqtt.broker-port:1883}")
    private int brokerPort;

    @Value("${hydro.mqtt.client-id:hydro-platform}")
    private String clientId;

    private Server mqttBroker;
    private Mqtt3AsyncClient mqttClient;

    @Autowired(required = false)
    private MqttMessageHandler mqttMessageHandler;

    @PostConstruct
    public void start() {
        if (!enabled) {
            log.info("MQTT Broker is disabled by config (hydro.mqtt.enabled=false)");
            return;
        }
        try {
            startEmbeddedBroker();
            connectInternalClient();
            log.info("MQTT integration started successfully (broker port: {})", brokerPort);
        } catch (Exception e) {
            log.warn("MQTT Broker failed to start (will use JT808 only): {}", e.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        try {
            if (mqttClient != null && mqttClient.getState().isConnected()) {
                mqttClient.disconnect().join();
            }
        } catch (Exception e) {
            log.error("Error disconnecting MQTT client", e);
        }
        try {
            if (mqttBroker != null) {
                mqttBroker.stopServer();
            }
        } catch (Exception e) {
            log.error("Error stopping MQTT Broker", e);
        }
        log.info("MQTT Broker stopped");
    }

    /**
     * 启动嵌入式 Moquette MQTT Broker
     */
    private void startEmbeddedBroker() throws IOException {
        mqttBroker = new Server();
        Properties props = new Properties();
        props.setProperty(IConfig.PORT_PROPERTY_NAME, String.valueOf(brokerPort));
        props.setProperty(IConfig.HOST_PROPERTY_NAME, "127.0.0.1");
        props.setProperty(IConfig.ALLOW_ANONYMOUS_PROPERTY_NAME, "false");

        IConfig config = new MemoryConfig(props);
        mqttBroker.startServer(config);
        log.info("Embedded MQTT Broker started on port {}", brokerPort);
    }

    /**
     * 连接内部 MQTT 客户端（使用 MQTT 3.1.1 协议），订阅设备 Topic
     */
    private void connectInternalClient() {
        mqttClient = MqttClient.builder()
                .useMqttVersion3()
                .identifier(clientId)
                .serverHost("127.0.0.1")
                .serverPort(brokerPort)
                .buildAsync();

        mqttClient.connect()
                .thenRun(() -> {
                    log.info("Internal MQTT client connected to local broker");
                    subscribeToTopics();
                })
                .exceptionally(throwable -> {
                    log.error("Failed to connect internal MQTT client: {}", throwable.getMessage());
                    return null;
                });
    }

    /**
     * 订阅设备上报 Topic
     */
    private void subscribeToTopics() {
        if (mqttMessageHandler == null) {
            log.warn("No MqttMessageHandler bean found, MQTT data will not be processed");
            return;
        }

        // 订阅传感器数据: hydro/sensor/#
        mqttClient.subscribeWith()
                .topicFilter("hydro/sensor/#")
                .qos(MqttQos.AT_LEAST_ONCE)
                .callback(mqttMessageHandler::onSensorData)
                .send()
                .thenRun(() -> log.info("Subscribed to: hydro/sensor/#"))
                .exceptionally(t -> {
                    log.error("Failed to subscribe sensor topic: {}", t.getMessage());
                    return null;
                });

        // 订阅 GPS 数据: hydro/gps/#
        mqttClient.subscribeWith()
                .topicFilter("hydro/gps/#")
                .qos(MqttQos.AT_LEAST_ONCE)
                .callback(mqttMessageHandler::onGpsData)
                .send()
                .thenRun(() -> log.info("Subscribed to: hydro/gps/#"))
                .exceptionally(t -> {
                    log.error("Failed to subscribe gps topic: {}", t.getMessage());
                    return null;
                });

        // 订阅设备注册: hydro/device/register/#
        mqttClient.subscribeWith()
                .topicFilter("hydro/device/register/#")
                .qos(MqttQos.AT_LEAST_ONCE)
                .callback(mqttMessageHandler::onDeviceRegister)
                .send()
                .thenRun(() -> log.info("Subscribed to: hydro/device/register/#"))
                .exceptionally(t -> {
                    log.error("Failed to subscribe register topic: {}", t.getMessage());
                    return null;
                });
    }

    /**
     * 获取 MQTT 客户端，供 MqttCommandService 下发指令
     */
    public Mqtt3AsyncClient getClient() {
        return mqttClient;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getBrokerPort() {
        return brokerPort;
    }
}
