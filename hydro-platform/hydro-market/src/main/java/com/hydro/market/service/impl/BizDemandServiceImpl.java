package com.hydro.market.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.context.UserContext;
import com.hydro.common.event.TenantAuditCheckEvent;
import com.hydro.common.config.AmapConfig;
import com.hydro.common.service.GeocodeService;
import com.hydro.market.entity.BizDemand;
import com.hydro.market.entity.BizDemandBid;
import com.hydro.market.mapper.BizDemandBidMapper;
import com.hydro.market.mapper.BizDemandMapper;
import com.hydro.market.service.BizDemandService;
import com.hydro.order.service.BizTransportOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class BizDemandServiceImpl extends ServiceImpl<BizDemandMapper, BizDemand> implements BizDemandService {

    private static final Logger log = LoggerFactory.getLogger(BizDemandServiceImpl.class);

    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    private BizDemandBidMapper bidMapper;
    @Autowired
    private BizTransportOrderService transportOrderService;
    @Autowired
    private GeocodeService geocodeService;
    @Autowired
    private AmapConfig amapConfig;

    public BizDemandServiceImpl(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /** 为需求填充缺失的起/终点坐标 */
    private void fillCoordinates(BizDemand demand) {
        String key = amapConfig.getRestApiKey();
        if (demand.getStartLngLat() == null || demand.getStartLngLat().isBlank()) {
            String c = geocodeService.geocode(demand.getStartAddress(), key);
            if (c != null) demand.setStartLngLat(c);
        }
        if (demand.getEndLngLat() == null || demand.getEndLngLat().isBlank()) {
            String c = geocodeService.geocode(demand.getEndAddress(), key);
            if (c != null) demand.setEndLngLat(c);
        }
    }

    private void checkTenantAudited(UserContext.LoginUser user) {
        TenantAuditCheckEvent event = new TenantAuditCheckEvent(this, user.getTenantId());
        eventPublisher.publishEvent(event);
        if (!event.isApproved()) {
            throw new RuntimeException("企业入驻资质尚未通过审核，无法操作");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizDemand publishDemand(BizDemand demand) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            throw new RuntimeException("操作危险：未检测到线程透传的 Auth_Token 用户上下文");
        }
        checkTenantAudited(currentUser);

        demand.setTenantId(currentUser.getTenantId());
        fillCoordinates(demand);
        demand.setDemandNo("MD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        demand.setDemandMode(BizDemand.MODE_MARKET);
        demand.setStatus(0);
        if (demand.getExpectTimeStart() == null) {
            demand.setExpectTimeStart(LocalDateTime.now());
        }
        if (demand.getExpectTimeEnd() == null) {
            demand.setExpectTimeEnd(LocalDateTime.now().plusDays(1));
        }
        demand.setCreateTime(LocalDateTime.now());
        demand.setUpdateTime(LocalDateTime.now());

        this.save(demand);
        log.info("【撮合大厅】 企业(TenantID:{}) 发布了新寻车单：源头={}，终点={}, 编号={}",
                 currentUser.getTenantId(), demand.getStartAddress(), demand.getEndAddress(), demand.getDemandNo());
        return demand;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bidForDemand(Long demandId, BigDecimal bidAmount) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            throw new RuntimeException("操作受限：未登录，需持物流企业 Token 方可参与运力池报价");
        }
        checkTenantAudited(currentUser);

        if (bidAmount == null || bidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("报价金额必须大于0");
        }

        BizDemand demand = this.getById(demandId);
        if (demand == null) {
            throw new RuntimeException("系统提示：该需求单在大厅中不存在或已被撤回！");
        }

        if (demand.getStatus() != BizDemand.STATUS_OPEN) {
            throw new RuntimeException("晚了一步！该单据已完成招标并被友商夺魁！");
        }

        // 原子更新：仅当 status=0 时才执行，利用数据库行锁防止并发超卖
        int rows = baseMapper.lockAndBid(demandId);
        if (rows == 0) {
            throw new RuntimeException("晚了一步！该需求已被其他物流方抢先中标！");
        }

        // 创建报价记录（保存出价金额和竞标方信息，供需求方后续确认合作）
        BizDemandBid bid = new BizDemandBid();
        bid.setDemandId(demandId);
        bid.setBidderTenantId(currentUser.getTenantId());
        bid.setBidAmount(bidAmount);
        bid.setStatus(0);
        bid.setCreateTime(java.time.LocalDateTime.now());
        bid.setUpdateTime(java.time.LocalDateTime.now());
        bidMapper.insert(bid);

        log.info("【撮合大厅成交】 物流方(TenantID:{}) 以 {} 万元 赢得竞标 {}！",
            currentUser.getTenantId(), bidAmount, demand.getDemandNo());

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizDemand saveDraft(BizDemand demand) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            throw new RuntimeException("操作受限：未登录");
        }
        demand.setTenantId(currentUser.getTenantId());
        fillCoordinates(demand);
        demand.setDemandNo("MD-DRAFT-" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        demand.setDemandMode(demand.getDemandMode() != null ? demand.getDemandMode() : BizDemand.MODE_MARKET);
        demand.setStatus(BizDemand.STATUS_DRAFT);
        if (demand.getExpectTimeStart() == null) {
            demand.setExpectTimeStart(LocalDateTime.now());
        }
        if (demand.getExpectTimeEnd() == null) {
            demand.setExpectTimeEnd(LocalDateTime.now().plusDays(1));
        }
        demand.setCreateTime(LocalDateTime.now());
        demand.setUpdateTime(LocalDateTime.now());
        this.save(demand);
        log.info("【需求草稿】 企业(TenantID:{}) 保存了草稿，编号={}", currentUser.getTenantId(), demand.getDemandNo());
        return demand;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDraft(BizDemand demand) {
        if (demand.getId() == null) {
            throw new RuntimeException("草稿ID不能为空");
        }
        BizDemand existing = this.getById(demand.getId());
        if (existing == null || existing.getStatus() != BizDemand.STATUS_DRAFT) {
            throw new RuntimeException("草稿不存在或已被发布，无法修改");
        }
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null || !Objects.equals(existing.getTenantId(), currentUser.getTenantId())) {
            throw new RuntimeException("无权修改该草稿");
        }
        demand.setStatus(BizDemand.STATUS_DRAFT);
        fillCoordinates(demand);
        demand.setUpdateTime(LocalDateTime.now());
        this.updateById(demand);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishDraft(Long demandId) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            throw new RuntimeException("操作受限：未登录");
        }
        checkTenantAudited(currentUser);

        BizDemand demand = this.getById(demandId);
        if (demand == null || demand.getStatus() != BizDemand.STATUS_DRAFT) {
            throw new RuntimeException("草稿不存在或已发布");
        }
        fillCoordinates(demand);
        if (!Objects.equals(demand.getTenantId(), currentUser.getTenantId())) {
            throw new RuntimeException("无权发布该草稿");
        }

        // 生成正式编号并发布
        demand.setDemandNo("MD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        demand.setDemandMode(BizDemand.MODE_MARKET); // 草稿发布时强制为市场模式
        demand.setStatus(BizDemand.STATUS_OPEN);
        demand.setUpdateTime(LocalDateTime.now());
        this.updateById(demand);
        log.info("【草稿发布】 企业(TenantID:{}) 发布了草稿，编号={}", currentUser.getTenantId(), demand.getDemandNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawDemand(Long demandId) {
        BizDemand demand = this.getById(demandId);
        if (demand == null || demand.getStatus() != BizDemand.STATUS_OPEN) {
            throw new RuntimeException("需求不存在或已不可撤回");
        }
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null || !Objects.equals(demand.getTenantId(), currentUser.getTenantId())) {
            throw new RuntimeException("无权撤回该需求");
        }

        int rows = baseMapper.withdrawToDraft(demandId);
        if (rows == 0) {
            throw new RuntimeException("撤回失败，需求可能已被竞标");
        }
        log.info("【需求撤回】 企业(TenantID:{}) 撤回了需求，编号={}", currentUser.getTenantId(), demand.getDemandNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraft(Long demandId) {
        BizDemand demand = this.getById(demandId);
        if (demand == null || demand.getStatus() != BizDemand.STATUS_DRAFT) {
            throw new RuntimeException("草稿不存在或已被发布，无法删除");
        }
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null || !Objects.equals(demand.getTenantId(), currentUser.getTenantId())) {
            throw new RuntimeException("无权删除该草稿");
        }
        this.removeById(demandId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> internalDispatch(BizDemand demand, Long tenantId, Long driverUserId, Long vehicleId) {
        // 1. 创建内部派发需求（不进入市场大厅）
        demand.setId(null); // 防止客户端伪造 ID 导致关联到错误记录
        demand.setTenantId(tenantId);
        demand.setDemandNo("INT-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8));
        demand.setDemandMode(BizDemand.MODE_INTERNAL);
        demand.setStatus(BizDemand.STATUS_DONE); // 直接标记已完成，跳过竞价流程
        if (demand.getExpectTimeStart() == null) {
            demand.setExpectTimeStart(LocalDateTime.now());
        }
        if (demand.getExpectTimeEnd() == null) {
            demand.setExpectTimeEnd(LocalDateTime.now().plusDays(1));
        }
        demand.setCreateTime(LocalDateTime.now());
        demand.setUpdateTime(LocalDateTime.now());
        // 先地理编码再 save，确保坐标持久化到数据库
        fillCoordinates(demand);
        this.save(demand);
        // save 后 MyBatis-Plus 自动回填 ID
        if (demand.getId() == null) {
            throw new RuntimeException("需求保存失败：ID 未正确回填");
        }

        // 2. 直接生成订单并指派运力（携带完整需求数据避免跨模块查库）
        var order = transportOrderService.quickDispatch(
                demand.getId(), tenantId, demand.getBudgetAmount(), driverUserId, vehicleId,
                demand.getGoodsType(), demand.getStartAddress(), demand.getEndAddress(),
                demand.getStartLngLat(), demand.getEndLngLat(), demand.getQuantity());

        // 3. 转为 Map 返回（避免 hydro-market 依赖 hydro-order）
        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("stateMachine", order.getStateMachine());
        result.put("driverName", order.getDriverName());
        result.put("plateNo", order.getPlateNo());
        result.put("startAddress", order.getStartAddress());
        result.put("endAddress", order.getEndAddress());
        result.put("totalFee", order.getTotalFee());
        result.put("createTime", order.getCreateTime());
        return result;
    }
}
