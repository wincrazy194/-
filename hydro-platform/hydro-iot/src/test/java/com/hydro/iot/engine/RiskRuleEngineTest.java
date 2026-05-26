package com.hydro.iot.engine;

import com.hydro.iot.service.BizAlarmRuleService;
import com.hydro.iot.service.BizAlarmService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Verifies that persistAlarm no longer silently swallows exceptions.
 * It now returns boolean so callers can detect persistence failures.
 */
@ExtendWith(MockitoExtension.class)
class RiskRuleEngineTest {

    @Mock
    private BizAlarmService alarmService;

    @Mock
    private BizAlarmRuleService alarmRuleService;

    @InjectMocks
    private RiskRuleEngine engine;

    private static final Long TENANT_ID = 1L;
    private static final String DEVICE_ID = "DEV-001";

    @Test
    void persistAlarmShouldReturnTrueWhenSaveSucceeds() {
        // save does nothing (void method, no exception = success)
        boolean result = engine.persistAlarm(TENANT_ID, DEVICE_ID, "PRESSURE",
                40.0, 35.0, 2, "储罐压力超压告警");

        assertTrue(result);
        verify(alarmService, times(1)).save(any());
    }

    @Test
    void persistAlarmShouldReturnFalseWhenSaveThrowsException() {
        doThrow(new RuntimeException("DB connection lost"))
                .when(alarmService).save(any());

        boolean result = engine.persistAlarm(TENANT_ID, DEVICE_ID, "PRESSURE",
                40.0, 35.0, 2, "储罐压力超压告警");

        assertFalse(result);
        verify(alarmService, times(1)).save(any());
    }

    @Test
    void evaluatePressureShouldNotThrowWhenPersistAlarmFails() {
        when(alarmRuleService.matchRules(anyLong(), anyString(), any()))
                .thenReturn(Collections.emptyList());
        doThrow(new RuntimeException("DB connection lost"))
                .when(alarmService).save(any());

        // currentPressure 40 > DEFAULT_MAX_PRESSURE 35, triggers alarm path
        assertDoesNotThrow(() ->
                engine.evaluatePressure(TENANT_ID, DEVICE_ID, 40.0));

        verify(alarmService, atLeastOnce()).save(any());
    }

    @Test
    void evaluateTemperatureShouldNotThrowWhenPersistAlarmFails() {
        when(alarmRuleService.matchRules(anyLong(), anyString(), any()))
                .thenReturn(Collections.emptyList());
        doThrow(new RuntimeException("DB connection lost"))
                .when(alarmService).save(any());

        // currentTemp 65 > DEFAULT_MAX_TEMP 60, triggers alarm path
        assertDoesNotThrow(() ->
                engine.evaluateTemperature(TENANT_ID, DEVICE_ID, 65.0));

        verify(alarmService, atLeastOnce()).save(any());
    }

    @Test
    void evaluateSpeedShouldNotThrowWhenPersistAlarmFails() {
        when(alarmRuleService.matchRules(anyLong(), anyString(), any()))
                .thenReturn(Collections.emptyList());
        doThrow(new RuntimeException("DB connection lost"))
                .when(alarmService).save(any());

        // currentSpeed 90 > DEFAULT_MAX_SPEED 80, triggers alarm path
        assertDoesNotThrow(() ->
                engine.evaluateSpeed(TENANT_ID, DEVICE_ID, 90.0));

        verify(alarmService, atLeastOnce()).save(any());
    }
}
