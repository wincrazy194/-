package com.hydro.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.common.context.UserContext;
import com.hydro.order.entity.BizExceptionReport;
import java.util.List;
import java.util.Map;

public interface BizExceptionReportService extends IService<BizExceptionReport> {
    void batchSync(List<BizExceptionReport> reports, UserContext.LoginUser user);
    Map<String, Object> getStatistics(Long tenantId);
}
