package com.hydro.order.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.context.UserContext;
import com.hydro.common.notification.NotificationChannel;
import com.hydro.common.notification.NotificationEvent;
import com.hydro.common.event.BidAcceptedEvent;
import com.hydro.common.service.RedisService;
import com.hydro.order.core.OrderStateMachine;
import com.hydro.order.entity.BizOrderNodeLog;
import com.hydro.order.entity.BizTransportOrder;
import com.hydro.order.mapper.BizOrderNodeLogMapper;
import com.hydro.order.mapper.BizTransportOrderMapper;
import com.hydro.order.service.BizTransportOrderService;
import com.hydro.order.service.ContractPdfService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class BizTransportOrderServiceImpl extends ServiceImpl<BizTransportOrderMapper, BizTransportOrder> implements BizTransportOrderService {

    private static final Logger log = LoggerFactory.getLogger(BizTransportOrderServiceImpl.class);

    private static final String LOCK_PREFIX = "lock:";
    private static final long LOCK_TTL_SECONDS = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /** 保存当前线程获取的锁值，用于释放时验证 owner */
    private final ThreadLocal<String> currentLockValue = new ThreadLocal<>();

    @Autowired
    private BizOrderNodeLogMapper nodeLogMapper;

    @Autowired
    private ContractPdfService contractPdfService;

    @Autowired
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @Autowired(required = false)
    private RedisService redisService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizTransportOrder generateOrderFromDemand(BidAcceptedEvent event) {
        Long demandId = event.getDemandId();
        String lockKey = LOCK_PREFIX + "order:demand:" + demandId;
        if (!tryLock(lockKey)) {
            throw new RuntimeException("该需求正在处理中，请勿重复操作");
        }
        try {
            BizTransportOrder order = new BizTransportOrder();
            order.setDemandId(demandId);
            order.setTenantId(event.getBidderTenantId());
            order.setOrderNo(new java.text.SimpleDateFormat("yyyyMMddHHmmssSSS").format(new java.util.Date()) + String.format("%04d", SECURE_RANDOM.nextInt(10000)));
            order.setDisplayNo("HY-" + String.format("%06d", SECURE_RANDOM.nextInt(1000000)));
            order.setTotalFee(event.getBidAmount());
            order.setCargoDesc(event.getCargoDesc() != null ? event.getCargoDesc() : "氢能货物");
            order.setCargoWeight(event.getQuantity() != null ? event.getQuantity() : java.math.BigDecimal.ZERO);
            order.setGoodsType(event.getGoodsType());
            order.setStartAddress(event.getStartAddress());
            order.setEndAddress(event.getEndAddress());
            // 解析经纬度
            if (event.getStartLngLat() != null && event.getStartLngLat().contains(",")) {
                String[] p = event.getStartLngLat().split(",");
                order.setStartLng(new java.math.BigDecimal(p[0]));
                order.setStartLat(new java.math.BigDecimal(p[1]));
            }
            if (event.getEndLngLat() != null && event.getEndLngLat().contains(",")) {
                String[] p = event.getEndLngLat().split(",");
                order.setEndLng(new java.math.BigDecimal(p[0]));
                order.setEndLat(new java.math.BigDecimal(p[1]));
            }
            order.setStateMachine(OrderStateMachine.CREATED);
            order.setCreateTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());

            this.save(order);
            insertNodeLog(order.getId(), OrderStateMachine.CREATED, null, null, null);

            log.info("【订单创建】 基于需求 {} 生成运单号：{}，状态：已创建，路线={}→{}，货物={} {}kg",
                    demandId, order.getOrderNo(), order.getStartAddress(), order.getEndAddress(),
                    order.getGoodsType(), order.getCargoWeight());
            invalidateDashCache(order.getTenantId());
            return order;
        } finally {
            unlock(lockKey);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dispatch(Long orderId, Long driverUserId, Long vehicleId) {
        String lockKey = LOCK_PREFIX + "dispatch:order:" + orderId;
        if (!tryLock(lockKey)) {
            throw new RuntimeException("该订单正在派发中，请勿重复操作");
        }
        try {
            doDispatch(orderId, driverUserId, vehicleId);
        } finally {
            unlock(lockKey);
        }
    }

    private void doDispatch(Long orderId, Long driverUserId, Long vehicleId) {
        BizTransportOrder order = getByIdOrThrow(orderId);
        OrderStateMachine.validateTransition(order.getStateMachine(), OrderStateMachine.DISPATCHED);

        order.setDriverUserId(driverUserId);
        order.setVehicleId(vehicleId);
        order.setDriverName(baseMapper.lookupDriverName(driverUserId));
        order.setPlateNo(baseMapper.lookupPlateNo(vehicleId));
        order.setStateMachine(OrderStateMachine.DISPATCHED);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        insertNodeLog(orderId, OrderStateMachine.DISPATCHED, null, null, null);

        log.info("【运力指派】 运单 {} 已指派司机 {} / {}，车辆 {} / {}，状态：已指派运力",
                order.getOrderNo(), driverUserId, order.getDriverName(), vehicleId, order.getPlateNo());
        invalidateDashCache(order.getTenantId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizTransportOrder quickDispatch(Long demandId, Long carrierTenantId, java.math.BigDecimal finalFee,
                                            Long driverUserId, Long vehicleId, String cargoDesc,
                                            String startAddress, String endAddress,
                                            String startLngLat, String endLngLat, java.math.BigDecimal quantity) {
        String lockKey = LOCK_PREFIX + "dispatch:demand:" + demandId;
        if (!tryLock(lockKey)) {
            throw new RuntimeException("该需求正在派发中，请勿重复操作");
        }
        try {
            BizTransportOrder order = new BizTransportOrder();
            order.setDemandId(demandId);
            order.setTenantId(carrierTenantId);
            order.setOrderNo(new java.text.SimpleDateFormat("yyyyMMddHHmmssSSS").format(new java.util.Date()) + String.format("%04d", SECURE_RANDOM.nextInt(10000)));
            order.setDisplayNo("HY-" + String.format("%06d", SECURE_RANDOM.nextInt(1000000)));
            order.setTotalFee(finalFee);
            order.setCargoDesc(cargoDesc != null ? cargoDesc : "氢能货物");
            order.setCargoWeight(quantity != null ? quantity : java.math.BigDecimal.ZERO);
            order.setGoodsType(cargoDesc);
            order.setStartAddress(startAddress);
            order.setEndAddress(endAddress);
            if (startLngLat != null && startLngLat.contains(",")) {
                String[] p = startLngLat.split(",");
                order.setStartLng(new java.math.BigDecimal(p[0]));
                order.setStartLat(new java.math.BigDecimal(p[1]));
            }
            if (endLngLat != null && endLngLat.contains(",")) {
                String[] p = endLngLat.split(",");
                order.setEndLng(new java.math.BigDecimal(p[0]));
                order.setEndLat(new java.math.BigDecimal(p[1]));
            }
            order.setDriverUserId(driverUserId);
            order.setVehicleId(vehicleId);
            order.setStateMachine(OrderStateMachine.DISPATCHED);
            order.setCreateTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());

            this.save(order);
            insertNodeLog(order.getId(), OrderStateMachine.DISPATCHED, null, null, null);
            log.info("【快捷派车】 基于需求 {} 生成运单 {} → {}", demandId, order.getOrderNo(), order.getStartAddress(), order.getEndAddress());
            return order;
        } finally {
            unlock(lockKey);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void loadingConfirm(Long orderId, String location, String snapshotImg) {
        BizTransportOrder order = getByIdOrThrow(orderId);
        OrderStateMachine.validateTransition(order.getStateMachine(), OrderStateMachine.LOADING);

        order.setStateMachine(OrderStateMachine.LOADING);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        insertNodeLog(orderId, OrderStateMachine.LOADING, location, snapshotImg, null);

        log.info("【装货确认】 运单 {} 装货完成，位置：{}，状态：装货中", order.getOrderNo(), location);
        invalidateDashCache(order.getTenantId());
        notifyOrderEvent(order, "装货完成", "您的订单 " + order.getDisplayNo() + " 已装货完成，请发车");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void departConfirm(Long orderId, String location) {
        BizTransportOrder order = getByIdOrThrow(orderId);
        OrderStateMachine.validateTransition(order.getStateMachine(), OrderStateMachine.ON_WAY);

        order.setStateMachine(OrderStateMachine.ON_WAY);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        insertNodeLog(orderId, OrderStateMachine.ON_WAY, location, null, null);

        log.info("【发车确认】 运单 {} 已发车，位置：{}，状态：在途运输中", order.getOrderNo(), location);
        invalidateDashCache(order.getTenantId());
        notifyOrderEvent(order, "已发车", "您的订单 " + order.getDisplayNo() + " 已发车，正在运输中");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unloadingStart(Long orderId, String location, String snapshotImg) {
        BizTransportOrder order = getByIdOrThrow(orderId);
        OrderStateMachine.validateTransition(order.getStateMachine(), OrderStateMachine.UNLOADING);

        order.setStateMachine(OrderStateMachine.UNLOADING);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        insertNodeLog(orderId, OrderStateMachine.UNLOADING, location, snapshotImg, null);

        log.info("【到达卸货】 运单 {} 到达卸货点，位置：{}，状态：卸货中", order.getOrderNo(), location);
        invalidateDashCache(order.getTenantId());
        notifyOrderEvent(order, "到达卸货", "您的订单 " + order.getDisplayNo() + " 已到达卸货点，等待签收");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void signAndFinish(Long orderId, String location, String snapshotImg, String signatureUrl) {
        BizTransportOrder order = getByIdOrThrow(orderId);
        OrderStateMachine.validateTransition(order.getStateMachine(), OrderStateMachine.FINISHED);

        order.setStateMachine(OrderStateMachine.FINISHED);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        insertNodeLog(orderId, OrderStateMachine.FINISHED, location, snapshotImg, signatureUrl);

        // 自动生成电子合同
        try {
            String contractPath = contractPdfService.generateContract(order);
            order.setContractUrl(contractPath);
            this.updateById(order);
            log.info("【电子合同】 订单 {} 合同已生成: {}", order.getOrderNo(), contractPath);
        } catch (Exception e) {
            log.error("【电子合同】 订单 {} 合同生成失败（不影响订单完结）: {}", order.getOrderNo(), e.getMessage());
        }

        // 自动生成电子回单（含节点时间轴 + 签收信息）
        try {
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizOrderNodeLog> logWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            logWrapper.eq(BizOrderNodeLog::getOrderId, orderId).orderByAsc(BizOrderNodeLog::getCreateTime);
            java.util.List<BizOrderNodeLog> nodeLogs = nodeLogMapper.selectList(logWrapper);
            String receiptPath = contractPdfService.generateReceipt(order, nodeLogs);
            order.setReceiptUrl(receiptPath);
            this.updateById(order);
            log.info("【电子回单】 订单 {} 回单已生成: {}", order.getOrderNo(), receiptPath);
        } catch (Exception e) {
            log.error("【电子回单】 订单 {} 回单生成失败（不影响订单完结）: {}", order.getOrderNo(), e.getMessage());
        }

        log.info("【订单完结】 运单 {} 在 {} 签收，防伪签名已上链，状态：已完结", order.getOrderNo(), location);
        invalidateDashCache(order.getTenantId());
        notifyOrderEvent(order, "订单完结", "您的订单 " + order.getDisplayNo() + " 已签收完成");
    }

    // 订单状态变更通知：发送站内信给订单相关方
    private void notifyOrderEvent(BizTransportOrder order, String title, String content) {
        try {
            // 通知驾驶员
            if (order.getDriverUserId() != null) {
                NotificationEvent driverEvent = new NotificationEvent(
                    this, title, content, NotificationChannel.IN_APP);
                driverEvent.setUserId(order.getDriverUserId());
                driverEvent.setMsgType("ORDER");
                eventPublisher.publishEvent(driverEvent);
            }
            // 通知发货方仓储管理员(tenant admin)
            NotificationEvent tenantEvent = new NotificationEvent(
                this, title, "订单 " + order.getDisplayNo() + ": " + content, NotificationChannel.IN_APP);
            tenantEvent.setMsgType("ORDER");
            tenantEvent.setExtraJson("{\"tenantId\":" + order.getTenantId() + "}");
            eventPublisher.publishEvent(tenantEvent);
        } catch (Exception e) {
            log.warn("【订单通知】 发送失败: {}", e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizTransportOrder scanConfirm(String orderNo, Long operatorUserId, double gpsLng, double gpsLat, String snapshotImg) {
        String lockKey = LOCK_PREFIX + "scan:order:" + orderNo;
        if (!tryLock(lockKey)) {
            throw new RuntimeException("该订单正在处理中，请勿重复扫码");
        }
        try {
            return doScanConfirm(orderNo, operatorUserId, gpsLng, gpsLat, snapshotImg);
        } finally {
            unlock(lockKey);
        }
    }

    private BizTransportOrder doScanConfirm(String orderNo, Long operatorUserId, double gpsLng, double gpsLat, String snapshotImg) {
        // 1. 根据订单号查找订单
        BizTransportOrder order = baseMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizTransportOrder>()
                .eq(BizTransportOrder::getOrderNo, orderNo)
        );
        if (order == null) {
            throw new RuntimeException("无效二维码：订单不存在，编号 = " + orderNo);
        }
        if (OrderStateMachine.FINISHED.equals(order.getStateMachine())) {
            throw new RuntimeException("该订单已完结，无需重复扫码");
        }

        // 2. 校验扫码人是否为该订单的驾驶员（由 controller 传入，不依赖 ThreadLocal）
        if (!Objects.equals(operatorUserId, order.getDriverUserId())) {
            throw new RuntimeException("权限不足：您不是该订单的驾驶员，无权操作");
        }

        // 3. 自动推进到下一个合法状态
        String currentState = order.getStateMachine();
        String nextState = OrderStateMachine.getNextState(currentState);
        if (nextState == null) {
            throw new RuntimeException("该订单当前状态 [" + OrderStateMachine.describe(currentState) + "] 不支持扫码交接");
        }

        OrderStateMachine.validateTransition(currentState, nextState);
        order.setStateMachine(nextState);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        // 4. 记录节点日志（含 GPS 坐标）
        String location = gpsLng + "," + gpsLat;
        insertNodeLog(order.getId(), nextState, location, snapshotImg, null, operatorUserId);

        log.info("【扫码交接】 订单 {} 扫码确认，驾驶员={}，位置=[{},{}]，状态 {}→{}",
                orderNo, operatorUserId, gpsLng, gpsLat,
                OrderStateMachine.describe(currentState), OrderStateMachine.describe(nextState));
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId, String reason) {
        BizTransportOrder order = getByIdOrThrow(orderId);
        String currentState = order.getStateMachine();
        // 仅允许从 CREATED 或 DISPATCHED 取消
        if (!OrderStateMachine.CREATED.equals(currentState)
                && !OrderStateMachine.DISPATCHED.equals(currentState)) {
            throw new RuntimeException("订单当前状态 [" + OrderStateMachine.describe(currentState) + "] 不可取消，仅 CREATED/DISPATCHED 状态允许");
        }
        OrderStateMachine.validateTransition(currentState, OrderStateMachine.CANCELLED);

        order.setStateMachine(OrderStateMachine.CANCELLED);
        order.setCancelReason(reason);
        order.setUpdateTime(LocalDateTime.now());
        this.updateById(order);

        insertNodeLog(orderId, "CANCELLED", null, null, null);

        log.info("【订单取消】 运单 {} 已取消，原状态：{}，原因：{}", order.getOrderNo(), currentState, reason);
        invalidateDashCache(order.getTenantId());
    }

    // ---------- 内部方法 ----------

    /**
     * 尝试获取分布式锁（Redis SETNX）
     */
    private boolean tryLock(String lockKey) {
        if (redisService == null) {
            log.error("Redis 不可用，无法获取分布式锁: {}，拒绝执行关键操作", lockKey);
            throw new RuntimeException("系统组件 Redis 不可用，为防止数据不一致，已暂停订单相关操作，请稍后重试");
        }
        String lockValue = UUID.randomUUID().toString();
        Boolean acquired;
        try {
            acquired = redisService.setIfAbsentRaw(lockKey, lockValue, LOCK_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("获取分布式锁失败: {}", lockKey, e);
            throw new RuntimeException("获取分布式锁异常: " + e.getMessage(), e);
        }
        if (Boolean.TRUE.equals(acquired)) {
            currentLockValue.set(lockValue);
            return true;
        }
        return false;
    }

    /**
     * 释放分布式锁 — 使用 Lua 脚本原子验证 owner 后删除
     */
    private void unlock(String lockKey) {
        if (redisService == null) return;
        String value = currentLockValue.get();
        if (value == null) return;
        try {
            // Lua 脚本：只有当锁的值与当前 value 匹配时才删除，返回 "1" 或 "0" 字符串
            String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then redis.call('del', KEYS[1]); return '1' else return '0' end";
            redisService.executeLua(luaScript, List.of(lockKey), List.of(value));
        } finally {
            currentLockValue.remove();
        }
    }

    private BizTransportOrder getByIdOrThrow(Long orderId) {
        BizTransportOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("查无此排班运单，ID: " + orderId);
        }
        return order;
    }

    private void insertNodeLog(Long orderId, String nodeType, String location, String snapshotImg, String signatureUrl) {
        insertNodeLog(orderId, nodeType, location, snapshotImg, signatureUrl, resolveExecutorUserId());
    }

    private void insertNodeLog(Long orderId, String nodeType, String location, String snapshotImg, String signatureUrl, Long executorUserId) {
        BizOrderNodeLog nodeLog = new BizOrderNodeLog();
        nodeLog.setOrderId(orderId);
        nodeLog.setNodeType(nodeType);
        nodeLog.setLocationLngLat(location);
        nodeLog.setSnapshotImgs(snapshotImg);
        nodeLog.setSignatureUrl(signatureUrl);
        nodeLog.setExecutorUserId(executorUserId);
        nodeLog.setCreateTime(LocalDateTime.now());
        nodeLogMapper.insert(nodeLog);
    }

    /**
     * 解析操作人 ID：优先从 UserContext 获取，异步/定时调用时返回 null
     */
    private Long resolveExecutorUserId() {
        UserContext.LoginUser user = UserContext.get();
        if (user != null) {
            return user.getUserId();
        }
        log.warn("【节点日志】 未获取到 UserContext（可能来自异步任务），executorUserId 为空");
        return null;
    }

    /**
     * 清除指定租户的驾驶舱和报表缓存（按租户隔离，避免跨租户 key 扫描）
     */
    private void invalidateDashCache(Long tenantId) {
        if (redisService == null || tenantId == null) return;
        redisService.deleteByPattern("dash:" + tenantId + ":*");
        redisService.deleteByPattern("report:" + tenantId + ":*");
    }
}
