package com.hydro.order.service;

public interface BizExportTaskService {
    /**
     * 提交异步导出任务
     */
    Long submitExportTask(Long tenantId, String exportType, String startTime, String endTime, String createBy);

    /**
     * 查询导出任务列表
     */
    java.util.List<com.hydro.order.entity.BizExportTask> getTasks(Long tenantId);

    /**
     * 执行异步导出（由 @Async 调用）
     */
    @org.springframework.scheduling.annotation.Async
    void executeExport(Long taskId);
}
