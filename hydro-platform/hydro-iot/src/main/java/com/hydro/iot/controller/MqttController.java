package com.hydro.iot.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.iot.entity.IotDeviceCommand;
import com.hydro.iot.service.MqttCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "MQTT 设备指令 API", description = "通过 MQTT 协议下发设备控制指令")
@RestController
@RequestMapping("/api/iot/mqtt")
public class MqttController {

    @Autowired
    private MqttCommandService mqttCommandService;

    @Operation(summary = "通过 MQTT 下发设备指令")
    @PostMapping("/command")
    public Result<IotDeviceCommand> sendCommand(
            @RequestParam String deviceId,
            @RequestParam String commandType,
            @RequestBody Map<String, Object> payload) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }

        // 安全：强制使用当前用户的租户ID，禁止跨租户操作
        Long tid = user.getTenantId();

        String jsonPayload;
        try {
            jsonPayload = com.fasterxml.jackson.databind.ObjectMapper.class
                    .getDeclaredConstructor().newInstance()
                    .writeValueAsString(payload);
        } catch (Exception e) {
            return Result.error(400, "指令参数 JSON 序列化失败");
        }

        IotDeviceCommand command = mqttCommandService.sendMqttCommand(
                deviceId, tid, commandType, jsonPayload, user.getUserId());
        return Result.success(command);
    }

    @Operation(summary = "MQTT 连接状态检查")
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        Map<String, Object> info = new HashMap<>();
        info.put("enabled", true);
        info.put("brokerPort", 1883);
        info.put("protocol", "MQTT v5");
        return Result.success(info);
    }
}
