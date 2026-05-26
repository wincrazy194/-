package com.hydro.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hydro.order.core.OrderStateMachine;
import com.hydro.order.entity.BizExportTask;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.mapper.BizExportTaskMapper;
import com.hydro.order.mapper.BizTransportOrderMapper;
import com.hydro.order.service.BizExportTaskService;
import org.slf4j.Logger;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class BizExportTaskServiceImpl implements BizExportTaskService {

    private static final Logger log = LoggerFactory.getLogger(BizExportTaskServiceImpl.class);
    private static final String EXPORT_DIR = "exports";

    @Autowired
    private BizExportTaskMapper exportTaskMapper;
    @Autowired
    private BizTransportOrderMapper orderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitExportTask(Long tenantId, String exportType, String startTime, String endTime, String createBy) {
        BizExportTask task = new BizExportTask();
        task.setTenantId(tenantId);
        task.setExportType(exportType);
        task.setStartTime(startTime);
        task.setEndTime(endTime);
        task.setStatus(0); // 0=待处理
        task.setCreateBy(createBy);
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());
        exportTaskMapper.insert(task);

        // 异步执行导出
        executeExport(task.getId());
        return task.getId();
    }

    @Override
    public List<BizExportTask> getTasks(Long tenantId) {
        LambdaQueryWrapper<BizExportTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizExportTask::getTenantId, tenantId)
               .orderByDesc(BizExportTask::getCreateTime)
               .last("LIMIT 50");
        return exportTaskMapper.selectList(wrapper);
    }

    @Override
    @Async
    @Transactional(rollbackFor = Exception.class)
    public void executeExport(Long taskId) {
        BizExportTask task = exportTaskMapper.selectById(taskId);
        if (task == null) return;

        try {
            task.setStatus(1); // 1=处理中
            task.setUpdateTime(LocalDateTime.now());
            exportTaskMapper.updateById(task);

            // 查询数据
            LambdaQueryWrapper<BizTransportOrder> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BizTransportOrder::getTenantId, task.getTenantId())
                   .ge(task.getStartTime() != null && !task.getStartTime().isEmpty(), BizTransportOrder::getCreateTime, task.getStartTime())
                   .le(task.getEndTime() != null && !task.getEndTime().isEmpty(), BizTransportOrder::getCreateTime, task.getEndTime())
                   .orderByDesc(BizTransportOrder::getCreateTime);

            List<BizTransportOrder> orders = orderMapper.selectList(wrapper);

            // 写入 CSV 文件
            File dir = new File(EXPORT_DIR);
            if (!dir.exists()) dir.mkdirs();
            String fileName = "export_" + task.getId() + "_" + System.currentTimeMillis() + ".csv";
            File file = new File(dir, fileName);

            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), "UTF-8"))) {
                // 写入 BOM 头（Excel 兼容）
                writer.write('\uFEFF');
                // 表头
                writer.write("订单号,状态,货物描述,货物重量(kg),总费用(元),创建时间,更新时间");
                writer.newLine();
                // 数据行
                for (BizTransportOrder o : orders) {
                    StringBuilder sb = new StringBuilder();
                    sb.append(escapeCsv(o.getOrderNo())).append(",");
                    sb.append(escapeCsv(OrderStateMachine.describe(o.getStateMachine()))).append(",");
                    sb.append(escapeCsv(o.getCargoDesc())).append(",");
                    sb.append(o.getCargoWeight() != null ? o.getCargoWeight() : "").append(",");
                    sb.append(o.getTotalFee() != null ? o.getTotalFee() : "").append(",");
                    sb.append(o.getCreateTime() != null ? o.getCreateTime() : "").append(",");
                    sb.append(o.getUpdateTime() != null ? o.getUpdateTime() : "");
                    writer.write(sb.toString());
                    writer.newLine();
                }
            }

            task.setStatus(2); // 2=已完成
            task.setFilePath(fileName);
            task.setUpdateTime(LocalDateTime.now());
            log.info("【异步导出】 任务 {} 完成，文件 {}，共 {} 条记录", taskId, fileName, orders.size());
        } catch (Exception e) {
            task.setStatus(3); // 3=失败
            task.setErrorMsg(e.getMessage());
            task.setUpdateTime(LocalDateTime.now());
            log.error("【异步导出】 任务 {} 失败", taskId, e);
        }
        exportTaskMapper.updateById(task);
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
