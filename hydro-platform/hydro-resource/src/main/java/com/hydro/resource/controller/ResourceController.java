package com.hydro.resource.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.resource.entity.BizHydrogenFacility;
import com.hydro.resource.entity.BizInspectionReminder;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.entity.BizTankSensor;
import com.hydro.resource.entity.BizVehicle;
import com.hydro.resource.entity.BizVehicleCertificate;
import com.hydro.resource.mapper.BizHydrogenFacilityMapper;
import com.hydro.resource.mapper.BizInspectionReminderMapper;
import com.hydro.resource.mapper.BizVehicleCertificateMapper;
import com.hydro.resource.service.BizHydrogenFacilityService;
import com.hydro.resource.service.BizTankService;
import com.hydro.resource.service.BizTankSensorService;
import com.hydro.resource.service.BizVehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Tag(name = "物理资产与容器资源动态管控池 API")
@RestController
@RequestMapping("/api/resource")
public class ResourceController {

    @Autowired
    private BizVehicleService vehicleService;
    @Autowired
    private BizTankService tankService;
    @Autowired
    private BizTankSensorService tankSensorService;
    @Autowired
    private BizHydrogenFacilityService facilityService;
    @Autowired
    private BizVehicleCertificateMapper vehicleCertMapper;
    @Autowired
    private BizInspectionReminderMapper inspectionReminderMapper;
    @Autowired
    private BizHydrogenFacilityMapper facilityMapper;

