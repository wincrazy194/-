package com.hydro.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.iot.entity.BizAlarm;
import com.hydro.order.entity.BizReportTemplate;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.mapper.BizReportTemplateMapper;
import com.hydro.order.service.BizReportTemplateService;
import com.hydro.order.service.BizTransportOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BizReportTemplateServiceImpl extends ServiceImpl<BizReportTemplateMapper, BizReportTemplate> implements BizReportTemplateService {

    @Autowired
    private BizTransportOrderService orderService;

    @Override
    public List<BizReportTemplate> getTemplates(Long tenantId, String reportType) {
        LambdaQueryWrapper<BizReportTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(BizReportTemplate::getTenantId, tenantId)
                          .or().eq(BizReportTemplate::getIsPublic, 1))
               .eq(reportType != null, BizReportTemplate::getReportType, reportType)
               .orderByDesc(BizReportTemplate::getCreateTime);
        return this.list(wrapper);
    }

    @Override
    public Object generateReportFromTemplate(Long templateId) {
        BizReportTemplate template = this.getById(templateId);
        if (template == null) throw new RuntimeException("报表模板不存在");

        Map<String, Object> result = new HashMap<>();
        result.put("template", template);

        // 根据报表类型生成数据
        switch (template.getReportType()) {
            case "ORDER":
                result.put("data", generateOrderReport(template));
                break;
            case "ALARM":
                result.put("data", generateAlarmReport(template));
                break;
            case "FINANCE":
                result.put("data", generateFinanceReport(template));
                break;
            default:
                result.put("data", Collections.emptyList());
        }
        return result;
    }

    private List<BizTransportOrder> generateOrderReport(BizReportTemplate template) {
        LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTransportOrder::getTenantId, template.getTenantId());
        // 根据模板的时间范围过滤
        applyTimeRange(wrapper, template.getTimeRange(), BizTransportOrder::getCreateTime);
        if (template.getSortField() != null) {
            wrapper.orderBy(true, "ASC".equals(template.getSortOrder()), BizTransportOrder::getCreateTime);
        } else {
            wrapper.orderByDesc(BizTransportOrder::getCreateTime);
        }
        return orderService.list(wrapper);
    }

    private List<Map<String, Object>> generateAlarmReport(BizReportTemplate template) {
        // 简化实现：返回告警统计
        List<Map<String, Object>> stats = new ArrayList<>();
        Map<String, Object> stat = new HashMap<>();
        stat.put("tenantId", template.getTenantId());
        stat.put("reportType", "ALARM");
        stat.put("message", "告警报表数据（详细实现需接入BizAlarmService）");
        stats.add(stat);
        return stats;
    }

    private List<Map<String, Object>> generateFinanceReport(BizReportTemplate template) {
        List<Map<String, Object>> stats = new ArrayList<>();
        Map<String, Object> stat = new HashMap<>();
        stat.put("tenantId", template.getTenantId());
        stat.put("reportType", "FINANCE");
        stat.put("message", "财务报表数据（详细实现需接入财务模块）");
        stats.add(stat);
        return stats;
    }

    private <T> void applyTimeRange(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<T> wrapper,
                                     String timeRange,
                                     com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> column) {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        switch (timeRange) {
            case "TODAY":
                wrapper.ge(column, now.toLocalDate().atStartOfDay());
                break;
            case "YESTERDAY":
                java.time.LocalDateTime yesterday = now.minusDays(1).toLocalDate().atStartOfDay();
                wrapper.ge(column, yesterday).lt(column, now.toLocalDate().atStartOfDay());
                break;
            case "WEEK":
                wrapper.ge(column, now.minusDays(7));
                break;
            case "MONTH":
                wrapper.ge(column, now.minusDays(30));
                break;
        }
    }
}
