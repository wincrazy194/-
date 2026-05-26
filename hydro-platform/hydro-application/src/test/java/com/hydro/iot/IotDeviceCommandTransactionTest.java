package com.hydro.iot;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient;
import com.hydro.app.HydroApplication;
import com.hydro.common.context.UserContext;
import com.hydro.iot.entity.IotDeviceCommand;
import com.hydro.iot.entity.IotDeviceSession;
import com.hydro.iot.mapper.IotDeviceCommandMapper;
import com.hydro.iot.server.HydroIotServer;
import com.hydro.iot.service.IotDeviceCommandService;
import com.hydro.iot.service.IotDeviceSessionService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = HydroApplication.class)
@ActiveProfiles("demo")
@DisplayName("Bug 1: sendCommand 事务回滚")
class IotDeviceCommandTransactionTest {

    private static final Long TEST_TENANT_ID = 1L;
    private static final String TEST_DEVICE_ID = "TEST_DEVICE_001";

    @Autowired
    private IotDeviceCommandService commandService;

    @Autowired
    private IotDeviceCommandMapper commandMapper;

    @MockBean
    private IotDeviceSessionService sessionService;

    @MockBean
    private Mqtt3AsyncClient mqttClient;

    @MockBean
    private HydroIotServer hydroIotServer;

    @BeforeEach
    void setUp() {
        UserContext.set(new UserContext.LoginUser(null, TEST_TENANT_ID, "test", "ADMIN", "PLATFORM"));
        commandMapper.delete(new LambdaQueryWrapper<IotDeviceCommand>()
                .eq(IotDeviceCommand::getDeviceId, TEST_DEVICE_ID));
    }

    @AfterEach
    void tearDown() {
        UserContext.remove();
    }

    @Test
    @DisplayName("MQTT异常时 save 应回滚，不残留僵尸记录")
    void shouldRollbackWhenMqttPublishFails() {
        IotDeviceSession session = new IotDeviceSession();
        session.setDeviceId(TEST_DEVICE_ID);
        session.setOnlineStatus(1);
        when(sessionService.getOne(any())).thenReturn(session);
        when(mqttClient.getState()).thenThrow(new RuntimeException("MQTT connection lost"));

        assertThrows(RuntimeException.class, () -> {
            commandService.sendCommand(TEST_DEVICE_ID, TEST_TENANT_ID, "LOCK",
                    "{\"action\":\"lock\"}", 1L);
        });

        List<IotDeviceCommand> records = commandMapper.selectList(
                new LambdaQueryWrapper<IotDeviceCommand>()
                        .eq(IotDeviceCommand::getDeviceId, TEST_DEVICE_ID)
                        .eq(IotDeviceCommand::getSendStatus, 0));
        assertEquals(0, records.size(),
                "事务回滚后不应有 sendStatus=0 的记录");
    }
}