    @Operation(summary = "资产录入：注册新运力挂车入库")
    @PostMapping("/vehicle/register")
    public Result<BizVehicle> registerVehicle(@RequestBody BizVehicle vehicle) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        vehicle.setTenantId(user.getTenantId());
        return Result.success(vehicleService.registerVehicle(vehicle));
    }

    @Operation(summary = "车辆列表（分页，按当前用户所属企业过滤）")
    @GetMapping("/vehicle/list")
    public Result<Page<BizVehicle>> vehicleList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String plateNo,
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizVehicle> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizVehicle::getTenantId, user.getTenantId())
               .like(plateNo != null && !plateNo.isEmpty(), BizVehicle::getPlateNo, plateNo)
               .eq(vehicleType != null && !vehicleType.isEmpty(), BizVehicle::getVehicleType, vehicleType)
               .eq(status != null, BizVehicle::getStatus, status)
               .orderByDesc(BizVehicle::getCreateTime);
        return Result.success(vehicleService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "车辆详情")
    @GetMapping("/vehicle/{id}")
    public Result<BizVehicle> vehicleDetail(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizVehicle vehicle = vehicleService.getById(id);
        if (vehicle == null) return Result.error(404, "车辆不存在");
        if (!Objects.equals(vehicle.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业车辆");
        }
        return Result.success(vehicle);
    }

    @Operation(summary = "编辑车辆信息")
    @PutMapping("/vehicle/{id}")
    public Result<BizVehicle> updateVehicle(@PathVariable Long id, @RequestBody BizVehicle vehicle) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizVehicle existing = vehicleService.getById(id);
        if (existing == null) return Result.error(404, "车辆不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权编辑其他企业车辆");
        }
        vehicle.setId(id);
        vehicleService.updateVehicle(vehicle);
        return Result.success(vehicleService.getById(id));
    }

    @Operation(summary = "删除车辆（逻辑删除）")
    @DeleteMapping("/vehicle/{id}")
    public Result<Void> deleteVehicle(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizVehicle existing = vehicleService.getById(id);
        if (existing == null) return Result.error(404, "车辆不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业车辆");
        }
        vehicleService.deleteVehicle(id);
        return Result.success(null);
    }

    @Operation(summary = "解除罐体绑定")
    @PostMapping("/vehicle/{id}/unbind-tank")
    public Result<Void> unbindTank(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizVehicle existing = vehicleService.getById(id);
        if (existing == null) return Result.error(404, "车辆不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业车辆");
        }
        vehicleService.unbindTank(id);
        return Result.success(null);
    }

    @Operation(summary = "车辆证书上传（行驶证/道路运输证/危险品标志证等）")
    @PostMapping("/vehicle/{vehicleId}/certificate")
    public Result<BizVehicleCertificate> uploadCertificate(
            @PathVariable Long vehicleId,
            @RequestBody BizVehicleCertificate cert) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 验证车辆归属
        BizVehicle vehicle = vehicleService.getById(vehicleId);
        if (vehicle == null || !Objects.equals(vehicle.getTenantId(), user.getTenantId())) {
            return Result.error(404, "车辆不存在或无权限操作");
        }
        cert.setTenantId(user.getTenantId());
        cert.setVehicleId(vehicleId);
        cert.setStatus(1);
        cert.setCreateTime(java.time.LocalDateTime.now());
        cert.setUpdateTime(java.time.LocalDateTime.now());
        vehicleCertMapper.insert(cert);
        return Result.success(cert);
    }

    @Operation(summary = "车辆证书列表")
    @GetMapping("/vehicle/{vehicleId}/certificates")
    public Result<List<BizVehicleCertificate>> certificateList(@PathVariable Long vehicleId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 验证车辆归属
        BizVehicle vehicle = vehicleService.getById(vehicleId);
        if (vehicle == null || !Objects.equals(vehicle.getTenantId(), user.getTenantId())) {
            return Result.error(404, "车辆不存在或无权限操作");
        }
        LambdaQueryWrapper<BizVehicleCertificate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizVehicleCertificate::getVehicleId, vehicleId)
               .eq(BizVehicleCertificate::getTenantId, user.getTenantId())
               .orderByDesc(BizVehicleCertificate::getCreateTime);
        return Result.success(vehicleCertMapper.selectList(wrapper));
    }

    @Operation(summary = "删除车辆证书")
    @DeleteMapping("/vehicle/certificate/{certId}")
    public Result<Void> deleteCertificate(@PathVariable Long certId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizVehicleCertificate cert = vehicleCertMapper.selectById(certId);
        if (cert == null) return Result.error(404, "证书不存在");
        if (!Objects.equals(cert.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业证书");
        }
        vehicleCertMapper.deleteById(certId);
        return Result.success(null);
    }

    @Operation(summary = "可用车队查询（供派车时筛选空闲车辆 + 关联罐体 + 传感器状态）")
    @GetMapping("/fleet/available")
    public Result<List<Map<String, Object>>> availableFleet(
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) java.math.BigDecimal minLoad) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        Long tenantId = user.getTenantId();

        // 查询空闲车辆（status=1）
        LambdaQueryWrapper<BizVehicle> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizVehicle::getTenantId, tenantId)
               .eq(BizVehicle::getStatus, 1) // 1=空闲
               .eq(vehicleType != null && !vehicleType.isEmpty(), BizVehicle::getVehicleType, vehicleType)
               .ge(minLoad != null, BizVehicle::getMaxLoad, minLoad)
               .orderByDesc(BizVehicle::getMaxLoad);
        List<BizVehicle> vehicles = vehicleService.list(wrapper);

        // 批量查询罐体信息（避免 N+1 查询）
        List<Long> tankIds = vehicles.stream()
                .map(BizVehicle::getBindTankId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, BizTank> tankMap = tankIds.isEmpty()
                ? Collections.emptyMap()
                : tankService.listByIds(tankIds).stream()
                        .collect(java.util.stream.Collectors.toMap(BizTank::getId, t -> t, (a, b) -> a));

        List<Map<String, Object>> result = new ArrayList<>();
        for (BizVehicle v : vehicles) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("vehicleId", v.getId());
            item.put("plateNo", v.getPlateNo());
            item.put("vehicleType", v.getVehicleType());
            item.put("maxLoad", v.getMaxLoad());

            // 关联罐体信息
            if (v.getBindTankId() != null && tankMap.containsKey(v.getBindTankId())) {
                BizTank tank = tankMap.get(v.getBindTankId());
                item.put("tankNo", tank.getTankNo());
                item.put("tankType", tank.getTankType());
                item.put("tankCapacity", tank.getCapacity());
                item.put("tankStatus", tank.getStatus());
            }

            result.add(item);
        }

        return Result.success(result);
    }

    @Operation(summary = "查询过期证书（≤30天或已过期）")
    @GetMapping("/vehicle/certificates/expiring")
    public Result<List<BizVehicleCertificate>> expiringCertificates() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate threshold = today.plusDays(30);
        LambdaQueryWrapper<BizVehicleCertificate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizVehicleCertificate::getTenantId, user.getTenantId())
               .isNotNull(BizVehicleCertificate::getExpireDate)
               .le(BizVehicleCertificate::getExpireDate, threshold)
               .orderByAsc(BizVehicleCertificate::getExpireDate);
        return Result.success(vehicleCertMapper.selectList(wrapper));
    }

    @Operation(summary = "容器调度：储罐拖挂车流转与映射绑定")
    @PostMapping("/tank/bind")
    public Result<Boolean> bindTank(@RequestParam Long tankId, @RequestParam Long vehicleId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：罐体和车辆必须都属于当前企业
        BizTank tank = tankService.getById(tankId);
        BizVehicle vehicle = vehicleService.getById(vehicleId);
        if (tank == null || vehicle == null) return Result.error(404, "罐体或车辆不存在");
        if (!Objects.equals(tank.getTenantId(), user.getTenantId()) || !Objects.equals(vehicle.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业资源");
        }
        return Result.success(tankService.bindTankToVehicle(tankId, vehicleId));
    }

    @Operation(summary = "设施详情（含关联传感器列表）")
    @GetMapping("/tank/{id}")
    public Result<Map<String, Object>> tankDetail(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizTank tank = tankService.getById(id);
        if (tank == null) return Result.error(404, "设施不存在");
        if (!Objects.equals(tank.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业设施");
        }
        List<BizTankSensor> sensors = tankSensorService.getByTankId(id);
        Map<String, Object> result = new HashMap<>();
        result.put("tank", tank);
        result.put("sensors", sensors);
        return Result.success(result);
    }

    @Operation(summary = "关联传感器设备编号")
    @PostMapping("/tank/{id}/sensor/bind")
    public Result<Void> bindSensor(@PathVariable Long id,
                                   @RequestBody Map<String, String> params) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        String sensorId = params.get("sensorId");
        String sensorType = params.get("sensorType");
        if (sensorId == null || sensorType == null) {
            return Result.error(400, "sensorId和sensorType不能为空");
        }
        tankSensorService.bindSensor(id, user.getTenantId(), sensorId, sensorType);
        return Result.success(null);
    }

    @Operation(summary = "解除传感器关联")
    @DeleteMapping("/tank/{id}/sensor/{sensorId}")
    public Result<Void> unbindSensor(@PathVariable Long id, @PathVariable String sensorId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizTank tank = tankService.getById(id);
        if (tank == null) return Result.error(404, "设施不存在");
        if (!Objects.equals(tank.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业设施");
        }
        tankSensorService.unbindSensor(id, sensorId);
        return Result.success(null);
    }

    @Operation(summary = "储氢设施列表（分页，按当前用户所属企业过滤）")
    @GetMapping("/tank/list")
    public Result<Page<BizTank>> tankList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String tankNo,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizTank> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizTank::getTenantId, user.getTenantId())
               .like(tankNo != null && !tankNo.isEmpty(), BizTank::getTankNo, tankNo)
               .eq(status != null, BizTank::getStatus, status)
               .orderByDesc(BizTank::getCreateTime);
        return Result.success(tankService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "储氢设施 - 新增")
    @PostMapping("/tank")
    public Result<BizTank> createTank(@RequestBody BizTank tank) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        tank.setTenantId(user.getTenantId());
        tank.setTankNo("TK-" + System.currentTimeMillis());
        tank.setStatus(0);
        tank.setCreateTime(java.time.LocalDateTime.now());
        tank.setUpdateTime(java.time.LocalDateTime.now());
        tankService.save(tank);
        return Result.success(tank);
    }

    @Operation(summary = "储氢设施 - 编辑")
    @PutMapping("/tank")
    public Result<Void> updateTank(@RequestBody BizTank tank) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (tank.getId() == null) {
            return Result.error(400, "储罐ID不能为空");
        }
        BizTank existing = tankService.getById(tank.getId());
        if (existing == null) return Result.error(404, "储罐不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权编辑其他企业储罐");
        }
        tank.setUpdateTime(java.time.LocalDateTime.now());
        tankService.updateById(tank);
        return Result.success(null);
    }

    @Operation(summary = "储氢设施 - 删除")
    @DeleteMapping("/tank/{id}")
    public Result<Void> deleteTank(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizTank existing = tankService.getById(id);
        if (existing == null) return Result.error(404, "储罐不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业储罐");
        }
        // 检查是否有车辆绑定此罐体
        long boundCount = vehicleService.lambdaQuery()
                .eq(BizVehicle::getBindTankId, id)
                .count();
        if (boundCount > 0) {
            return Result.error(400, "该储罐当前绑定有车辆，请先解绑后再删除");
        }
        tankService.removeById(id);
        return Result.success(null);
    }

    // ==================== 检验到期提醒 ====================

    @Operation(summary = "检验到期提醒列表")
    @GetMapping("/inspection/list")
    public Result<List<BizInspectionReminder>> inspectionList(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<BizInspectionReminder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizInspectionReminder::getTenantId, user.getTenantId())
               .eq(targetType != null && !targetType.isEmpty(), BizInspectionReminder::getTargetType, targetType)
               .eq(status != null, BizInspectionReminder::getStatus, status)
               .orderByAsc(BizInspectionReminder::getNextInspectionDate);
        return Result.success(inspectionReminderMapper.selectList(wrapper));
    }

    @Operation(summary = "新增检验到期提醒")
    @PostMapping("/inspection")
    public Result<BizInspectionReminder> addInspection(@RequestBody BizInspectionReminder reminder) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        reminder.setTenantId(user.getTenantId());
        if (reminder.getTargetType() == null || reminder.getTargetType().isEmpty()) {
            reminder.setTargetType("VEHICLE");
        }
        reminder.setStatus(0);
        reminder.setCreateTime(java.time.LocalDateTime.now());
        reminder.setUpdateTime(java.time.LocalDateTime.now());
        inspectionReminderMapper.insert(reminder);
        return Result.success(reminder);
    }

    @Operation(summary = "更新检验提醒（标记已检验/修改日期）")
    @PutMapping("/inspection/{id}")
    public Result<Void> updateInspection(@PathVariable Long id, @RequestBody BizInspectionReminder reminder) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizInspectionReminder existing = inspectionReminderMapper.selectById(id);
        if (existing == null) return Result.error(404, "提醒不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权修改其他企业提醒");
        }
        reminder.setId(id);
        reminder.setUpdateTime(java.time.LocalDateTime.now());
        inspectionReminderMapper.updateById(reminder);
        return Result.success(null);
    }

    @Operation(summary = "删除检验提醒")
    @DeleteMapping("/inspection/{id}")
    public Result<Void> deleteInspection(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizInspectionReminder existing = inspectionReminderMapper.selectById(id);
        if (existing == null) return Result.error(404, "提醒不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业提醒");
        }
        inspectionReminderMapper.deleteById(id);
        return Result.success(null);
    }

    @Operation(summary = "查询即将到期的检验（≤30天或已过期）")
    @GetMapping("/inspection/expiring")
    public Result<List<BizInspectionReminder>> expiringInspections() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate threshold = today.plusDays(30);
        LambdaQueryWrapper<BizInspectionReminder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizInspectionReminder::getTenantId, user.getTenantId())
               .eq(BizInspectionReminder::getStatus, 0)
               .le(BizInspectionReminder::getNextInspectionDate, threshold)
               .orderByAsc(BizInspectionReminder::getNextInspectionDate);
        return Result.success(inspectionReminderMapper.selectList(wrapper));
    }

    // ==================== 储氢设施管理 ====================

    @Operation(summary = "储氢设施列表（分页，按当前企业过滤）")
    @GetMapping("/facility/list")
    public Result<Page<BizHydrogenFacility>> facilityList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String facilityName,
            @RequestParam(required = false) String facilityType,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<BizHydrogenFacility> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizHydrogenFacility::getTenantId, user.getTenantId())
               .like(facilityName != null && !facilityName.isEmpty(), BizHydrogenFacility::getFacilityName, facilityName)
               .eq(facilityType != null && !facilityType.isEmpty(), BizHydrogenFacility::getFacilityType, facilityType)
               .eq(status != null, BizHydrogenFacility::getStatus, status)
               .orderByDesc(BizHydrogenFacility::getCreateTime);
        return Result.success(facilityService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "储氢设施详情")
    @GetMapping("/facility/{id}")
    public Result<BizHydrogenFacility> facilityDetail(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizHydrogenFacility facility = facilityService.getById(id);
        if (facility == null) return Result.error(404, "设施不存在");
        if (!Objects.equals(facility.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业设施");
        }
        return Result.success(facility);
    }

    @Operation(summary = "新增储氢设施")
    @PostMapping("/facility")
    public Result<BizHydrogenFacility> createFacility(@RequestBody BizHydrogenFacility facility) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        facility.setTenantId(user.getTenantId());
        if (facility.getFacilityNo() == null || facility.getFacilityNo().isEmpty()) {
            facility.setFacilityNo("HF-" + System.currentTimeMillis());
        }
        if (facility.getStatus() == null) {
            facility.setStatus(1);
        }
        facility.setCreateTime(java.time.LocalDateTime.now());
        facility.setUpdateTime(java.time.LocalDateTime.now());
        facilityService.save(facility);
        return Result.success(facility);
    }

    @Operation(summary = "编辑储氢设施")
    @PutMapping("/facility/{id}")
    public Result<BizHydrogenFacility> updateFacility(@PathVariable Long id, @RequestBody BizHydrogenFacility facility) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizHydrogenFacility existing = facilityService.getById(id);
        if (existing == null) return Result.error(404, "设施不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权编辑其他企业设施");
        }
        facility.setId(id);
        facility.setUpdateTime(java.time.LocalDateTime.now());
        facilityService.updateById(facility);
        return Result.success(facilityService.getById(id));
    }

    @Operation(summary = "删除储氢设施（逻辑删除）")
    @DeleteMapping("/facility/{id}")
    public Result<Void> deleteFacility(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizHydrogenFacility existing = facilityService.getById(id);
        if (existing == null) return Result.error(404, "设施不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业设施");
        }
        facilityService.removeById(id);
        return Result.success(null);
    }
}
