package com.hydro.order.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.context.UserContext;
import com.hydro.order.entity.BizExceptionReport;
import com.hydro.order.mapper.BizExceptionReportMapper;
import com.hydro.order.service.BizExceptionReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BizExceptionReportServiceImpl extends ServiceImpl<BizExceptionReportMapper, BizExceptionReport> implements BizExceptionReportService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSync(List<BizExceptionReport> reports, UserContext.LoginUser user) {
        if (reports == null || reports.isEmpty()) return;
        LocalDateTime now = LocalDateTime.now();
        reports.forEach(report -> {
            report.setDriverUserId(user.getUserId());
            report.setTenantId(user.getTenantId());
            if (report.getOrderId() == null) report.setOrderId(0L);
            if (report.getCreateTime() == null) report.setCreateTime(now);
            if (report.getReportTime() == null) report.setReportTime(now);
            if (report.getStatus() == null) report.setStatus(0);
        });
        this.saveBatch(reports);
    }

    @Override
    public Map<String, Object> getStatistics(Long tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();

        // Total counts by status
        Map<Integer, Long> byStatus = new LinkedHashMap<>();
        for (int s = 0; s <= 3; s++) {
            long count = lambdaQuery()
                    .eq(BizExceptionReport::getTenantId, tenantId)
                    .eq(BizExceptionReport::getStatus, s)
                    .count();
            byStatus.put(s, count);
        }
        result.put("byStatus", byStatus);
        result.put("totalPending", byStatus.get(0));
        result.put("totalProcessing", byStatus.get(1));
        result.put("totalResolved", byStatus.get(2));
        result.put("totalIgnored", byStatus.get(3));

        // Counts by type
        Map<String, Long> byType = new LinkedHashMap<>();
        List<String> types = List.of("ACCIDENT", "BLOCK", "DEVICE", "OTHER");
        for (String type : types) {
            long count = lambdaQuery()
                    .eq(BizExceptionReport::getTenantId, tenantId)
                    .eq(BizExceptionReport::getExceptionType, type)
                    .count();
            if (count > 0) byType.put(type, count);
        }
        result.put("byType", byType);

        return result;
    }
}
