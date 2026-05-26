package com.hydro.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.event.BidAcceptedEvent;
import com.hydro.market.dto.MyBidVO;
import com.hydro.market.entity.BizDemand;
import com.hydro.market.entity.BizDemandBid;
import com.hydro.market.mapper.BizDemandBidMapper;
import com.hydro.market.mapper.BizDemandMapper;
import com.hydro.market.service.BizDemandBidService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BizDemandBidServiceImpl extends ServiceImpl<BizDemandBidMapper, BizDemandBid> implements BizDemandBidService {

    private static final Logger log = LoggerFactory.getLogger(BizDemandBidServiceImpl.class);

    @Autowired
    private BizDemandMapper bizDemandMapper;
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Override
    public Page<BizDemandBid> getByDemandId(Long demandId, Integer page, Integer size) {
        LambdaQueryWrapper<BizDemandBid> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizDemandBid::getDemandId, demandId)
               .orderByDesc(BizDemandBid::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public Page<MyBidVO> getMyBids(Long tenantId, Integer page, Integer size) {
        LambdaQueryWrapper<BizDemandBid> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizDemandBid::getBidderTenantId, tenantId)
               .orderByDesc(BizDemandBid::getCreateTime);
        Page<BizDemandBid> bidPage = page(new Page<>(page, size), wrapper);

        log.info("[getMyBids] tenantId={}, total={}, recordCount={}", tenantId, bidPage.getTotal(), bidPage.getRecords().size());

        // Convert to DTO and populate demand info
        Page<MyBidVO> result = new Page<>(page, size, bidPage.getTotal());
        if (bidPage.getRecords().isEmpty()) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        Set<Long> demandIds = bidPage.getRecords().stream()
                .map(BizDemandBid::getDemandId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        log.info("[getMyBids] demandIds to fetch: {}", demandIds);

        Map<Long, BizDemand> demandMap = Collections.emptyMap();
        if (!demandIds.isEmpty()) {
            List<BizDemand> demands = bizDemandMapper.selectBatchIds(demandIds);
            log.info("[getMyBids] demands fetched: {}", demands.size());
            demandMap = demands.stream()
                    .collect(Collectors.toMap(BizDemand::getId, d -> d, (a, b) -> a));
        }

        List<MyBidVO> voList = new ArrayList<>();
        for (BizDemandBid bid : bidPage.getRecords()) {
            MyBidVO vo = new MyBidVO();
            vo.setId(bid.getId());
            vo.setDemandId(bid.getDemandId());
            vo.setBidAmount(bid.getBidAmount());
            vo.setStatus(bid.getStatus());

            BizDemand demand = demandMap.get(bid.getDemandId());
            if (demand != null) {
                vo.setDemandNo(demand.getDemandNo());
                vo.setGoodsType(demand.getGoodsType());
                vo.setQuantity(demand.getQuantity());
                vo.setStartAddress(demand.getStartAddress());
                vo.setEndAddress(demand.getEndAddress());
                log.info("[getMyBids] bidId={} populated: demandNo={}, goodsType={}", bid.getId(), demand.getDemandNo(), demand.getGoodsType());
            } else {
                log.warn("[getMyBids] bidId={} demandId={} NOT FOUND in demandMap", bid.getId(), bid.getDemandId());
            }
            voList.add(vo);
        }
        result.setRecords(voList);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bid(Long demandId, java.math.BigDecimal bidAmount, String remark, Long tenantId) {
        // FOR UPDATE 锁定需求行，防止 TOCTOU：读状态→插报价之间的竞态
        BizDemand demand = bizDemandMapper.selectByIdForUpdate(demandId);
        if (demand == null) {
            throw new RuntimeException("需求不存在");
        }
        if (demand.getStatus() != BizDemand.STATUS_OPEN) {
            throw new RuntimeException("需求已不可接单");
        }
        BizDemandBid bid = new BizDemandBid();
        bid.setDemandId(demandId);
        bid.setBidderTenantId(tenantId);
        bid.setBidAmount(bidAmount);
        bid.setRemark(remark);
        bid.setStatus(0);
        bid.setCreateTime(LocalDateTime.now());
        bid.setUpdateTime(LocalDateTime.now());
        return save(bid);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptBid(Long bidId, Long requestTenantId) {
        // 使用 SELECT FOR UPDATE 加行锁，防止并发接受同一需求的多个报价
        BizDemandBid bid = baseMapper.selectByIdForUpdate(bidId);
        if (bid == null) {
            throw new RuntimeException("报价记录不存在");
        }
        if (bid.getStatus() != 0) {
            throw new RuntimeException("该报价已处理");
        }
        // FOR UPDATE 锁定需求行，防止同需求多报价被并发接受
        BizDemand demand = bizDemandMapper.selectByIdForUpdate(bid.getDemandId());
        if (demand == null) {
            throw new RuntimeException("关联需求不存在");
        }
        if (!Objects.equals(demand.getTenantId(), requestTenantId)) {
            throw new RuntimeException("无权接受其他企业的报价");
        }
        // 1. 更新中标记录
        bid.setStatus(1);
        bid.setUpdateTime(LocalDateTime.now());
        baseMapper.updateById(bid);
        // 2. 原子 SQL 批量拒绝其他同需求待确认报价（一行 SQL 完成）
        int rejected = baseMapper.rejectOtherBids(bid.getDemandId(), bid.getId());
        log.info("批量拒绝报价: demandId={}, excludedBidId={}, rejected={}", bid.getDemandId(), bid.getId(), rejected);
        // 3. 条件更新：仅当 status=1(选标中) 时转为已达成，防止并发覆盖
        int updated = bizDemandMapper.updateStatusToBidding(bid.getDemandId());
        if (updated == 0) {
            throw new RuntimeException("需求状态已变更，操作失败");
        }
        // 4. 发布中标事件，携带完整需求数据（路线/货物/坐标），避免订单模块跨库查询
        eventPublisher.publishEvent(new BidAcceptedEvent(
                this, bid.getDemandId(), bid.getId(), bid.getBidderTenantId(), bid.getBidAmount(),
                demand.getGoodsType(),
                demand.getStartAddress(), demand.getEndAddress(),
                demand.getStartLngLat(), demand.getEndLngLat(),
                demand.getGoodsType(), demand.getQuantity()));
        return true;
    }

    @Override
    public int rejectOtherBids(Long demandId, Long excludeBidId) {
        return baseMapper.rejectOtherBids(demandId, excludeBidId);
    }

    @Override
    public List<Map<String, Object>> getReferencePrices(int daysWithin) {
        // 查询 N 天内已中标的报价记录 (status=1)
        LocalDateTime since = LocalDateTime.now().minusDays(daysWithin);
        LambdaQueryWrapper<BizDemandBid> bidWrapper = new LambdaQueryWrapper<>();
        bidWrapper.eq(BizDemandBid::getStatus, 1)
                  .ge(BizDemandBid::getCreateTime, since);
        List<BizDemandBid> acceptedBids = list(bidWrapper);

        if (acceptedBids.isEmpty()) {
            return Collections.emptyList();
        }

        // 批量查询关联的需求单信息
        Set<Long> demandIds = acceptedBids.stream().map(BizDemandBid::getDemandId).collect(Collectors.toSet());
        List<BizDemand> demands = bizDemandMapper.selectBatchIds(demandIds);
        Map<Long, BizDemand> demandMap = demands.stream().collect(Collectors.toMap(BizDemand::getId, d -> d, (a, b) -> a));

        // 按货物类型分组统计
        Map<String, List<BizDemandBid>> byGoodsType = new LinkedHashMap<>();
        for (BizDemandBid bid : acceptedBids) {
            BizDemand demand = demandMap.get(bid.getDemandId());
            if (demand == null) continue;
            String goodsType = demand.getGoodsType() != null ? demand.getGoodsType() : "UNKNOWN";
            byGoodsType.computeIfAbsent(goodsType, k -> new ArrayList<>()).add(bid);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<BizDemandBid>> entry : byGoodsType.entrySet()) {
            String goodsType = entry.getKey();
            List<BigDecimal> amounts = entry.getValue().stream()
                    .map(BizDemandBid::getBidAmount)
                    .filter(Objects::nonNull)
                    .toList();

            if (amounts.isEmpty()) continue;

            BigDecimal avg = amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(amounts.size()), 2, RoundingMode.HALF_UP);
            BigDecimal min = amounts.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            BigDecimal max = amounts.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("goodsType", goodsType);
            item.put("avgPrice", avg);
            item.put("minPrice", min);
            item.put("maxPrice", max);
            item.put("unit", "元");
            item.put("dealCount", amounts.size());
            item.put("periodDays", daysWithin);
            result.add(item);
        }

        log.info("【市场参考价】 查询近{}天参考价，共{}种货物类型", daysWithin, result.size());
        return result;
    }
}
