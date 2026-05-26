package com.hydro.iot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hydro.iot.entity.BogRiskAssessment;
import com.hydro.iot.mapper.BogRiskAssessmentMapper;
import com.hydro.iot.service.BOGRiskService;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.service.BizTankService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Tag(name = "IoT 安全监控", description = "提供 BOG 风险评估与设备状态分析")
@RestController
@RequestMapping("/api/iot/risk")
public class BOGRiskController {

    @Autowired
    private BOGRiskService riskService;

    @Autowired
    private BizTankService tankService;

    @Autowired
    private BogRiskAssessmentMapper bogRiskMapper;

    @Operation(summary = "查询储罐 24 小时 BOG 历史评估数据", description = "返回最近24小时的BOG风险评估记录，用于趋势图")
    @GetMapping("/tank/{tankId}/history")
    public Result<List<BogRiskAssessment>> history(@PathVariable Long tankId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<BogRiskAssessment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BogRiskAssessment::getTankId, tankId)
               .ge(BogRiskAssessment::getAssessmentTime, LocalDateTime.now().minusHours(24))
               .orderByAsc(BogRiskAssessment::getAssessmentTime);
        return Result.success(bogRiskMapper.selectList(wrapper));
    }

    @Operation(summary = "实时 BOG 风险评估", description = "基于压力、温度、载量等参数计算当前储罐的安全风险等级")
    @PostMapping("/calculate")
    public Result<BOGRiskService.RiskResult> calculate(@RequestBody BOGRiskService.RiskCalcRequest request) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (request == null) return Result.error(400, "请求参数不能为空");
        return Result.success(riskService.assess(request));
    }

    @Operation(summary = "基于储罐实时传感器数据的 BOG 风险评估", description = "通过 tankId 查询传感器数据，自动计算 BOG 风险")
    @GetMapping("/tank/{tankId}")
    public Result<Map<String, Object>> calculateByTankId(@PathVariable Long tankId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        BizTank tank = tankService.getById(tankId);
        if (tank == null) return Result.error(404, "储罐不存在");
        if (!Objects.equals(tank.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业储罐");
        }

        // 从传感器字段读取
        double pressure = tank.getCurrentPressure() != null ? tank.getCurrentPressure().doubleValue() : 0;
        double temperature = tank.getCurrentTemperature() != null ? tank.getCurrentTemperature().doubleValue() : 0;
        double insulationFactor = tank.getInsulationFactor() != null ? tank.getInsulationFactor().doubleValue() : 0.02;
        double maxPressure = tank.getMaxPressure() != null ? tank.getMaxPressure().doubleValue() : 35;
        double capacity = tank.getCapacity() != null ? tank.getCapacity().doubleValue() : 500;
        double liquidLevel = tank.getCurrentLiquidLevel() != null ? tank.getCurrentLiquidLevel().doubleValue() : 50;
        double currentLoad = capacity * (liquidLevel / 100.0);

        BOGRiskService.RiskCalcRequest req = new BOGRiskService.RiskCalcRequest();
        req.setPressure(pressure);
        req.setTemperature(temperature);
        req.setInsulationFactor(insulationFactor);
        req.setCurrentLoad(currentLoad);
        req.setMaxPressure(maxPressure);

        BOGRiskService.RiskResult result = riskService.assess(req);

        Map<String, Object> response = new HashMap<>();
        response.put("tankId", tank.getId());
        response.put("tankNo", tank.getTankNo());
        response.put("tankType", tank.getTankType());
        response.put("pressure", pressure);
        response.put("temperature", temperature);
        response.put("liquidLevel", liquidLevel);
        response.put("bogRate", tank.getBogRate());
        response.put("h2Concentration", tank.getH2Concentration());
        response.put("riskScore", result.getScore());
        response.put("riskLevel", result.getLevel());
        response.put("suggestion", result.getSuggestion());
        response.put("sensorStatus", tank.getSensorStatus());

        return Result.success(response);
    }
}
