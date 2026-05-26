package com.hydro.resource.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.resource.dto.RouteResponse.RouteOption;
import com.hydro.resource.service.RoutePlannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "路径规划 API", description = "对接高德地图实现驾车路径规划")
@RestController
@RequestMapping("/api/route")
public class RouteController {

    @Autowired
    private RoutePlannerService routePlannerService;

    @Operation(summary = "驾车路径规划（多备选 + 风险标注，自动获取实时天气）")
    @GetMapping("/plan")
    public Result<List<RouteOption>> plan(
            @Parameter(description = "起点经度") @RequestParam double originLng,
            @Parameter(description = "起点纬度") @RequestParam double originLat,
            @Parameter(description = "终点经度") @RequestParam double destLng,
            @Parameter(description = "终点纬度") @RequestParam double destLat,
            @Parameter(description = "策略: 0=速度优先, 1=费用优先, 2=距离最短, 3=避开拥堵")
            @RequestParam(defaultValue = "0") String strategy,
            @Parameter(description = "是否规避危化品禁行区域")
            @RequestParam(defaultValue = "true") boolean avoidHazmat,
            @Parameter(description = "是否评估 BOG 风险")
            @RequestParam(defaultValue = "true") boolean checkBogRisk,
            @Parameter(description = "当前气温（可选，不传则自动从天气 API 获取）")
            @RequestParam(required = false) Double temperature) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        List<RouteOption> options = routePlannerService.planRoute(
                originLng, originLat, destLng, destLat,
                strategy, avoidHazmat, checkBogRisk, temperature);

        return Result.success(options);
    }
}
