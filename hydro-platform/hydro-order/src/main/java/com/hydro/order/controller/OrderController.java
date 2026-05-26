package com.hydro.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.order.entity.BizOrderNodeLog;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.mapper.BizOrderNodeLogMapper;
import com.hydro.order.service.BizTransportOrderService;
import com.hydro.order.service.ContractPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Tag(name = "大宗物流调度引擎与防伪签收 API", description = "接单后的排班装车与行轨打卡机制")
@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Autowired
    private BizTransportOrderService orderService;
    @Autowired
    private BizOrderNodeLogMapper nodeLogMapper;

    @Operation(summary = "查询订单列表（分页，按当前用户所属企业过滤）")
    @GetMapping("/list")
    public Result<Page<BizTransportOrder>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String goodsType,
            @RequestParam(required = false) String plateNo,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, user.getTenantId())
               .like(orderNo != null && !orderNo.isEmpty(), BizTransportOrder::getOrderNo, orderNo)
               .eq(state != null && !state.isEmpty(), BizTransportOrder::getStateMachine, state)
               .eq(goodsType != null && !goodsType.isEmpty(), BizTransportOrder::getGoodsType, goodsType)
               .eq(plateNo != null && !plateNo.isEmpty(), BizTransportOrder::getPlateNo, plateNo)
               .ge(startDate != null && !startDate.isEmpty(), BizTransportOrder::getCreateTime, startDate + " 00:00:00")
               .le(endDate != null && !endDate.isEmpty(), BizTransportOrder::getCreateTime, endDate + " 23:59:59")
               .orderByDesc(BizTransportOrder::getCreateTime);
        return Result.success(orderService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "各状态订单数量统计")
    @GetMapping("/status-counts")
    public Result<Map<String, Long>> statusCounts() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(BizTransportOrder::getStateMachine)
               .eq(BizTransportOrder::getTenantId, user.getTenantId());
        List<BizTransportOrder> orders = orderService.list(wrapper);
        Map<String, Long> counts = new HashMap<>();
        for (BizTransportOrder o : orders) {
            String state = o.getStateMachine();
            if (state != null) {
                counts.merge(state, 1L, Long::sum);
            }
        }
        return Result.success(counts);
    }

    @Operation(summary = "获取已派车的车牌号列表（用于筛选下拉）")
    @GetMapping("/plate-options")
    public Result<List<String>> plateOptions() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(BizTransportOrder::getPlateNo)
               .eq(BizTransportOrder::getTenantId, user.getTenantId())
               .isNotNull(BizTransportOrder::getPlateNo)
               .groupBy(BizTransportOrder::getPlateNo);
        List<BizTransportOrder> orders = orderService.list(wrapper);
        return Result.success(orders.stream()
                .map(BizTransportOrder::getPlateNo)
                .filter(p -> p != null && !p.isEmpty())
                .distinct()
                .toList());
    }

    @Operation(summary = "全局搜索（订单号/车牌/货物描述）")
    @GetMapping("/search")
    public Result<List<BizTransportOrder>> search(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "50") Integer limit) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (keyword == null || keyword.isEmpty()) {
            return Result.error(400, "搜索关键词不能为空");
        }
        // 限制最大搜索结果，防止全表扫描
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, user.getTenantId())
               .and(w -> w.like(BizTransportOrder::getOrderNo, keyword)
                          .or().like(BizTransportOrder::getCargoDesc, keyword))
               .orderByDesc(BizTransportOrder::getCreateTime)
               .last("LIMIT " + safeLimit);
        return Result.success(orderService.list(wrapper));
    }

    @Operation(summary = "取消订单（仅 CREATED/DISPATCHED 状态可取消）")
    @PostMapping("/cancel/{orderId}")
    public Result<Void> cancelOrder(@PathVariable Long orderId,
                                    @RequestParam(required = false) String reason) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离校验
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业订单");
        }
        orderService.cancelOrder(orderId, reason);
        return Result.success(null);
    }

    @Operation(summary = "订单详情聚合（基础信息 + 状态时间轴 + 节点日志）")
    @GetMapping("/{id}/detail")
    public Result<Map<String, Object>> orderDetail(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizTransportOrder order = orderService.getById(id);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业订单");
        }
        // 查询节点日志（时间轴）
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizOrderNodeLog> logWrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        logWrapper.eq(BizOrderNodeLog::getOrderId, id)
                  .orderByAsc(BizOrderNodeLog::getCreateTime);
        List<BizOrderNodeLog> nodeLogs = nodeLogMapper.selectList(logWrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("order", order);
        result.put("nodeLogs", nodeLogs);
        return Result.success(result);
    }

    @Operation(summary = "我的任务 - 分页查询驾驶员的任务列表（App端）")
    @GetMapping("/my-tasks")
    public Result<Page<BizTransportOrder>> myTasks(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String state) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getDriverUserId, user.getUserId())
               .eq(state != null && !state.isEmpty(), BizTransportOrder::getStateMachine, state)
               .orderByDesc(BizTransportOrder::getCreateTime);
        return Result.success(orderService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "仓管待办 - 分页查询待装货/待卸货订单（仓管端）")
    @GetMapping("/warehouse/pending")
    public Result<Page<BizTransportOrder>> warehousePending(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String state) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, user.getTenantId());
        // 默认只查装货中和卸货中的订单，如果传了 state 则按指定值过滤
        if (state != null && !state.isEmpty()) {
            wrapper.eq(BizTransportOrder::getStateMachine, state);
        } else {
            wrapper.and(w -> w
                .eq(BizTransportOrder::getStateMachine, com.hydro.order.core.OrderStateMachine.DISPATCHED)
                .or().eq(BizTransportOrder::getStateMachine, com.hydro.order.core.OrderStateMachine.LOADING)
                .or().eq(BizTransportOrder::getStateMachine, com.hydro.order.core.OrderStateMachine.ON_WAY)
                .or().eq(BizTransportOrder::getStateMachine, com.hydro.order.core.OrderStateMachine.UNLOADING));
        }
        wrapper.orderByDesc(BizTransportOrder::getCreateTime);
        return Result.success(orderService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "订单节点日志列表（状态变迁历史/时间轴）")
    @GetMapping("/node-logs/{orderId}")
    public Result<List<BizOrderNodeLog>> nodeLogs(@PathVariable Long orderId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：验证订单归属
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业订单日志");
        }
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizOrderNodeLog> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(BizOrderNodeLog::getOrderId, orderId)
               .orderByAsc(BizOrderNodeLog::getCreateTime);
        return Result.success(nodeLogMapper.selectList(wrapper));
    }

    @Autowired
    private ContractPdfService contractPdfService;

    @Operation(summary = "触发动作：大厅中标后联动生成排班派车指令单")
    @PostMapping("/internal/generate")
    public Result<BizTransportOrder> generateFromBid(@RequestParam Long demandId,
                                                     @RequestParam Long carrierTenantId,
                                                     @RequestParam java.math.BigDecimal fee,
                                                     @RequestParam(required = false, defaultValue = "氢能货物") String cargoDesc) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        com.hydro.common.event.BidAcceptedEvent event = new com.hydro.common.event.BidAcceptedEvent(
                this, demandId, null, carrierTenantId, fee, cargoDesc,
                null, null, null, null, null, null);
        return Result.success(orderService.generateOrderFromDemand(event));
    }

    @Operation(summary = "一体化模式快捷派车（生成订单 + 指派运力一步完成）")
    @PostMapping("/internal/quick-dispatch")
    public Result<BizTransportOrder> quickDispatch(@RequestParam Long demandId,
                                                    @RequestParam Long carrierTenantId,
                                                    @RequestParam java.math.BigDecimal fee,
                                                    @RequestParam Long driverUserId,
                                                    @RequestParam Long vehicleId,
                                                    @RequestParam(required = false, defaultValue = "氢能货物") String cargoDesc) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(orderService.quickDispatch(demandId, carrierTenantId, fee, driverUserId, vehicleId, cargoDesc,
                null, null, null, null, null));
    }

    @Operation(summary = "调度员指派运力（司机 + 车辆）")
    @PostMapping("/dispatch")
    public Result<Void> dispatch(@RequestParam Long orderId,
                                 @RequestParam Long driverUserId,
                                 @RequestParam Long vehicleId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业订单");
        }
        orderService.dispatch(orderId, driverUserId, vehicleId);
        return Result.success(null);
    }

    @Operation(summary = "装货完成扫码确认")
    @PostMapping("/loading/confirm")
    public Result<Void> loadingConfirm(@RequestParam Long orderId,
                                       @RequestParam String location,
                                       @RequestParam(required = false) String snapshotImg) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"ADMIN".equals(user.getRoleCode())
            && !"STORAGE_ADMIN".equals(user.getRoleCode())) {
            return Result.error(403, "仅仓储管理员可操作装货确认");
        }
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业订单");
        }
        orderService.loadingConfirm(orderId, location, snapshotImg);
        return Result.success(null);
    }

    @Operation(summary = "发车确认（进入在途状态）")
    @PostMapping("/depart/confirm")
    public Result<Void> departConfirm(@RequestParam Long orderId,
                                      @RequestParam String location) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"ADMIN".equals(user.getRoleCode())
            && !"STORAGE_ADMIN".equals(user.getRoleCode())
            && !"DISPATCHER".equals(user.getRoleCode())) {
            return Result.error(403, "仅管理员/仓储管理员/调度员可操作发车");
        }
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业订单");
        }
        orderService.departConfirm(orderId, location);
        return Result.success(null);
    }

    @Operation(summary = "到达目的地，开始卸货")
    @PostMapping("/unloading/start")
    public Result<Void> unloadingStart(@RequestParam Long orderId,
                                       @RequestParam String location,
                                       @RequestParam(required = false) String snapshotImg) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"ADMIN".equals(user.getRoleCode())
            && !"STORAGE_ADMIN".equals(user.getRoleCode())
            && !"DISPATCHER".equals(user.getRoleCode())) {
            return Result.error(403, "仅管理员/仓储管理员/调度员可操作卸货");
        }
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业订单");
        }
        orderService.unloadingStart(orderId, location, snapshotImg);
        return Result.success(null);
    }

    @Operation(summary = "卸货完成签收，订单完结")
    @PostMapping("/sign")
    public Result<Void> signAndFinish(@RequestParam Long orderId,
                                      @RequestParam String location,
                                      @RequestParam(required = false) String snapshotImg,
                                      @RequestParam String signatureUrl) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"ADMIN".equals(user.getRoleCode())
            && !"STORAGE_ADMIN".equals(user.getRoleCode())
            && !"DISPATCHER".equals(user.getRoleCode())) {
            return Result.error(403, "仅仓储管理员可操作签收确认");
        }
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return Result.error(404, "订单不存在");
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业订单");
        }
        orderService.signAndFinish(orderId, location, snapshotImg, signatureUrl);
        return Result.success(null);
    }

    @Operation(summary = "扫码交接确认（App端）")
    @PostMapping("/scan/confirm")
    public Result<BizTransportOrder> scanConfirm(
            @RequestParam String orderNo,
            @RequestParam double gpsLng,
            @RequestParam double gpsLat,
            @RequestParam(required = false) String snapshotImg) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(orderService.scanConfirm(orderNo, user.getUserId(), gpsLng, gpsLat, snapshotImg));
    }

    @Operation(summary = "下载电子合同 PDF")
    @GetMapping("/contract/{orderId}")
    public ResponseEntity<byte[]> downloadContract(@PathVariable Long orderId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return ResponseEntity.status(401).build();
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return ResponseEntity.notFound().build();
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return ResponseEntity.status(403).build();
        }

        String contractPath = contractPdfService.getContractPath(orderId);
        if (contractPath == null) {
            return ResponseEntity.noContent().build();
        }

        // 安全校验：确保文件路径在预期目录内，防止路径穿越
        File file = new File(contractPath);
        try {
            String expectedBaseDir = new File(System.getProperty("user.home"), "hydro-contracts").getCanonicalPath();
            if (!file.getCanonicalPath().startsWith(expectedBaseDir + File.separator)
                    && !file.getCanonicalPath().equals(expectedBaseDir)) {
                return ResponseEntity.status(403).build();
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }

        if (!file.exists()) {
            return ResponseEntity.noContent().build();
        }

        try {
            byte[] content = Files.readAllBytes(file.toPath());
            String downloadName = "contract_" + order.getOrderNo() + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadName + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(content.length)
                    .body(content);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "下载电子回单 PDF（含节点时间轴、签收信息）")
    @GetMapping("/receipt/{orderId}")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long orderId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return ResponseEntity.status(401).build();
        BizTransportOrder order = orderService.getById(orderId);
        if (order == null) return ResponseEntity.notFound().build();
        if (!Objects.equals(order.getTenantId(), user.getTenantId())) {
            return ResponseEntity.status(403).build();
        }

        String receiptPath = contractPdfService.getReceiptPath(orderId);
        if (receiptPath == null) {
            return ResponseEntity.noContent().build();
        }

        // 安全校验：确保文件路径在预期目录内，防止路径穿越
        File file = new File(receiptPath);
        try {
            String expectedBaseDir = new File(System.getProperty("user.home"), "hydro-contracts").getCanonicalPath();
            if (!file.getCanonicalPath().startsWith(expectedBaseDir + File.separator)
                    && !file.getCanonicalPath().equals(expectedBaseDir)) {
                return ResponseEntity.status(403).build();
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }

        if (!file.exists()) {
            return ResponseEntity.noContent().build();
        }

        try {
            byte[] content = Files.readAllBytes(file.toPath());
            String downloadName = "receipt_" + order.getOrderNo() + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadName + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(content.length)
                    .body(content);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
