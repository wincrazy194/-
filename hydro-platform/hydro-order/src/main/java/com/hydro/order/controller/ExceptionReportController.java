package com.hydro.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.order.entity.BizExceptionReport;
import com.hydro.order.service.BizExceptionReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Tag(name = "异常报告管理", description = "司机异常上报的查看、处理和统计")
@RestController
@RequestMapping("/api/order/exception")
public class ExceptionReportController {

    @Autowired
    private BizExceptionReportService exceptionReportService;

    @Operation(summary = "异常报告列表（分页+筛选）")
    @GetMapping("/list")
    public Result<Page<BizExceptionReport>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String exceptionType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long orderId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<BizExceptionReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(exceptionType != null, BizExceptionReport::getExceptionType, exceptionType)
               .eq(status != null, BizExceptionReport::getStatus, status)
               .eq(orderId != null, BizExceptionReport::getOrderId, orderId)
               .eq(BizExceptionReport::getTenantId, user.getTenantId())
               .orderByDesc(BizExceptionReport::getReportTime);
        return Result.success(exceptionReportService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "异常报告详情")
    @GetMapping("/{id}")
    public Result<BizExceptionReport> detail(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizExceptionReport report = exceptionReportService.getById(id);
        if (report == null) return Result.error(404, "异常报告不存在");
        if (!Objects.equals(report.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业的异常报告");
        }
        return Result.success(report);
    }

    @Operation(summary = "处理异常报告")
    @PostMapping("/handle/{id}")
    public Result<Boolean> handle(@PathVariable Long id, @RequestBody HandleRequest req) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizExceptionReport report = exceptionReportService.getById(id);
        if (report == null) return Result.error(404, "异常报告不存在");
        if (!Objects.equals(report.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权处理其他企业的异常报告");
        }
        if (report.getStatus() != null && report.getStatus() >= 2) {
            return Result.error(400, "该异常已处理完毕");
        }
        report.setStatus(req.getStatus());
        report.setHandleUserId(user.getUserId());
        report.setHandleRemark(req.getRemark());
        report.setHandleTime(LocalDateTime.now());
        exceptionReportService.updateById(report);
        return Result.success(true);
    }

    @Operation(summary = "离线异常批量同步（司机端）")
    @PostMapping("/sync")
    public Result<String> syncExceptions(@RequestBody List<BizExceptionReport> reports) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (reports == null || reports.isEmpty()) {
            return Result.error(400, "异常记录列表不能为空");
        }
        exceptionReportService.batchSync(reports, user);
        return Result.success("同步成功，共入库 " + reports.size() + " 条异常记录");
    }

    @Operation(summary = "异常统计（按类型+状态分组计数）")
    @GetMapping("/statistics")
    public Result<Object> statistics() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(exceptionReportService.getStatistics(user.getTenantId()));
    }

    public static class HandleRequest {
        private Integer status;
        private String remark;

        public Integer getStatus() { return status; }
        public void setStatus(Integer status) { this.status = status; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }
}
