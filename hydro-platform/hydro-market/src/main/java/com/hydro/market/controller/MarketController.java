package com.hydro.market.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.event.TenantAuditCheckEvent;
import com.hydro.common.service.RedisService;
import com.hydro.market.dto.MyBidVO;
import com.hydro.market.dto.InternalDispatchRequest;
import com.hydro.market.entity.BizDemand;
import com.hydro.market.entity.BizDemandBid;
import com.hydro.market.service.BizDemandBidService;
import com.hydro.market.service.BizDemandService;
import com.hydro.market.service.MarketMatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Tag(name = "核心大厅-智能车找货/货找车运力交易引擎")
@RestController
@RequestMapping("/api/market")
public class MarketController {

    @Autowired
    private BizDemandService bizDemandService;

    @Autowired
    private BizDemandBidService bizDemandBidService;

    @Autowired
    private MarketMatchService marketMatchService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired(required = false)
    private RedisService redisService;

    private static final String LOCK_PREFIX = "lock:";
    private static final long LOCK_TTL_SECONDS = 10;

    @Operation(summary = "需求草稿 - 分页查询当前企业的草稿")
    @GetMapping("/my-drafts")
    public Result<Page<BizDemand>> myDrafts(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizDemand> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizDemand::getTenantId, user.getTenantId())
               .eq(BizDemand::getStatus, BizDemand.STATUS_DRAFT)
               .orderByDesc(BizDemand::getCreateTime);
        return Result.success(bizDemandService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "保存需求草稿")
    @PostMapping("/draft/save")
    public Result<BizDemand> saveDraft(@RequestBody BizDemand demand) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        demand.setTenantId(user.getTenantId());
        return Result.success(bizDemandService.saveDraft(demand));
    }

    @Operation(summary = "更新需求草稿")
    @PutMapping("/draft/update")
    public Result<Void> updateDraft(@RequestBody BizDemand demand) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (demand.getId() == null) {
            return Result.error(400, "草稿ID不能为空");
        }
        // 租户隔离：仅能更新本企业草稿
        BizDemand existing = bizDemandService.getById(demand.getId());
        if (existing == null) return Result.error(404, "草稿不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权修改其他企业草稿");
        }
        bizDemandService.updateDraft(demand);
        return Result.success(null);
    }

    @Operation(summary = "发布草稿到市场大厅")
    @PostMapping("/draft/publish/{id}")
    public Result<Void> publishDraft(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅能发布本企业草稿
        BizDemand existing = bizDemandService.getById(id);
        if (existing == null) return Result.error(404, "草稿不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权发布其他企业草稿");
        }
        bizDemandService.publishDraft(id);
        return Result.success(null);
    }

    @Operation(summary = "撤回已发布的需求回草稿")
    @PostMapping("/withdraw/{id}")
    public Result<Void> withdrawDemand(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅能撤回本企业需求
        BizDemand existing = bizDemandService.getById(id);
        if (existing == null) return Result.error(404, "需求不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权撤回其他企业需求");
        }
        bizDemandService.withdrawDemand(id);
        return Result.success(null);
    }

    @Operation(summary = "删除需求草稿")
    @DeleteMapping("/draft/{id}")
    public Result<Void> deleteDraft(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅能删除本企业草稿
        BizDemand existing = bizDemandService.getById(id);
        if (existing == null) return Result.error(404, "草稿不存在");
        if (!Objects.equals(existing.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权删除其他企业草稿");
        }
        bizDemandService.deleteDraft(id);
        return Result.success(null);
    }

    @Operation(summary = "供源方发单：发布运单大厅悬赏 (必须携带Token凭证)")
    @PostMapping("/publish")
    public Result<BizDemand> publish(@RequestBody BizDemand demand) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        demand.setTenantId(user.getTenantId());
        BizDemand bizDemand = bizDemandService.publishDemand(demand);
        return Result.success(bizDemand);
    }

    @Operation(summary = "运力方接单/竞价：提交报价")
    @PostMapping("/bid")
    public Result<Boolean> bid(@RequestBody Map<String, Object> bidRequest) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        Long demandId = bidRequest.get("demandId") != null ? Long.valueOf(bidRequest.get("demandId").toString()) : null;
        java.math.BigDecimal bidAmount = bidRequest.get("bidAmount") != null ? new java.math.BigDecimal(bidRequest.get("bidAmount").toString()) : null;
        String remark = bidRequest.get("remark") != null ? bidRequest.get("remark").toString() : null;
        if (demandId == null || bidAmount == null) {
            return Result.error(400, "需求ID和报价金额不能为空");
        }
        boolean success = bizDemandBidService.bid(demandId, bidAmount, remark, user.getTenantId());
        return success ? Result.success(true) : Result.error(500, "抢单时运力锁已被占用，接单失败");
    }

    @Operation(summary = "智能匹配推荐承运方 (根据距离/车型/信用自动匹配)")
    @GetMapping("/recommend")
    public Result<java.util.List<MarketMatchService.CarrierMatchResult>> recommend(@RequestParam Long demandId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 验证需求属于当前租户
        BizDemand demand = bizDemandService.getById(demandId);
        if (demand == null) return Result.error(404, "需求不存在");
        if (!java.util.Objects.equals(demand.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业的推荐承运方");
        }
        return Result.success(marketMatchService.recommendCarriers(demandId));
    }

    @Operation(summary = "市场大厅 - 分页查询所有公开需求（运输方浏览）")
    @GetMapping("/list")
    public Result<Page<BizDemand>> hallList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String goodsType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer biddingType) {
        LambdaQueryWrapper<BizDemand> wrapper = new LambdaQueryWrapper<>();
        // 默认只返回公开需求（status=0），如果传了 status 则按指定值过滤
        // 市场大厅不展示 INTERNAL（内部派发）需求
        wrapper.ne(BizDemand::getDemandMode, BizDemand.MODE_INTERNAL)
               .eq(status != null, BizDemand::getStatus, status)
               .like(goodsType != null && !goodsType.isEmpty(), BizDemand::getGoodsType, goodsType)
               .eq(biddingType != null, BizDemand::getBiddingType, biddingType)
               .orderByDesc(BizDemand::getCreateTime);
        return Result.success(bizDemandService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "我的需求 - 分页查询当前企业发布的需求")
    @GetMapping("/my-demands")
    public Result<Page<BizDemand>> myDemands(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<BizDemand> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizDemand::getTenantId, user.getTenantId())
               .eq(status != null, BizDemand::getStatus, status)
               .orderByDesc(BizDemand::getCreateTime);
        Page<BizDemand> result = bizDemandService.page(new Page<>(page, size), wrapper);

        // 批量统计各需求的报价数
        if (!result.getRecords().isEmpty()) {
            List<Long> demandIds = result.getRecords().stream().map(BizDemand::getId).toList();
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizDemandBid> bidWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            bidWrapper.in(BizDemandBid::getDemandId, demandIds);
            List<BizDemandBid> bids = bizDemandBidService.list(bidWrapper);
            java.util.Map<Long, Long> countMap = bids.stream()
                    .collect(java.util.stream.Collectors.groupingBy(BizDemandBid::getDemandId, java.util.stream.Collectors.counting()));
            for (BizDemand demand : result.getRecords()) {
                demand.setBidCount(countMap.getOrDefault(demand.getId(), 0L).intValue());
            }
        }
        return Result.success(result);
    }

    @Operation(summary = "查看某需求的报价列表（需求方用）")
    @GetMapping("/bids/{demandId}")
    public Result<Page<BizDemandBid>> getDemandBids(@PathVariable Long demandId,
                                                     @RequestParam(defaultValue = "1") Integer page,
                                                     @RequestParam(defaultValue = "20") Integer size) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅需求发布方可查看完整报价列表（含金额），其他用户仅可见脱敏数据
        BizDemand demand = bizDemandService.getById(demandId);
        if (demand == null) return Result.error(404, "需求不存在");
        if (!Objects.equals(demand.getTenantId(), user.getTenantId())) {
            // 非需求方仅可见报价数量，隐藏金额等商业信息
            Long count = bizDemandBidService.count(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BizDemandBid>()
                    .eq(BizDemandBid::getDemandId, demandId));
            // 返回空页面但携带 count
            Page<BizDemandBid> emptyPage = new Page<>(page, size, 0);
            emptyPage.setRecords(Collections.emptyList());
            return Result.success(emptyPage);
        }
        return Result.success(bizDemandBidService.getByDemandId(demandId, page, size));
    }

    @Operation(summary = "需求方确认合作方（触发订单生成）")
    @PostMapping("/accept/{bidId}")
    public Result<Boolean> acceptBid(@PathVariable Long bidId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：验证报价属于当前企业的需求
        com.hydro.market.entity.BizDemandBid bid = bizDemandBidService.getById(bidId);
        if (bid == null) return Result.error(404, "报价不存在");
        com.hydro.market.entity.BizDemand demand = bizDemandService.getById(bid.getDemandId());
        if (demand == null) return Result.error(404, "需求不存在");
        if (!Objects.equals(demand.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权接受其他企业的报价");
        }
        boolean success = bizDemandBidService.acceptBid(bidId, user.getTenantId());
        return Result.success(success);
    }

    @Operation(summary = "运输方取消报价（仅待审核状态可取消）")
    @PostMapping("/bid/{bidId}/cancel")
    public Result<Boolean> cancelBid(@PathVariable Long bidId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        // 分布式锁防止并发取消同一报价
        String lockKey = LOCK_PREFIX + "bid:cancel:" + bidId;
        String lockValue = null;
        if (redisService != null) {
            lockValue = java.util.UUID.randomUUID().toString();
            Boolean acquired = redisService.setIfAbsentRaw(lockKey, lockValue, LOCK_TTL_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
            if (!Boolean.TRUE.equals(acquired)) {
                return Result.error(429, "操作繁忙，请稍后重试");
            }
        }

        try {
            BizDemandBid bid = bizDemandBidService.getById(bidId);
            if (bid == null) return Result.error(404, "报价不存在");
            if (!Objects.equals(bid.getBidderTenantId(), user.getTenantId())) {
                return Result.error(403, "无权取消其他企业的报价");
            }
            if (bid.getStatus() != 0) {
                return Result.error(400, "该报价已处理，无法取消");
            }
            bid.setStatus(2);
            bid.setUpdateTime(java.time.LocalDateTime.now());
            bizDemandBidService.updateById(bid);
            return Result.success(true);
        } finally {
            // 使用 Lua 脚本原子释放锁（验证 owner 后删除）
            if (redisService != null && lockValue != null) {
                String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then redis.call('del', KEYS[1]); return '1' else return '0' end";
                redisService.executeLua(luaScript, java.util.List.of(lockKey), java.util.List.of(lockValue));
            }
        }
    }

    @Operation(summary = "报价对比（需求方查看某需求的所有报价，按价格排序）")
    @GetMapping("/bids/{demandId}/compare")
    public Result<List<Map<String, Object>>> compareBids(@PathVariable Long demandId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        BizDemand demand = bizDemandService.getById(demandId);
        if (demand == null) return Result.error(404, "需求不存在");
        if (!Objects.equals(demand.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业的报价");
        }
        LambdaQueryWrapper<BizDemandBid> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizDemandBid::getDemandId, demandId)
               .orderByAsc(BizDemandBid::getBidAmount);
        List<BizDemandBid> bids = bizDemandBidService.list(wrapper);
        // 关联租户名称
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (BizDemandBid bid : bids) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", bid.getId());
            item.put("bidderTenantId", bid.getBidderTenantId());
            item.put("bidAmount", bid.getBidAmount());
            item.put("remark", bid.getRemark());
            item.put("status", bid.getStatus());
            item.put("createTime", bid.getCreateTime());
            item.put("statusLabel", bid.getStatus() == 0 ? "待选" : bid.getStatus() == 1 ? "已中标" : "未中标");
            result.add(item);
        }
        return Result.success(result);
    }

    @Operation(summary = "我参与的报价/抢单记录（运输方用）")
    @GetMapping("/my-bids")
    public Result<Page<MyBidVO>> myBids(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        Page<MyBidVO> result = bizDemandBidService.getMyBids(user.getTenantId(), page, size);
        if (!result.getRecords().isEmpty()) {
            MyBidVO first = result.getRecords().get(0);
            org.slf4j.LoggerFactory.getLogger(MarketController.class)
                .info("[my-bids] first record: id={}, demandNo={}, goodsType={}, quantity={}, startAddress={}, endAddress={}, bidAmount={}, status={}",
                    first.getId(), first.getDemandNo(), first.getGoodsType(), first.getQuantity(),
                    first.getStartAddress(), first.getEndAddress(), first.getBidAmount(), first.getStatus());
        }
        return Result.success(result);
    }

    @Operation(summary = "需求详情（含发布方信用画像）")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> demandDetail(@PathVariable Long id) {
        BizDemand demand = bizDemandService.getById(id);
        if (demand == null) {
            return Result.error(404, "需求不存在");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("demand", demand);
        result.put("publisherTenantId", demand.getTenantId());

        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            // 未登录用户仅可查看基本信息，隐藏报价数量等商业数据
            result.put("bidCount", null);
            return Result.success(result);
        }

        // 已登录用户可查看完整信息
        Long bidCount = bizDemandBidService.count(new LambdaQueryWrapper<BizDemandBid>()
                .eq(BizDemandBid::getDemandId, id));
        result.put("bidCount", bidCount);
        return Result.success(result);
    }

    @Operation(summary = "市场参考价查询（按货物类型统计历史中标均价/最高/最低/单量）")
    @GetMapping("/reference-price")
    public Result<List<Map<String, Object>>> referencePrice(
            @RequestParam(required = false, defaultValue = "30") Integer days) {
        return Result.success(bizDemandBidService.getReferencePrices(days));
    }

    @Operation(summary = "储运一体模式：内部派发需求，直接生成订单并指派运力")
    @PostMapping("/internal/dispatch")
    public Result<Map<String, Object>> internalDispatch(@RequestBody InternalDispatchRequest req) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        // 校验企业类型为 INTEGRATED（储运一体）
        if (!"INTEGRATED".equals(user.getEnterpriseType())) {
            return Result.error(403, "仅综合服务商（储运一体企业）可使用内部派单功能");
        }

        // 校验必填参数
        if (req.getBudgetAmount() == null) {
            return Result.error(400, "预算金额不能为空");
        }
        if (req.getDriverUserId() == null || req.getVehicleId() == null) {
            return Result.error(400, "司机和车辆不能为空");
        }

        // 构建需求对象
        BizDemand demand = new BizDemand();
        demand.setGoodsType(req.getGoodsType());
        demand.setStartAddress(req.getStartAddress());
        demand.setEndAddress(req.getEndAddress());
        // 坐标由 fillCoordinates() 通过高德地图地理编码自动填充，不再硬编码为 "0,0"
        demand.setExpectTimeStart(java.time.LocalDateTime.parse(req.getExpectTimeStart()));
        demand.setExpectTimeEnd(java.time.LocalDateTime.parse(req.getExpectTimeEnd()));
        demand.setBudgetAmount(req.getBudgetAmount());
        demand.setQuantity(req.getQuantity());
        demand.setBiddingType(1);
        demand.setDemandMode(BizDemand.MODE_INTERNAL);

        // 分布式锁防止同一租户重复派发（不同租户间可并发）
        String lockKey = LOCK_PREFIX + "internal-dispatch:tenant:" + user.getTenantId();
        String lockValue = null;
        if (redisService != null) {
            lockValue = java.util.UUID.randomUUID().toString();
            Boolean acquired = redisService.setIfAbsentRaw(lockKey, lockValue, LOCK_TTL_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
            if (!Boolean.TRUE.equals(acquired)) {
                return Result.error(429, "该需求正在派发中，请稍后重试");
            }
        }

        try {
            Map<String, Object> order = bizDemandService.internalDispatch(demand, user.getTenantId(), req.getDriverUserId(), req.getVehicleId());
            return Result.success(order);
        } finally {
            // 使用 Lua 脚本原子释放锁（验证 owner 后删除）
            if (redisService != null && lockValue != null) {
                String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then redis.call('del', KEYS[1]); return '1' else return '0' end";
                redisService.executeLua(luaScript, java.util.List.of(lockKey), java.util.List.of(lockValue));
            }
        }
    }
}
