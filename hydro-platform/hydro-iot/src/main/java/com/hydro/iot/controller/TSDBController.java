package com.hydro.iot.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.iot.service.TSDBService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "时序数据查询 API", description = "GPS 轨迹与传感器历史数据查询 (InfluxDB)")
@RestController
@RequestMapping("/api/iot/tsdb")
public class TSDBController {

    @Autowired
    private TSDBService tsdbService;

    @Operation(summary = "查询 GPS 轨迹数据")
    @GetMapping("/gps")
    public Result<List<TSDBService.GpsPoint>> queryGps(
            @RequestParam String deviceId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        List<TSDBService.GpsPoint> points = tsdbService.queryGpsTracking(deviceId, startTime, endTime);
        return Result.success(points);
    }

    @Operation(summary = "查询传感器历史数据")
    @GetMapping("/sensor")
    public Result<List<TSDBService.SensorRecord>> querySensor(
            @RequestParam String deviceId,
            @RequestParam(required = false) String sensorType,
            @RequestParam(required = false) String startTime) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        List<TSDBService.SensorRecord> records = tsdbService.querySensorData(deviceId, sensorType, startTime);
        return Result.success(records);
    }

    @Operation(summary = "获取 TSDB 降级状态")
    @GetMapping("/status")
    public Result<String> status() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(tsdbService.getFallbackStatus());
    }
}
