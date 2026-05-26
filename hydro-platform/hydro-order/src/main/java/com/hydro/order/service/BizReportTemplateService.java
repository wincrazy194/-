package com.hydro.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.order.entity.BizReportTemplate;

import java.util.List;

public interface BizReportTemplateService extends IService<BizReportTemplate> {

    /**
     * 获取租户的报表模板（含公开模板）
     */
    List<BizReportTemplate> getTemplates(Long tenantId, String reportType);

    /**
     * 根据模板生成报表数据
     */
    Object generateReportFromTemplate(Long templateId);
}
